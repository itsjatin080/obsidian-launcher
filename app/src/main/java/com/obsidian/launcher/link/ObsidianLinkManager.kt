package com.obsidian.launcher.link

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.nio.ByteBuffer

enum class CallState {
    IDLE,
    CONNECTING,
    IN_VOICE_CALL,
    IN_VIDEO_CALL
}

class ObsidianLinkManager(private val context: Context) {

    private val _callState = MutableStateFlow(CallState.IDLE)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val _activePeerId = MutableStateFlow<String?>(null)
    val activePeerId: StateFlow<String?> = _activePeerId.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isSpeaker = MutableStateFlow(false)
    val isSpeaker: StateFlow<Boolean> = _isSpeaker.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null
    private var eglBase: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var dataChannel: DataChannel? = null
    private var localAudioTrack: AudioTrack? = null

    fun startCall(peerId: String, video: Boolean) {
        val hasAudio = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!hasAudio) {
            _lastError.value = "Microphone permission required for calls"
            return
        }
        _lastError.value = null
        _activePeerId.value = peerId
        _callState.value = if (video) CallState.IN_VIDEO_CALL else CallState.IN_VOICE_CALL
        ensureWebRtcInitialized()
        connectSignaling(peerId)
        createOffer()
    }

    fun sendChatMessage(peerId: String, text: String) {
        if (text.isBlank()) return
        ObsidianLinkStore.addMessage(peerId, text, isOutgoing = true)
        val dc = dataChannel ?: return
        if (dc.state() == DataChannel.State.OPEN) {
            val buf = ByteBuffer.wrap(text.toByteArray(Charsets.UTF_8))
            dc.send(DataChannel.Buffer(buf, false))
        }
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        localAudioTrack?.setEnabled(!next)
    }

    fun toggleSpeaker() {
        val next = !_isSpeaker.value
        _isSpeaker.value = next
        val am = context.getSystemService(AudioManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (next) {
                val speaker = am.availableCommunicationDevices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                }
                if (speaker != null) {
                    am.setCommunicationDevice(speaker)
                }
            } else {
                am.clearCommunicationDevice()
            }
        } else {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = next
        }
    }

    fun endCall() {
        runCatching { dataChannel?.close() }
        dataChannel = null
        runCatching { peerConnection?.close() }
        peerConnection = null
        runCatching { webSocket?.close(1000, "Ended") }
        webSocket = null
        _callState.value = CallState.IDLE
        _activePeerId.value = null
    }

    fun release() {
        endCall()
        runCatching { factory?.dispose() }
        factory = null
        runCatching { eglBase?.release() }
        eglBase = null
    }

    private fun ensureWebRtcInitialized() {
        if (peerConnection != null) return
        if (factory == null) {
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                    .createInitializationOptions()
            )
            val egl = EglBase.create()
            eglBase = egl
            factory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext))
                .createPeerConnectionFactory()
        }
        val pcf = factory ?: return

        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers)
        peerConnection = pcf.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null) return
                val payload = JSONObject().apply {
                    put("type", "ice")
                    put("sdpMid", candidate.sdpMid)
                    put("sdpMLineIndex", candidate.sdpMLineIndex)
                    put("candidate", candidate.sdp)
                }
                webSocket?.send(payload.toString())
            }

            override fun onDataChannel(dc: DataChannel?) {
                dc?.registerObserver(object : DataChannel.Observer {
                    override fun onBufferedAmountChange(p0: Long) = Unit
                    override fun onStateChange() = Unit
                    override fun onMessage(buffer: DataChannel.Buffer?) {
                        val b = buffer?.data ?: return
                        val bytes = ByteArray(b.remaining())
                        b.get(bytes)
                        val peer = _activePeerId.value ?: return
                        ObsidianLinkStore.addMessage(peer, String(bytes, Charsets.UTF_8), isOutgoing = false)
                    }
                })
            }

            override fun onSignalingChange(p0: PeerConnection.SignalingState?) = Unit
            override fun onIceConnectionChange(p0: PeerConnection.IceConnectionState?) = Unit
            override fun onIceConnectionReceivingChange(p0: Boolean) = Unit
            override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) = Unit
            override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) = Unit
            override fun onAddStream(p0: MediaStream?) = Unit
            override fun onRemoveStream(p0: MediaStream?) = Unit
            override fun onRenegotiationNeeded() = Unit
        })

        val audioSource = pcf.createAudioSource(MediaConstraints())
        localAudioTrack = pcf.createAudioTrack("obsidian_audio", audioSource)?.also {
            peerConnection?.addTrack(it)
        }
        dataChannel = peerConnection?.createDataChannel("obsidian_chat", DataChannel.Init())
    }

    private fun createOffer() {
        peerConnection?.createOffer(object : SdpObserver {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                if (sdp == null) return
                peerConnection?.setLocalDescription(this, sdp)
                val payload = JSONObject().apply {
                    put("type", "offer")
                    put("sdp", sdp.description)
                }
                webSocket?.send(payload.toString())
            }

            override fun onSetSuccess() = Unit
            override fun onCreateFailure(p0: String?) {
                _lastError.value = p0 ?: "Call setup failed"
            }

            override fun onSetFailure(p0: String?) {
                _lastError.value = p0 ?: "Call setup failed"
            }
        }, MediaConstraints())
    }

    private fun connectSignaling(peerId: String) {
        val base = ObsidianLinkStore.signalingUrl.value
        val channel = ObsidianLinkStore.channelHash(peerId)
        val req = Request.Builder().url("$base?channel=$channel").build()
        webSocket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val json = JSONObject(text)
                    when (json.optString("type")) {
                        "offer" -> {
                            val sdp = SessionDescription(
                                SessionDescription.Type.OFFER,
                                json.getString("sdp")
                            )
                            peerConnection?.setRemoteDescription(object : SdpObserver {
                                override fun onCreateSuccess(p0: SessionDescription?) = Unit
                                override fun onSetSuccess() {
                                    peerConnection?.createAnswer(object : SdpObserver {
                                        override fun onCreateSuccess(answerSdp: SessionDescription?) {
                                            if (answerSdp == null) return
                                            peerConnection?.setLocalDescription(this, answerSdp)
                                            val payload = JSONObject().apply {
                                                put("type", "answer")
                                                put("sdp", answerSdp.description)
                                            }
                                            webSocket.send(payload.toString())
                                        }

                                        override fun onSetSuccess() = Unit
                                        override fun onCreateFailure(p0: String?) {
                                            _lastError.value = p0 ?: "Call setup failed"
                                        }

                                        override fun onSetFailure(p0: String?) {
                                            _lastError.value = p0 ?: "Call setup failed"
                                        }
                                    }, MediaConstraints())
                                }

                                override fun onCreateFailure(p0: String?) {
                                    _lastError.value = p0 ?: "Call setup failed"
                                }

                                override fun onSetFailure(p0: String?) {
                                    _lastError.value = p0 ?: "Call setup failed"
                                }
                            }, sdp)
                        }
                        "answer" -> {
                            val sdp = SessionDescription(
                                SessionDescription.Type.ANSWER,
                                json.getString("sdp")
                            )
                            peerConnection?.setRemoteDescription(object : SdpObserver {
                                override fun onCreateSuccess(p0: SessionDescription?) = Unit
                                override fun onSetSuccess() = Unit
                                override fun onCreateFailure(p0: String?) {
                                    _lastError.value = p0 ?: "Call setup failed"
                                }

                                override fun onSetFailure(p0: String?) {
                                    _lastError.value = p0 ?: "Call setup failed"
                                }
                            }, sdp)
                        }
                        "ice" -> {
                            peerConnection?.addIceCandidate(
                                IceCandidate(
                                    json.getString("sdpMid"),
                                    json.getInt("sdpMLineIndex"),
                                    json.getString("candidate")
                                )
                            )
                        }
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _lastError.value = t.message ?: "Signaling connection failed"
                _callState.value = CallState.IDLE
            }
        })
    }
}
