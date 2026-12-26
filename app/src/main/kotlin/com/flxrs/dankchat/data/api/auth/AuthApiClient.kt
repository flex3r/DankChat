package com.flxrs.dankchat.data.api.auth

import com.flxrs.dankchat.data.api.ApiException
import com.flxrs.dankchat.data.api.auth.dto.ValidateDto
import com.flxrs.dankchat.data.api.auth.dto.ValidateErrorDto
import com.flxrs.dankchat.data.api.throwApiErrorOnFailure
import com.flxrs.dankchat.data.auth.AuthSettings
import com.flxrs.dankchat.utils.extensions.decodeOrNull
import com.flxrs.dankchat.utils.extensions.runCatchingCancellable
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

@Single
class AuthApiClient(
    private val authApi: AuthApi,
    private val json: Json,
) {
    suspend fun validateUser(token: String): Result<ValidateDto> = runCatchingCancellable {
        val response = authApi.validateUser(token)
        when {
            response.status.isSuccess() -> {
                response.body()
            }

            else -> {
                val error = json.decodeOrNull<ValidateErrorDto>(response.bodyAsText())
                throw ApiException(status = response.status, response.request.url, error?.message)
            }
        }
    }

    suspend fun revokeToken(
        token: String,
        clientId: String,
    ): Result<Unit> = runCatchingCancellable {
        val response = authApi.revokeToken(token, clientId)
        // 400 = token already invalid
        if (response.status != HttpStatusCode.BadRequest) {
            response.throwApiErrorOnFailure(json)
        }
    }

    fun validateScopes(scopes: List<String>): Boolean = scopes.containsAll(SCOPES)

    fun missingScopes(scopes: List<String>): Set<String> = SCOPES - scopes.toSet()

    companion object {
        private const val BASE_LOGIN_URL = "https://id.twitch.tv/oauth2/authorize?response_type=token"
        const val REDIRECT_URL = "https://flxrs.com/dankchat"
        val SCOPES =
            setOf(
                "channel:edit:commercial",
                "channel:manage:broadcast",
                "channel:manage:moderators",
                "channel:manage:polls",
                "channel:manage:predictions",
                "channel:manage:raids",
                "channel:manage:vips",
                "channel:moderate",
                "channel:read:polls",
                "channel:read:predictions",
                "channel:read:redemptions",
                "chat:edit",
                "chat:read",
                "moderator:manage:announcements",
                "moderator:manage:automod",
                "moderator:manage:automod_settings",
                "moderator:manage:banned_users",
                "moderator:manage:blocked_terms",
                "moderator:manage:chat_messages",
                "moderator:manage:chat_settings",
                "moderator:manage:shield_mode",
                "moderator:manage:shoutouts",
                "moderator:manage:unban_requests",
                "moderator:manage:warnings",
                "moderator:read:chatters",
                "moderator:read:followers",
                "moderator:read:moderators",
                "moderator:read:vips",
                "user:manage:blocked_users",
                "user:manage:chat_color",
                "user:manage:whispers",
                "user:read:blocked_users",
                "user:read:chat",
                "user:read:emotes",
                "user:read:follows",
                "user:write:chat",
                "whispers:edit",
                "whispers:read",
            )
        val LOGIN_URL = "$BASE_LOGIN_URL&client_id=${AuthSettings.DEFAULT_CLIENT_ID}&redirect_uri=$REDIRECT_URL&scope=${SCOPES.joinToString(separator = "+")}"
    }
}
