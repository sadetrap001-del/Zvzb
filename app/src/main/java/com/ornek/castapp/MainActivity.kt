package com.ornek.castapp

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.framework.CastButtonFactory
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener

class MainActivity : AppCompatActivity() {

    private var castContext: CastContext? = null
    private var castSession: CastSession? = null

    private lateinit var status: TextView
    private lateinit var urlInput: EditText
    private lateinit var titleInput: EditText

    private val sessionListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarted(session: CastSession, sessionId: String) = connected(session)
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) = connected(session)
        override fun onSessionEnded(session: CastSession, error: Int) = disconnected()
        override fun onSessionStartFailed(session: CastSession, error: Int) {
            setStatus(getString(R.string.status_failed, error))
        }
        override fun onSessionResumeFailed(session: CastSession, error: Int) = disconnected()
        override fun onSessionSuspended(session: CastSession, reason: Int) = disconnected()
        override fun onSessionStarting(session: CastSession) = setStatus(getString(R.string.status_connecting))
        override fun onSessionEnding(session: CastSession) {}
        override fun onSessionResuming(session: CastSession, sessionId: String) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        status = findViewById(R.id.status)
        urlInput = findViewById(R.id.url_input)
        titleInput = findViewById(R.id.title_input)

        // Google Play Hizmetleri yoksa (ör. bazı Huawei telefonlar) Cast çalışmaz.
        castContext = try {
            @Suppress("DEPRECATION")
            CastContext.getSharedInstance(this)
        } catch (e: Exception) {
            null
        }

        if (castContext == null) {
            setStatus(getString(R.string.status_no_play_services))
            return
        }

        val routeButton = findViewById<MediaRouteButton>(R.id.media_route_button)
        CastButtonFactory.setUpMediaRouteButton(applicationContext, routeButton)

        findViewById<Button>(R.id.play_button).setOnClickListener { loadMedia() }
        findViewById<Button>(R.id.toggle_button).setOnClickListener {
            castSession?.remoteMediaClient?.togglePlayback()
        }
        findViewById<Button>(R.id.stop_button).setOnClickListener {
            castSession?.remoteMediaClient?.stop()
        }
    }

    override fun onResume() {
        super.onResume()
        val sm = castContext?.sessionManager ?: return
        sm.addSessionManagerListener(sessionListener, CastSession::class.java)
        sm.currentCastSession?.let { connected(it) } ?: disconnected()
    }

    override fun onPause() {
        super.onPause()
        castContext?.sessionManager?.removeSessionManagerListener(sessionListener, CastSession::class.java)
    }

    private fun connected(session: CastSession) {
        castSession = session
        val name = session.castDevice?.friendlyName ?: "Chromecast"
        setStatus(getString(R.string.status_connected, name))
    }

    private fun disconnected() {
        castSession = null
        setStatus(getString(R.string.status_disconnected))
    }

    private fun loadMedia() {
        val client = castSession?.remoteMediaClient
        if (client == null) {
            setStatus(getString(R.string.status_connect_first))
            return
        }
        val url = urlInput.text.toString().trim()
        if (url.isEmpty()) return
        val title = titleInput.text.toString().ifBlank { getString(R.string.default_title) }

        val type = contentTypeFor(url)
        val metadataType = when {
            type.startsWith("audio") -> MediaMetadata.MEDIA_TYPE_MUSIC_TRACK
            type.startsWith("image") -> MediaMetadata.MEDIA_TYPE_PHOTO
            else -> MediaMetadata.MEDIA_TYPE_MOVIE
        }
        val metadata = MediaMetadata(metadataType).apply {
            putString(MediaMetadata.KEY_TITLE, title)
        }
        val mediaInfo = MediaInfo.Builder(url)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setContentType(type)
            .setMetadata(metadata)
            .build()
        val request = MediaLoadRequestData.Builder()
            .setMediaInfo(mediaInfo)
            .setAutoplay(true)
            .build()

        client.load(request).setResultCallback { result ->
            if (result.status.isSuccess) {
                setStatus(getString(R.string.status_playing, title))
            } else {
                setStatus(getString(R.string.status_load_failed, result.status.statusCode))
            }
        }
    }

    private fun contentTypeFor(url: String): String {
        val path = url.substringBefore('?').lowercase()
        return when {
            path.endsWith(".m3u8") -> "application/x-mpegURL"
            path.endsWith(".mpd") -> "application/dash+xml"
            path.endsWith(".webm") -> "video/webm"
            path.endsWith(".mp3") -> "audio/mpeg"
            path.endsWith(".aac") || path.endsWith(".m4a") -> "audio/mp4"
            path.endsWith(".jpg") || path.endsWith(".jpeg") -> "image/jpeg"
            path.endsWith(".png") -> "image/png"
            else -> "video/mp4"
        }
    }

    private fun setStatus(text: String) {
        status.text = text
    }
}
