package com.chjulian.journal.data.ai

import android.content.Context
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.resources.R as StringsR
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single-owner lifecycle manager for LiteRT-LM [Engine] and [Conversation].
 *
 * Strictly enforces:
 * - Single background thread executor for initialization, streaming, cancellation, and close.
 * - `Engine` stored ONLY after `initialize()` returns (never closes a failed engine).
 * - `Backend.GPU()` tried first with safe fallback to `Backend.CPU()`.
 * - `Conversation` closed before `Engine`, each at most once, refs nulled immediately.
 * - Zero logging of journal text, prompts, or generated replies.
 */
@Singleton
class LiteRtLmEngineManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "litert-lm-owner").apply { isDaemon = true }
    }
    private val scope = CoroutineScope(SupervisorJob() + executor.asCoroutineDispatcher())
    private val mutex = Mutex()

    private var engine: Engine? = null
    private var loadedModelPath: String? = null
    private var conversation: Conversation? = null
    private val isStreaming = AtomicBoolean(false)
    private val cancelRequested = AtomicBoolean(false)

    fun streamCompletion(
        modelPath: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Double = DEFAULT_TEMPERATURE,
    ): Flow<AiGenerationState> = callbackFlow {
        cancelRequested.set(false)
        val job = scope.launch {
            mutex.withLock {
                try {
                    val file = File(modelPath)
                    val res = LocalizedContextHelper.wrap(context)
                    if (!file.exists() || !file.isFile || file.length() == 0L) {
                        trySend(
                            AiGenerationState.Error(res.getString(StringsR.string.data_ai_err_model_unavailable)),
                        )
                        close()
                        return@withLock
                    }

                    if (engine == null || loadedModelPath != modelPath) {
                        trySend(AiGenerationState.LoadingModel(res.getString(StringsR.string.data_ai_loading_model)))
                        releaseLocked()
                        val initializedEngine = initializeEngineWithFallback(modelPath)
                        engine = initializedEngine
                        loadedModelPath = modelPath
                    }

                    if (cancelRequested.get()) {
                        trySend(AiGenerationState.Idle)
                        close()
                        return@withLock
                    }

                    closeConversationLocked()
                    val activeEngine = checkNotNull(engine)
                    val activeConversation = activeEngine.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(systemPrompt),
                            samplerConfig = SamplerConfig(
                                topK = DEFAULT_TOP_K,
                                topP = DEFAULT_TOP_P,
                                temperature = temperature,
                            ),
                        ),
                    )
                    conversation = activeConversation

                    val builder = StringBuilder()
                    isStreaming.set(true)
                    try {
                        activeConversation.sendMessageAsync(userPrompt).collect { chunk ->
                            if (cancelRequested.get()) {
                                runCatching { activeConversation.cancelProcess() }
                                return@collect
                            }
                            builder.append(chunk.toString())
                            trySend(AiGenerationState.Streaming(builder.toString()))
                        }
                    } finally {
                        isStreaming.set(false)
                    }

                    if (cancelRequested.get()) {
                        trySend(AiGenerationState.Idle)
                    } else {
                        trySend(AiGenerationState.Completed(builder.toString().trim()))
                    }
                    close()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    releaseLocked()
                    trySend(
                        AiGenerationState.Error(
                            LocalizedContextHelper.wrap(context).getString(StringsR.string.data_ai_err_generate),
                        ),
                    )
                    close()
                }
            }
        }

        awaitClose {
            cancelRequested.set(true)
            if (isStreaming.get()) {
                scope.launch {
                    runCatching { conversation?.cancelProcess() }
                }
            }
            job.cancel()
        }
    }

    fun cancelGeneration() {
        cancelRequested.set(true)
        scope.launch {
            if (isStreaming.get()) {
                runCatching { conversation?.cancelProcess() }
            }
        }
    }

    fun releaseEngine() {
        cancelRequested.set(true)
        scope.launch {
            mutex.withLock {
                releaseLocked()
            }
        }
    }

    private fun initializeEngineWithFallback(modelPath: String): Engine {
        val cachePath = context.cacheDir.path
        return try {
            val gpuConfig = EngineConfig(
                modelPath = modelPath,
                backend = Backend.GPU(),
                cacheDir = cachePath,
            )
            Engine(gpuConfig).also { it.initialize() }
        } catch (_: Throwable) {
            val cpuConfig = EngineConfig(
                modelPath = modelPath,
                backend = Backend.CPU(),
                cacheDir = cachePath,
            )
            Engine(cpuConfig).also { it.initialize() }
        }
    }

    private suspend fun releaseLocked() {
        var waitAttempts = 0
        while (isStreaming.get() && waitAttempts < MAX_CANCEL_WAIT_ATTEMPTS) {
            runCatching { conversation?.cancelProcess() }
            delay(CANCEL_POLL_DELAY_MS)
            waitAttempts++
        }
        closeConversationLocked()
        val currentEngine = engine
        engine = null
        loadedModelPath = null
        if (currentEngine != null) {
            runCatching { currentEngine.close() }
        }
    }

    private fun closeConversationLocked() {
        val currentConversation = conversation
        conversation = null
        if (currentConversation != null) {
            runCatching { currentConversation.close() }
        }
    }

    companion object {
        private const val DEFAULT_TOP_K = 10
        private const val DEFAULT_TOP_P = 0.95
        private const val DEFAULT_TEMPERATURE = 0.7
        private const val CANCEL_POLL_DELAY_MS = 100L
        private const val MAX_CANCEL_WAIT_ATTEMPTS = 30
    }
}
