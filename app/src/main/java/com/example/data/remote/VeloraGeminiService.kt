package com.example.data.remote

import android.util.Log
import com.example.domain.WealthContextSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

object VeloraGeminiService {
    private const val TAG = "VeloraGeminiService"
    private const val MODEL_NAME = "gemini-3.8-flash"

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    "You are VELORA Intelligence, an exclusive personal wealth analyst inside an Android personal finance app. " +
                        "STRICT RULE: Only cite numbers present in the VERIFIED VELORA LOCAL DATABASE SNAPSHOT provided in the prompt. " +
                        "NEVER invent, extrapolate silently, or fabricate balances, returns, or dates. " +
                        "Clearly distinguish actual recorded data from projected estimates. Keep responses concise, structured, and helpful."
                )
            }
        )
    }

    sealed interface GeminiStreamState {
        data object Loading : GeminiStreamState
        data class Streaming(val text: String) : GeminiStreamState
        data class Success(val text: String) : GeminiStreamState
        data class Error(val message: String) : GeminiStreamState
    }

    fun streamGroundedExplanation(
        userQuestion: String,
        deterministicAnswer: String,
        snapshot: WealthContextSnapshot,
        isIndonesian: Boolean
    ): Flow<GeminiStreamState> = flow {
        emit(GeminiStreamState.Loading)
        val prompt = buildString {
            appendLine(snapshot.toGroundedPromptSummary(isIndonesian))
            appendLine()
            appendLine("Deterministic Engine Verified Answer: $deterministicAnswer")
            appendLine()
            appendLine("User Question: $userQuestion")
            appendLine()
            if (isIndonesian) {
                appendLine("Berikan penjelasan strategis singkat (maksimal 4 poin) berdasarkan angka terverifikasi di atas tanpa mengubah angka apa pun.")
            } else {
                appendLine("Provide a concise strategic explanation (max 4 bullet points) grounded strictly in the verified figures above without altering any number.")
            }
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(45_000L) {
                model.generateContentStream(prompt).collect { chunk ->
                    val chunkText = chunk.text.orEmpty()
                    if (chunkText.isNotEmpty()) {
                        accumulated.append(chunkText)
                        emit(GeminiStreamState.Streaming(accumulated.toString()))
                    }
                }
            }
            if (accumulated.isNotBlank()) {
                emit(GeminiStreamState.Success(accumulated.toString()))
            } else {
                emit(
                    GeminiStreamState.Error(
                        if (isIndonesian) "Gemini tidak mengembalikan teks." else "Gemini returned an empty response."
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out", e)
            emit(
                GeminiStreamState.Error(
                    if (isIndonesian) "Koneksi Gemini AI habis waktu (45 detik). Jawaban deterministik offline tetap berlaku."
                    else "Gemini AI request timed out (45s). The verified offline calculation remains active."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini streaming failed", e)
            emit(
                GeminiStreamState.Error(
                    e.localizedMessage
                        ?: if (isIndonesian) "Gagal menghubungi Gemini AI." else "Failed to reach Gemini AI."
                )
            )
        }
    }
}
