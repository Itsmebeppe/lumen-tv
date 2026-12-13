package com.itsmebeppe.lumentv.core.result

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** État d'un écran : chargement, contenu, vide ou erreur. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data object Empty : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
}

/** Message lisible pour l'utilisateur, en français. */
fun Throwable.toUserMessage(): String = when (this) {
    is HttpException -> when (code()) {
        404 -> "Contenu introuvable."
        in 500..599 -> "Le serveur vidéo rencontre un problème (${code()}). Réessaie plus tard."
        else -> "Le serveur a refusé la demande (${code()})."
    }
    is IOException -> "Connexion impossible. Vérifie le réseau de ta TV."
    is SerializationException -> "Réponse du serveur illisible."
    else -> message ?: "Une erreur inattendue est survenue."
}
