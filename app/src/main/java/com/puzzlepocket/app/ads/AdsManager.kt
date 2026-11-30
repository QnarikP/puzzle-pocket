package com.puzzlepocket.app.ads

import android.app.Activity
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.puzzlepocket.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob + Google's consent form (UMP, required for users in the EEA/UK/Switzerland).
 *
 * Ad placement rules used here (keeps the app inside AdMob and Play policy):
 *  - No ad on app open and never in the middle of a round.
 *  - Interstitial only at a natural break (after a finished game, when the player taps
 *    "Play again" or "Home"), at most every [INTERSTITIAL_EVERY_N_GAMES] games and
 *    [INTERSTITIAL_MIN_GAP_MS] apart.
 *  - Rewarded ads are always the player's choice (hint, undo, extra tube, double points).
 */
class AdsManager(private val activity: Activity) {
    private val consentInfo: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private val initialized = AtomicBoolean(false)

    private val _adsReady = MutableStateFlow(false)
    /** True once consent allows ads and the SDK has started. Show banners only when true. */
    val adsReady: StateFlow<Boolean> = _adsReady.asStateFlow()

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** When true, Settings must show a "Privacy options" button (UMP requirement). */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    /** Set from "Remove ads" purchase later; hides banners and interstitials. */
    var adsRemoved: Boolean = false

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var gamesSinceInterstitial = 0
    private var lastInterstitialAt = 0L

    val bannerId: String get() = BuildConfig.AD_BANNER_ID

    /** Call once from MainActivity.onCreate. */
    fun gatherConsentThenStart() {
        val params = ConsentRequestParameters.Builder().build()
        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) Log.w(TAG, "Consent form: ${formError.message}")
                    _privacyOptionsRequired.value = consentInfo.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                    startIfAllowed()
                }
            },
            { error -> Log.w(TAG, "Consent info update failed: ${error.message}"); startIfAllowed() },
        )
        // Consent from a previous session lets ads start without waiting.
        startIfAllowed()
    }

    fun showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "Privacy options: ${error.message}")
        }
    }

    private fun startIfAllowed() {
        if (!consentInfo.canRequestAds() || initialized.getAndSet(true)) return
        if (!idLooksReal(BuildConfig.AD_INTERSTITIAL_ID)) {
            Log.i(TAG, "Ad ids are placeholders, ads stay off. See docs/SETUP.md")
            return
        }
        MobileAds.initialize(activity) {}
        _adsReady.value = true
        loadInterstitial()
        loadRewarded()
    }

    // ---------- Interstitial ----------

    private fun loadInterstitial() {
        InterstitialAd.load(
            activity, BuildConfig.AD_INTERSTITIAL_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    Log.i(TAG, "Interstitial failed: ${error.message}")
                }
            },
        )
    }

    /** Call when the player leaves a finished game. [onDone] always runs (ad or no ad). */
    fun onGameFinishedBreak(onDone: () -> Unit) {
        gamesSinceInterstitial++
        val ad = interstitial
        val now = SystemClock.elapsedRealtime()
        val due = gamesSinceInterstitial >= INTERSTITIAL_EVERY_N_GAMES &&
            now - lastInterstitialAt >= INTERSTITIAL_MIN_GAP_MS
        if (adsRemoved || ad == null || !due) {
            onDone(); return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null; loadInterstitial(); onDone()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null; loadInterstitial(); onDone()
            }
        }
        gamesSinceInterstitial = 0
        lastInterstitialAt = now
        ad.show(activity)
    }

    // ---------- Rewarded ----------

    private fun loadRewarded() {
        _rewardedReady.value = false
        RewardedAd.load(
            activity, BuildConfig.AD_REWARDED_ID, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad; _rewardedReady.value = true
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewarded = null; _rewardedReady.value = false
                    Log.i(TAG, "Rewarded failed: ${error.message}")
                }
            },
        )
    }

    /**
     * Shows a rewarded ad. [onReward] runs only if the player watched it.
     * Returns false when no ad is ready (UI should then hide or disable the button).
     */
    fun showRewarded(onReward: () -> Unit): Boolean {
        val ad = rewarded ?: return false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { rewarded = null; loadRewarded() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { rewarded = null; loadRewarded() }
        }
        ad.show(activity) { onReward() }
        return true
    }

    private fun idLooksReal(id: String) = id.startsWith("ca-app-pub-") && !id.startsWith("ca-app-pub-0000000000000000")

    companion object {
        private const val TAG = "Ads"
        const val INTERSTITIAL_EVERY_N_GAMES = 3
        const val INTERSTITIAL_MIN_GAP_MS = 120_000L
    }
}
