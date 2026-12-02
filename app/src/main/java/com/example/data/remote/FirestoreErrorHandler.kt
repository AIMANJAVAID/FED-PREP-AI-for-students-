package com.example.data.remote

import com.google.firebase.firestore.FirebaseFirestoreException

fun handleFirestoreError(exception: Throwable): String {
    if (exception is FirebaseFirestoreException) {
        return when (exception.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied by security rules. Please sign in with the owning Google account."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Cloud sync is temporarily unavailable. Check your internet connection and try again."
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Cloud sync timed out. Please retry."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "Requested cloud record was not found."
            FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                "This record already exists in cloud storage."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Cloud quota exceeded. Please try again later."
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "Cloud sync precondition failed. Please refresh and try again."
            FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                "Invalid academic data format rejected by cloud storage."
            else ->
                exception.localizedMessage ?: "Cloud sync error. Please try again."
        }
    }
    return exception.localizedMessage ?: "Unable to sync with cloud storage."
}
