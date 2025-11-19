package org.mediarise.arpg.ui.splash.components

import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.io.File
import java.io.FileOutputStream

@Composable
fun VideoPlayer(
    videoPath: String,
    modifier: Modifier = Modifier,
    onVideoEnd: () -> Unit = {}
) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            // Copy video from assets to temporary file
            val videoUri = copyAssetToCache(context, videoPath)
            if (videoUri != null) {
                val mediaItem = MediaItem.fromUri(videoUri)
                setMediaItem(mediaItem)
                prepare()
                playWhenReady = true
                repeatMode = Player.REPEAT_MODE_OFF
                
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            onVideoEnd()
                        }
                    }
                })
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            player.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                useController = false
            }
        },
        modifier = modifier
    )
}

private fun copyAssetToCache(context: Context, assetPath: String): Uri? {
    return try {
        val inputStream = context.assets.open(assetPath)
        val cacheFile = File(context.cacheDir, assetPath.substringAfterLast("/"))
        
        if (!cacheFile.exists()) {
            cacheFile.parentFile?.mkdirs()
            FileOutputStream(cacheFile).use { output ->
                inputStream.copyTo(output)
            }
        }
        
        inputStream.close()
        Uri.fromFile(cacheFile)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

