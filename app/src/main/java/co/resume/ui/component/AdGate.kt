package co.resume.ui.component

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import co.resume.ads.AdManager
import co.resumeai.R

/** What the gated action is, so the prompt can name it ("save", "share", "download"). */
enum class AdGateAction { SAVE, SHARE, DOWNLOAD }

/** Run [AdGate.run] around any save/share/download of a document. */
class AdGate internal constructor(
    private val adManager: AdManager,
    private val onRequest: (AdGateAction, () -> Unit) -> Unit
) {
    /**
     * Asks permission first ("Watch a short ad to <action>?"); only if the user agrees is the ad
     * shown, and only once its reward is earned does [block] run. With no ad loaded the action
     * simply runs — an unavailable ad must never lock people out of their own document.
     */
    fun run(action: AdGateAction, block: () -> Unit) {
        if (!adManager.isRewardedReady) block() else onRequest(action, block)
    }
}

/**
 * Creates the [AdGate] for a screen and hosts its permission dialog. Place the call once near the
 * top of the screen's composable, then route every save/share/download through `gate.run(...)`.
 */
@Composable
fun rememberAdGate(adManager: AdManager): AdGate {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var pending by remember { mutableStateOf<Pair<AdGateAction, () -> Unit>?>(null) }
    val declinedMsg = stringResource(R.string.ad_gate_declined)

    pending?.let { (action, block) ->
        val actionName = stringResource(
            when (action) {
                AdGateAction.SAVE -> R.string.ad_gate_action_save
                AdGateAction.SHARE -> R.string.ad_gate_action_share
                AdGateAction.DOWNLOAD -> R.string.ad_gate_action_download
            }
        )
        AppDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.ad_gate_title, actionName)) },
            text = { Text(stringResource(R.string.ad_gate_body, actionName)) },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.ad_gate_not_now)) } },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    val host = activity
                    if (host == null) block() else adManager.showRewardedForAction(
                        host,
                        onGranted = block,
                        onDeclined = { Toast.makeText(context, declinedMsg, Toast.LENGTH_SHORT).show() }
                    )
                }) { Text(stringResource(R.string.ad_gate_watch)) }
            }
        )
    }

    return remember(adManager) { AdGate(adManager) { action, block -> pending = action to block } }
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
