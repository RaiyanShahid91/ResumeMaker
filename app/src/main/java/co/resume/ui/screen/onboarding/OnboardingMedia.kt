package co.resume.ui.screen.onboarding

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** What an onboarding page shows above its text: a plain icon, a looping demo clip, or a screenshot. */
sealed interface OnboardingMedia {
    data object Icon : OnboardingMedia
    data class Video(@RawRes val res: Int) : OnboardingMedia
    data class Screenshot(@DrawableRes val res: Int) : OnboardingMedia
}

/** Every demo clip and screenshot is recorded at this width:height (432x960). */
private const val MEDIA_ASPECT = 432f / 960f

private val BezelWidth = 6.dp

/**
 * A phone: dark rounded body with a bezel, a camera punch-hole and side buttons, around a screen
 * that hosts a demo clip or screenshot. [height] is the whole phone's height; the screen inside
 * keeps the recordings' exact aspect ratio so nothing is stretched.
 */
@Composable
fun PhoneFrame(height: Dp, playing: Boolean, media: OnboardingMedia, modifier: Modifier = Modifier) {
    val screenHeight = height - BezelWidth * 2
    val screenWidth = screenHeight * MEDIA_ASPECT
    val bodyShape = RoundedCornerShape(36.dp)
    val screenShape = RoundedCornerShape(30.dp)
    val bodyColor = Color(0xFF0B0C0F)
    val buttonColor = Color(0xFF2A2C33)

    Box(modifier = modifier.size(screenWidth + BezelWidth * 2, height)) {
        // Side buttons: volume pair on the left edge, power on the right, peeking out of the body.
        Box(Modifier.align(Alignment.CenterStart).offset(x = (-2).dp, y = (-40).dp).size(3.dp, 34.dp).clip(RoundedCornerShape(2.dp)).background(buttonColor))
        Box(Modifier.align(Alignment.CenterStart).offset(x = (-2).dp, y = 6.dp).size(3.dp, 34.dp).clip(RoundedCornerShape(2.dp)).background(buttonColor))
        Box(Modifier.align(Alignment.CenterEnd).offset(x = 2.dp, y = (-24).dp).size(3.dp, 52.dp).clip(RoundedCornerShape(2.dp)).background(buttonColor))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(18.dp, bodyShape)
                .clip(bodyShape)
                .background(bodyColor)
                .border(1.5.dp, Color(0xFF3A3D45), bodyShape)
                .padding(BezelWidth)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(screenShape)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                when (media) {
                    is OnboardingMedia.Video -> LoopingVideo(media.res, playing, Modifier.fillMaxSize())
                    is OnboardingMedia.Screenshot -> Image(
                        painter = painterResource(media.res),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    OnboardingMedia.Icon -> Unit
                }
                // Front-camera punch-hole.
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 9.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(bodyColor)
                )
            }
        }
    }
}

/**
 * Muted, endlessly looping playback of a bundled clip on a [TextureView] (rather than a
 * SurfaceView/VideoView, which ignores Compose clipping and breaks inside a pager mid-swipe).
 * Plays only while [playing] — i.e. while its page is the settled one — and releases the player
 * the moment the surface goes away. Any playback failure just leaves the frame blank instead of
 * crashing onboarding.
 */
@Composable
private fun LoopingVideo(@RawRes res: Int, playing: Boolean, modifier: Modifier = Modifier) {
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var prepared by remember { mutableStateOf(false) }
    val wantsPlay by rememberUpdatedState(playing)

    AndroidView(
        modifier = modifier,
        factory = { context ->
            TextureView(context).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                        runCatching {
                            val mp = MediaPlayer()
                            context.resources.openRawResourceFd(res).use { afd ->
                                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            }
                            mp.setSurface(Surface(st))
                            mp.isLooping = true
                            mp.setVolume(0f, 0f)
                            mp.setOnPreparedListener { p ->
                                prepared = true
                                if (wantsPlay) p.start()
                            }
                            mp.setOnErrorListener { _, _, _ -> true }
                            mp.prepareAsync()
                            player = mp
                        }
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        prepared = false
                        runCatching { player?.release() }
                        player = null
                        return true
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        }
    )

    LaunchedEffect(playing, prepared, player) {
        val p = player ?: return@LaunchedEffect
        if (!prepared) return@LaunchedEffect
        runCatching {
            if (playing) {
                if (!p.isPlaying) p.start()
            } else if (p.isPlaying) {
                p.pause()
                p.seekTo(0)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { player?.release() }; player = null }
    }
}
