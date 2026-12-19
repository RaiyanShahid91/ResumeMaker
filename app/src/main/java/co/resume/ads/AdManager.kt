package co.resume.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay

/** Minimum time between rewarded "support the app" prompts, regardless of which save action
 *  triggered it — the resume editor alone has ~10 independent save points (one per section), so
 *  without a shared cooldown here a user filling in their resume would get offered an ad after
 *  every single field they save, which is exactly the "frustrated by ads" outcome to avoid. */
private const val REWARDED_PROMPT_COOLDOWN_MS = 5 * 60 * 1000L

/** How long the app must be in use after one full-screen ad closes before the next interstitial. */
private const val INTERSTITIAL_INTERVAL_MS = 3 * 60 * 1000L
private const val INTERSTITIAL_RETRY_MS = 30 * 1000L
private const val TICK_MS = 1000L

/** Ad-supported app: every user sees interstitials/banners/rewarded ads, there is no premium
 *  tier to opt out of. */
@Singleton
class AdManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var lastRewardedPromptAt = 0L
    private var interstitialLoading = false
    private var fullScreenAdShowing = false
    private var usedSinceLastAdMs = 0L

    fun preload() {
        preloadInterstitial()
        preloadRewarded()
    }

    private fun preloadInterstitial() {
        if (interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(
            context,
            AdConstants.INTERSTITIAL,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    interstitialLoading = false
                }
                override fun onAdFailedToLoad(e: LoadAdError) { interstitialLoading = false }
            }
        )
    }

    /**
     * Shows an interstitial each time [INTERSTITIAL_INTERVAL_MS] of use has passed. Run it only
     * while the activity is resumed: cancelling it pauses the count, so time in the background
     * doesn't add up to an ad the moment the user comes back.
     */
    suspend fun runInterstitialTimer(activity: Activity) {
        while (true) {
            delay(TICK_MS)
            if (fullScreenAdShowing) continue
            usedSinceLastAdMs += TICK_MS
            if (usedSinceLastAdMs < INTERSTITIAL_INTERVAL_MS) continue
            if (interstitial != null) showInterstitial(activity) {}
            else if (usedSinceLastAdMs % INTERSTITIAL_RETRY_MS == 0L) preloadInterstitial()
        }
    }

    private fun onFullScreenAdClosed() {
        fullScreenAdShowing = false
        usedSinceLastAdMs = 0L
    }

    fun showInterstitial(activity: Activity, onComplete: () -> Unit) {
        val ad = interstitial
        if (ad == null) { onComplete(); return }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                onFullScreenAdClosed()
                preload()
                onComplete()
            }
            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                interstitial = null
                fullScreenAdShowing = false
                preload()
                onComplete()
            }
        }
        fullScreenAdShowing = true
        ad.show(activity)
    }

    private fun preloadRewarded() {
        if (rewarded != null) return
        RewardedAd.load(
            context,
            AdConstants.REWARDED,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { rewarded = ad }
                override fun onAdFailedToLoad(e: LoadAdError) { rewarded = null }
            }
        )
    }

    /** True at most once every [REWARDED_PROMPT_COOLDOWN_MS] — callers should only offer the
     *  "watch an ad to support us" prompt when this is true, and must call [markRewardedPromptShown]
     *  once they actually show it (not just when the user agrees) so a declined prompt still
     *  starts the cooldown rather than being re-offered on the very next save. */
    fun canOfferRewardedPrompt(): Boolean =
        rewarded != null && System.currentTimeMillis() - lastRewardedPromptAt > REWARDED_PROMPT_COOLDOWN_MS

    fun markRewardedPromptShown() {
        lastRewardedPromptAt = System.currentTimeMillis()
    }

    /** True when a rewarded ad is loaded and ready to show right now. */
    val isRewardedReady: Boolean get() = rewarded != null

    /**
     * Shows the rewarded ad as the price of an action the user already agreed to (see
     * `AdGate`): [onGranted] runs once the reward is earned — or immediately if there's no ad to
     * show or it fails to show, so a missing/broken ad never blocks someone from their own
     * document. [onDeclined] runs only when the user dismisses the ad before earning the reward.
     */
    fun showRewardedForAction(activity: Activity, onGranted: () -> Unit, onDeclined: () -> Unit) {
        val ad = rewarded
        if (ad == null) { onGranted(); return }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                onFullScreenAdClosed()
                preloadRewarded()
                if (earned) onGranted() else onDeclined()
            }
            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                rewarded = null
                fullScreenAdShowing = false
                preloadRewarded()
                onGranted()
            }
        }
        fullScreenAdShowing = true
        ad.show(activity) { earned = true }
    }

    /** Shows the loaded rewarded ad if there is one; [onFinished] fires once either way (reward
     *  earned, ad dismissed without finishing, or failed to show) since watching it is always
     *  optional and never blocks whatever the user was already doing. */
    fun showRewarded(activity: Activity, onFinished: () -> Unit) {
        val ad = rewarded
        if (ad == null) { onFinished(); return }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                onFullScreenAdClosed()
                preloadRewarded()
                onFinished()
            }
            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                fullScreenAdShowing = false
                onFinished()
            }
        }
        fullScreenAdShowing = true
        ad.show(activity) { /* reward earned — no in-app currency to grant, watching it through is the whole point */ }
    }
}
