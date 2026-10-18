package co.resume.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import co.resumeai.R

/**
 * The app's launcher icon drawn in-app (About, onboarding, …): the same background and foreground
 * vectors the adaptive launcher icon is built from, stacked and clipped to a rounded shape, so the
 * logo can never drift out of sync with the real icon.
 */
@Composable
fun AppLogo(size: Dp, modifier: Modifier = Modifier, cornerRadius: Dp = size * 0.26f) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier.size(size).shadow(8.dp, shape).clip(shape)) {
        Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
    }
}
