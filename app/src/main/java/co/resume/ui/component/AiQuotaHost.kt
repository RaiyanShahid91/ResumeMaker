package co.resume.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.resume.ads.AdManager
import co.resume.ai.AiQuota
import co.resumeai.R

/** Offers a rewarded ad when an AI request is over the free daily limit. Place once, at the root. */
@Composable
fun AiQuotaHost(activity: ComponentActivity, adManager: AdManager) {
    val pending by AiQuota.pending.collectAsStateWithLifecycle()
    val request = pending ?: return
    val declinedMessage = stringResource(R.string.ai_quota_declined)
    var watching by remember(request) { mutableStateOf(false) }

    // With no ad to show, let the request through rather than lock the feature.
    val noAd = remember(request) { !adManager.isRewardedReady }
    if (noAd) {
        LaunchedEffect(request) {
            adManager.preload()
            request.declined.complete(null)
        }
        return
    }
    if (watching) return

    AppDialog(
        onDismissRequest = { request.declined.complete(declinedMessage) },
        title = { Text(stringResource(R.string.ai_quota_title)) },
        text = { Text(stringResource(R.string.ai_quota_body, AiQuota.FREE_PER_DAY)) },
        dismissButton = {
            TextButton(onClick = { request.declined.complete(declinedMessage) }) {
                Text(stringResource(R.string.ad_gate_not_now))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                watching = true
                adManager.showRewardedForAction(
                    activity,
                    onGranted = { request.declined.complete(null) },
                    onDeclined = { request.declined.complete(declinedMessage) }
                )
            }) { Text(stringResource(R.string.ad_gate_watch)) }
        }
    )
}
