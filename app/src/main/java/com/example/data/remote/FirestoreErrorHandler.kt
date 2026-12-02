package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val isRetryable: Boolean = false) : UiState<Nothing>
}

object FirestoreErrorHandler {
    private const val TAG = "FirestoreError"

    fun userFacingMessage(e: Throwable, operationType: OperationType, path: String): String {
        if (e is FirebaseFirestoreException) {
            val user = FirebaseAuth.getInstance().currentUser
            Log.e(
                TAG,
                "Firestore ${operationType.name} error at '$path' [uid=${user?.uid ?: "anon"}]: code=${e.code}, msg=${e.message}",
                e
            )
            return when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Sem permissão para realizar esta operação."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Registro não encontrado na nuvem."
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Sem conexão com a nuvem no momento. Tente novamente."
                FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                    "Dados inválidos enviados para a nuvem."
                else -> "Erro ao sincronizar com a nuvem: ${e.localizedMessage ?: "tente novamente"}"
            }
        }
        Log.e(TAG, "Unexpected error during ${operationType.name} at '$path': ${e.message}", e)
        return e.localizedMessage ?: "Erro inesperado ao sincronizar com a nuvem."
    }

    fun isRetryable(e: Throwable): Boolean {
        return e is FirebaseFirestoreException && (
            e.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
            )
    }
}
