package co.resume.ui.component

import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import co.resume.ads.AdConstants
import co.resumeai.R
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Loads one native ad for as long as the caller is on screen; null until it arrives, or if there's
 * none. Call it above a lazy list, not inside an item, so scrolling doesn't reload the ad.
 */
@Composable
fun rememberNativeAd(): NativeAd? {
    if (LocalInspectionMode.current) return null
    val context = LocalContext.current
    var ad by remember { mutableStateOf<NativeAd?>(null) }
    DisposableEffect(Unit) {
        var disposed = false
        AdLoader.Builder(context, AdConstants.NATIVE)
            .forNativeAd { loaded -> if (disposed) loaded.destroy() else ad = loaded }
            .build()
            .loadAd(AdRequest.Builder().build())
        onDispose {
            disposed = true
            ad?.destroy()
        }
    }
    return ad
}

/** A native ad styled like the list cards around it. */
@Composable
fun NativeAdCard(ad: NativeAd, modifier: Modifier = Modifier) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    Card(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { LayoutInflater.from(it).inflate(R.layout.native_ad, null) as NativeAdView },
            update = { view ->
                val headline = view.findViewById<TextView>(R.id.ad_headline)
                val body = view.findViewById<TextView>(R.id.ad_body)
                val icon = view.findViewById<ImageView>(R.id.ad_icon)
                val action = view.findViewById<Button>(R.id.ad_action)

                view.findViewById<TextView>(R.id.ad_badge).setTextColor(mutedColor)
                headline.setTextColor(textColor)
                body.setTextColor(mutedColor)

                headline.text = ad.headline
                body.text = ad.body
                body.visibility = if (ad.body == null) View.GONE else View.VISIBLE
                icon.setImageDrawable(ad.icon?.drawable)
                icon.visibility = if (ad.icon == null) View.GONE else View.VISIBLE
                action.text = ad.callToAction
                action.visibility = if (ad.callToAction == null) View.GONE else View.VISIBLE

                // Registering the views is what makes taps and impressions count.
                view.headlineView = headline
                view.bodyView = body
                view.iconView = icon
                view.callToActionView = action
                view.setNativeAd(ad)
            }
        )
    }
}
