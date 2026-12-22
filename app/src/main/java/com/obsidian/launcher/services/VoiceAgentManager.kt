package com.obsidian.launcher.services

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

object VoiceAgentManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null

    fun triggerVoiceAgent(context: Context) {
        if (GameModeRepository.isGameActive.value) return
        val appCtx = context.applicationContext
        AiAgentRepository.setStatus("Hey Boss")

        if (tts == null) {
            tts = TextToSpeech(appCtx) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    speakHeyBoss(appCtx)
                } else {
                    startListening(appCtx)
                }
            }
        } else {
            speakHeyBoss(appCtx)
        }
    }

    private fun speakHeyBoss(context: Context) {
        val engine = tts ?: return startListening(context)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                scope.launch { startListening(context) }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                scope.launch { startListening(context) }
            }
        })
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "hey_boss")
        }
        engine.speak("Hey Boss", TextToSpeech.QUEUE_FLUSH, params, "hey_boss")
    }

    private fun startListening(context: Context) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            AiAgentRepository.requestStop()
            return
        }
        AiAgentRepository.setStatus("Listening...")
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onError(error: Int) {
                    AiAgentRepository.requestStop()
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!text.isNullOrBlank()) {
                        AiAgentRepository.setStatus(text)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val cmd = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!cmd.isNullOrBlank()) {
                        scope.launch { AiAgentRepository.runTask(context, cmd) }
                    } else {
                        AiAgentRepository.requestStop()
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer?.startListening(intent)
    }

    fun release() {
        runCatching { recognizer?.destroy() }
        recognizer = null
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
    }
}
