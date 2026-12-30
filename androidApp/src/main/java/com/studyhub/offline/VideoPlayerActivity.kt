package com.studyhub.offline

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.MediaController
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class VideoPlayerActivity : AppCompatActivity(), SurfaceHolder.Callback, MediaController.MediaPlayerControl {

    private var mediaPlayer: MediaPlayer? = null
    private var mediaController: MediaController? = null
    private lateinit var surfaceView: SurfaceView
    private lateinit var rootLayout: FrameLayout
    private var assetPath: String = ""
    private var isPrepared = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        assetPath = intent.getStringExtra("assetPath").orEmpty()
        val title = intent.getStringExtra("title").orEmpty()

        rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        surfaceView = SurfaceView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
            holder.addCallback(this@VideoPlayerActivity)
        }
        rootLayout.addView(surfaceView)

        // Top bar with back button and title
        val topBar = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#88000000"))
            setPadding(24, 18, 24, 18)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        }
        val closeBtn = TextView(this).apply {
            text = "✕ إغلاق"
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(20, 8, 20, 8)
            setBackgroundColor(Color.parseColor("#66FFFFFF"))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.START or Gravity.CENTER_VERTICAL
            )
            setOnClickListener { finish() }
        }
        val titleView = TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 15f
            maxLines = 1
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        topBar.addView(closeBtn)
        topBar.addView(titleView)
        rootLayout.addView(topBar)

        setContentView(rootLayout)

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        mediaController = MediaController(this).apply {
            setMediaPlayer(this@VideoPlayerActivity)
            setAnchorView(rootLayout)
        }

        rootLayout.setOnClickListener {
            if (mediaController?.isShowing == true) {
                mediaController?.hide()
                topBar.visibility = View.GONE
            } else {
                mediaController?.show(4000)
                topBar.visibility = View.VISIBLE
            }
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        try {
            val afd = assets.openFd(assetPath)
            val mp = MediaPlayer()
            mediaPlayer = mp
            mp.setDisplay(holder)
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setOnPreparedListener { player ->
                isPrepared = true
                adjustAspectRatio(player.videoWidth, player.videoHeight)
                player.start()
                mediaController?.show(3000)
            }
            mp.setOnErrorListener { _, what, extra ->
                Toast.makeText(this, "تعذر تشغيل الفيديو ($what/$extra)", Toast.LENGTH_LONG).show()
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            Toast.makeText(this, "لم يتم العثور على الفيديو: $assetPath", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun adjustAspectRatio(videoWidth: Int, videoHeight: Int) {
        if (videoWidth <= 0 || videoHeight <= 0) return
        val screenW = rootLayout.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        val screenH = rootLayout.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val screenRatio = screenW.toFloat() / screenH.toFloat()
        val lp = surfaceView.layoutParams as FrameLayout.LayoutParams
        if (videoRatio > screenRatio) {
            lp.width = screenW
            lp.height = (screenW / videoRatio).toInt()
        } else {
            lp.height = screenH
            lp.width = (screenH * videoRatio).toInt()
        }
        surfaceView.layoutParams = lp
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
    override fun surfaceDestroyed(holder: SurfaceHolder) { releasePlayer() }

    private fun releasePlayer() {
        isPrepared = false
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    override fun onPause() {
        super.onPause()
        try { if (isPrepared && mediaPlayer?.isPlaying == true) mediaPlayer?.pause() } catch (_: Exception) {}
    }

    override fun onDestroy() {
        releasePlayer()
        super.onDestroy()
    }

    override fun start() { if (isPrepared) mediaPlayer?.start() }
    override fun pause() { if (isPrepared) mediaPlayer?.pause() }
    override fun getDuration(): Int = if (isPrepared) mediaPlayer?.duration ?: 0 else 0
    override fun getCurrentPosition(): Int = if (isPrepared) mediaPlayer?.currentPosition ?: 0 else 0
    override fun seekTo(pos: Int) { if (isPrepared) mediaPlayer?.seekTo(pos) }
    override fun isPlaying(): Boolean = isPrepared && (mediaPlayer?.isPlaying == true)
    override fun getBufferPercentage(): Int = 100
    override fun canPause(): Boolean = true
    override fun canSeekBackward(): Boolean = true
    override fun canSeekForward(): Boolean = true
    override fun getAudioSessionId(): Int = mediaPlayer?.audioSessionId ?: 0
}
