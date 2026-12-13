package com.brbeamah.mynotes.data.sync

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.tasks.await

sealed class DriveAuthResult {
    data class Authorized(val accessToken: String) : DriveAuthResult()
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthResult()
    data class Error(val message: String) : DriveAuthResult()
}

class DriveAuthManager(private val context: Context) {

    companion object {
        const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive"
    }

    private val authClient by lazy { Identity.getAuthorizationClient(context) }

    suspend fun requestAccessToken(): DriveAuthResult {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_SCOPE)))
                .build()
            val result = authClient.authorize(request).await()
            val token = result.accessToken
            if (result.hasResolution() && result.pendingIntent != null) {
                DriveAuthResult.NeedsConsent(result.pendingIntent!!)
            } else if (!token.isNullOrBlank()) {
                DriveAuthResult.Authorized(token)
            } else {
                DriveAuthResult.Error("No Drive access token returned. Check Google Cloud OAuth setup.")
            }
        } catch (e: Exception) {
            DriveAuthResult.Error(e.localizedMessage ?: "Google Drive authorization failed")
        }
    }

    fun extractTokenFromConsentResult(data: Intent?): DriveAuthResult {
        if (data == null) return DriveAuthResult.Error("Authorization canceled")
        return try {
            val result = authClient.getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthResult.Authorized(token)
            } else {
                DriveAuthResult.Error("Authorization completed without an access token")
            }
        } catch (e: Exception) {
            DriveAuthResult.Error(e.localizedMessage ?: "Failed to read authorization result")
        }
    }
}
