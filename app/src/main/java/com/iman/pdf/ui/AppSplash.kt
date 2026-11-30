package com.iman.pdf.ui

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.viewinterop.AndroidView
import com.iman.pdf.R
import com.iman.pdf.logSwallowed
import kotlinx.coroutines.delay

/** Safety limit so the app always opens, even if the video never reports completion. */
private const val SPLASH_TIMEOUT_MS = 8_000L
private const val VIDEO_RATIO = 720f / 1280f

/** Plays the silent splash video once. A tap anywhere skips it. */
@Composable
fun AppSplash(onFinished: () -> Unit) {
    val finish by rememberUpdatedState(onFinished)
    val backdrop = colorResource(R.color.splash_backdrop)

    LaunchedEffect(Unit) {
        delay(SPLASH_TIMEOUT_MS)
        finish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdrop)
            .pointerInput(Unit) { detectTapGestures(onTap = { finish() }) },
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.aspectRatio(VIDEO_RATIO)) {
            AndroidView(
                factory = { context -> splashVideoView(context) { finish() } },
                modifier = Modifier.fillMaxSize()
            )
            // Soft top and bottom edges so the video blends into the backdrop on tall screens.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.08f)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(backdrop, Color.Transparent)))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.08f)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, backdrop)))
            )
        }
    }
}

private fun splashVideoView(context: Context, onDone: () -> Unit): TextureView {
    val view = TextureView(context)
    // Not opaque: the backdrop stays visible until the first video frame arrives.
    view.isOpaque = false
    view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
        private var player: MediaPlayer? = null
        private var surface: Surface? = null

        override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
            try {
                val target = Surface(texture).also { surface = it }
                val media = MediaPlayer().also { player = it }
                context.resources.openRawResourceFd(R.raw.splash_video).use {
                    media.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                media.setSurface(target)
                media.setOnPreparedListener { it.start() }
                media.setOnCompletionListener { onDone() }
                media.setOnErrorListener { _, _, _ ->
                    onDone()
                    true
                }
                media.prepareAsync()
            } catch (e: Exception) {
                logSwallowed("AppSplash:video", e)
                onDone()
            }
        }

        override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit

        override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit

        override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
            player?.release()
            player = null
            surface?.release()
            surface = null
            return true
        }
    }
    return view
}
