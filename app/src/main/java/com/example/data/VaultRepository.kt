package com.example.data

import com.example.BuildConfig

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.example.security.DeviceKeyUnavailableException
import com.example.security.DeviceKeyMetadata
import com.example.security.LocalBindingKeyUnavailableException
import com.example.security.LocalBindingDataUnavailableException
import com.example.security.LocalBindingRecordNoLongerExistsException
import com.example.security.LocalRecoveryPendingReason
import com.example.security.PersistedGlobalDeviceBanMarker
import com.example.security.GlobalDeviceBanMarkerUnavailableException
import com.example.security.GlobalDeviceBanMarkerMismatchException
import com.example.security.DeviceSigningBackend
import com.example.security.InMemoryTokenVault
import com.example.security.PersistedDeviceBinding
import com.example.security.PersistedPendingDeviceAttestation
import com.example.security.RequestProofSigner
import com.example.security.SecureBindingStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.net.URI
import java.security.MessageDigest
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response as OkHttpResponse
import okio.Buffer
import okio.BufferedSink
import okio.ForwardingSink
import okio.buffer
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

sealed class VaultResult<out T> {
    data class Success<T>(val data: T) : VaultResult<T>()
    data class Failure(
        val code: String,
        val message: String,
        val httpStatus: Int? = null,
    ) : VaultResult<Nothing>()
}

private data class RecipientRequestProof(
    val authorization: String,
    val deviceId: String,
    val timestamp: String,
    val nonce: String,
    val signature: String,
)

private suspend fun Call.awaitResponse(): OkHttpResponse =
    suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation {
            // A coroutine cancellation (page switch, Reader backgrounding,
            // document unlink, or ViewModel clear) must abort the HTTP socket.
            cancel()
        }
        enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                continuation.resumeWith(Result.failure(error))
            }

            override fun onResponse(call: Call, response: OkHttpResponse) {
                continuation.resume(response) { _, value, _ ->
                    // Prompt cancellation may win after the response arrives
                    // but before the continuation consumes it. Do not leak the
                    // response body/socket in that race.
                    value.close()
                }
            }
        })
    }

private fun ownerUploadOperationFingerprint(
    serverUrl: String,
    sourceIdentity: String,
    fileName: String,
    title: String,
    recipientLabel: String,
    ownerNote: String,
    folderId: String?,
    pdfBytes: ByteArray,
): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val values = listOf(
        "foliovault-owner-pdf-upload-v1",
        serverUrl,
        sourceIdentity,
        fileName,
        title.trim(),
        recipientLabel.trim(),
        ownerNote.trim(),
        folderId.orEmpty(),
        MessageDigest.getInstance("SHA-256").digest(pdfBytes).joinToString("") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        },
    )
    values.forEach { value ->
        val bytes = value.toByteArray(Charsets.UTF_8)
        digest.update(bytes.size.toString().toByteArray(Charsets.US_ASCII))
        digest.update(0)
        digest.update(bytes)
    }
    return digest.digest().joinToString("") { byte ->
        (byte.toInt() and 0xff).toString(16).padStart(2, '0')
    }
}
class VaultRepository(
    private val bindingStore: SecureBindingStore,
    private val keyManager: DeviceSigningBackend,
    private val tokenVault: InMemoryTokenVault,
    private val installationIdentityHashProvider: () -> String? = { null },
) {
    private val globalDeviceBanMutex = Mutex()
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val errorAdapter = moshi.adapter(ApiErrorWrapperDto::class.java)

    // Strictly NO HTTP disk cache and NO sensitive header/body logging
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(null)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(65, TimeUnit.SECONDS)
        .writeTimeout(300, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var serverClockOffsetSeconds: Long = 0L

    fun currentServerUrlOrDefault(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your cloud API server URL."))
        }
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase() ?: return Result.failure(
                IllegalArgumentException("Server URL must include a valid host."),
            )
            val path = uri.rawPath.orEmpty()
            if (
                uri.rawUserInfo != null ||
                uri.rawQuery != null ||
                uri.rawFragment != null ||
                (path.isNotEmpty() && path != "/")
            ) {
                return Result.failure(
                    IllegalArgumentException(
                        "Enter the server origin only. Do not include credentials, an API path, query or fragment.",
                    ),
                )
            }
            val isLocalHost = host == "10.0.2.2" || host == "127.0.0.1" || host == "localhost"
            if (uri.port == 0 || uri.port > 65_535) {
                return Result.failure(IllegalArgumentException("Server URL contains an invalid port."))
            }
            if (scheme != "https" && !(scheme == "http" && isLocalHost)) {
                return Result.failure(
                    IllegalArgumentException("HTTPS is required for all remote FolioVault servers."),
                )
            }
            Result.success(trimmed)
        } catch (_: Exception) {
            Result.failure(IllegalArgumentException("Enter a valid HTTPS server URL."))
        }
    }

    private fun buildApi(baseUrl: String): FolioVaultApi {
        return Retrofit.Builder()
            .baseUrl("$baseUrl/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FolioVaultApi::class.java)
    }

    suspend fun loadSavedServerUrl(): String {
        val saved = bindingStore.loadServerUrl() ?: DEFAULT_PLACEHOLDER_URL
        return currentServerUrlOrDefault(saved).getOrElse { DEFAULT_PLACEHOLDER_URL }
    }

    suspend fun saveServerUrl(url: String) {
        val normalized = currentServerUrlOrDefault(url).getOrElse { throw it }
        bindingStore.saveServerUrl(normalized)
    }

    suspend fun loadBindings(): List<PersistedDeviceBinding> {
        // Each grant retains the exact endpoint that issued it. A user's current
        // endpoint selection applies only to new activation and Owner operations.
        return bindingStore.loadBindings()
    }

    fun hasValidRecipientTokenInMemory(binding: PersistedDeviceBinding): Boolean {
        val token = tokenVault.recipientToken(binding.deviceId) ?: return false
        val nowSec = adjustedEpochSeconds()
        return token.isNotBlank() && tokenVault.recipientTokenExpiresAtEpochSec(binding.deviceId) > nowSec + 15
    }

    fun recipientTokenExpiresAtEpoch(binding: PersistedDeviceBinding): Long =
        tokenVault.recipientTokenExpiresAtEpochSec(binding.deviceId)

    fun clearRecipientToken(binding: PersistedDeviceBinding) {
        tokenVault.clearRecipientToken(binding.deviceId)
    }

    fun clearRecipientTokens() {
        tokenVault.clearRecipientTokens()
    }

    suspend fun pendingLocalRecoveryReason(): LocalRecoveryPendingReason? =
        bindingStore.loadUnrecoverableLocalRecoveryPending()

    suspend fun resetUnrecoverableLocalRecipientVault(
        reason: LocalRecoveryPendingReason,
    ) = withContext(Dispatchers.IO) {
        // A Global Device Ban always takes precedence over local grant-data reset.
        // Keep the original signing key: it is the only identity accepted by the
        // server-side recovery lock.
        if (bindingStore.loadGlobalDeviceBanMarker() != null) {
            throw GlobalDeviceBanMarkerMismatchException(
                "The installation is globally banned. Its original signing key must be retained for recovery.",
            )
        }
        // This durable marker is deliberately the first persistent mutation. If the
        // process stops during any following cleanup step, startup must not expose
        // NeedsActivation until the user explicitly resumes and completes recovery.
        bindingStore.markUnrecoverableLocalRecoveryPending(reason)
        tokenVault.clearRecipientTokens()
        bindingStore.resetUnrecoverableLocalData()
        // Re-check after local data cleanup: a global-ban response may have arrived
        // while the reset was running. In that case, preserve the Keystore identity.
        if (bindingStore.loadGlobalDeviceBanMarker() != null) {
            throw GlobalDeviceBanMarkerMismatchException(
                "A global device restriction appeared during local reset. The original signing key was retained.",
            )
        }
        keyManager.deleteDeviceKey(DeviceSigningBackend.DEFAULT_DEVICE_KEY_ALIAS)
        // Clear the marker only after both encrypted grant storage/AES and the
        // installation-wide signing alias have been removed successfully.
        bindingStore.clearUnrecoverableLocalRecoveryPending()
    }

    fun ownerSessionToken(): String? = tokenVault.ownerSessionToken
    fun ownerCredentialVersion(): Int = tokenVault.ownerCredentialVersion
    fun ownerSessionExpiresAtEpoch(): Long = tokenVault.ownerSessionExpiresAtEpochSec

    /**
     * Detaches the in-memory Owner token before switching API origins. The token
     * is returned only to the caller's short-lived logout coroutine and is never
     * written to DataStore, SavedState, UI state or logs.
     */
    fun detachOwnerSessionForServerChange(): String? {
        val token = tokenVault.ownerSessionToken
        tokenVault.clearOwnerSession()
        return token
    }

    suspend fun logoutDetachedOwnerSession(serverUrl: String, detachedToken: String?) =
        withContext(Dispatchers.IO) {
            if (detachedToken.isNullOrBlank()) return@withContext VaultResult.Success(Unit)
            val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure(
                    "INVALID_URL",
                    it.message ?: "The previous server URL is invalid.",
                )
            }
            when (val result = safeApiCall {
                buildApi(normalizedUrl).ownerLogout("Bearer $detachedToken")
            }) {
                is VaultResult.Failure -> result
                is VaultResult.Success -> VaultResult.Success(Unit)
            }
        }

    suspend fun loadGlobalDeviceBanMarker(): PersistedGlobalDeviceBanMarker? =
        bindingStore.loadGlobalDeviceBanMarker()

    suspend fun persistGlobalDeviceBan(binding: PersistedDeviceBinding): VaultResult<Unit> =
        persistGlobalDeviceBan(binding.serverUrl, binding.keyFingerprint)

    private suspend fun persistGlobalDeviceBan(serverUrl: String, keyFingerprint: String): VaultResult<Unit> =
        withContext(Dispatchers.IO) {
            globalDeviceBanMutex.withLock {
                // Revoke every in-memory Recipient token before persistence. Token
                // publication uses this same mutex, so an older successful renewal
                // cannot reinsert a token after the durable ban transaction commits.
                tokenVault.clearRecipientTokens()
                try {
                    val normalizedUrl = serverUrl.trim().trimEnd('/')
                    val normalizedFingerprint = keyFingerprint.trim().uppercase()
                    val existing = bindingStore.loadGlobalDeviceBanMarker()
                    if (
                        existing != null &&
                        (
                            existing.serverUrl != normalizedUrl ||
                                existing.keyFingerprint != normalizedFingerprint
                        )
                    ) {
                        return@withLock VaultResult.Failure(
                            "GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED",
                            "A different installation-wide server/key restriction is already persisted. It will not be overwritten; restore the original server and signing identity.",
                        )
                    }
                    bindingStore.markGlobalDeviceBan(normalizedUrl, normalizedFingerprint)
                    VaultResult.Success(Unit)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    VaultResult.Failure(
                        "GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED",
                        error.message ?: "The installation-wide restriction could not be persisted. Access remains blocked in this process; retry local storage.",
                    )
                }
            }
        }

    /**
     * All operations that can expose Recipient data or publish an access token
     * pass through this gate. Marker writes take the same mutex. If a ban is
     * already durable, every grant on this installation is blocked regardless
     * of the binding's document or server origin.
     */
    private suspend fun <T> withRecipientAccessGate(
        binding: PersistedDeviceBinding,
        action: () -> VaultResult<T>,
    ): VaultResult<T> = globalDeviceBanMutex.withLock {
        val marker = try {
            bindingStore.loadGlobalDeviceBanMarker()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            tokenVault.clearRecipientTokens()
            return@withLock VaultResult.Failure(
                "GLOBAL_DEVICE_BAN_MARKER_UNAVAILABLE",
                error.message ?: "The installation-wide restriction marker cannot be verified. Access remains blocked.",
            )
        }
        if (marker != null) {
            tokenVault.clearRecipientTokens()
            val identityMatches =
                marker.serverUrl == binding.serverUrl.trim().trimEnd('/') &&
                    marker.keyFingerprint.equals(binding.keyFingerprint, ignoreCase = true)
            return@withLock VaultResult.Failure(
                "DEVICE_POLICY_BANNED",
                if (identityMatches) {
                    "The installation-wide device restriction is active for this signing identity."
                } else {
                    "An installation-wide device restriction is active for a different server or signing identity. No Recipient access is allowed."
                },
            )
        }
        action()
    }

    internal suspend fun publishRecipientTokenIfAllowed(
        binding: PersistedDeviceBinding,
        accessToken: String,
        expiresAtEpochSeconds: Long,
    ): VaultResult<Unit> = withRecipientAccessGate(binding) {
        tokenVault.setRecipientToken(binding.deviceId, accessToken, expiresAtEpochSeconds)
        VaultResult.Success(Unit)
    }

    /**
     * Every authenticated Recipient endpoint can surface a server-side Global
     * Device Ban, not only activation/challenge/token exchange. Persist that
     * policy immediately so local unlink/recovery cannot discard the signing key.
     */
    internal suspend fun persistGlobalBanOnRecipientFailure(
        binding: PersistedDeviceBinding,
        failure: VaultResult.Failure,
    ): VaultResult.Failure {
        if (failure.code != "DEVICE_POLICY_BANNED") return failure
        return when (val markerResult = persistGlobalDeviceBan(binding)) {
            is VaultResult.Failure -> markerResult
            is VaultResult.Success -> failure
        }
    }

    internal suspend fun <T> safeRecipientApiCall(
        binding: PersistedDeviceBinding,
        block: suspend () -> Response<T>,
    ): VaultResult<T> {
        val preflight = withRecipientAccessGate(binding) {
            VaultResult.Success(Unit)
        }
        if (preflight is VaultResult.Failure) return preflight

        return when (val result = safeApiCall(block)) {
            is VaultResult.Failure -> persistGlobalBanOnRecipientFailure(binding, result)
            is VaultResult.Success -> withRecipientAccessGate(binding) { result }
        }
    }

    suspend fun checkInstallationPolicyStatus(serverUrl: String): VaultResult<Boolean> = withContext(Dispatchers.IO) {
        val installationIdentityHash = runCatching { installationIdentityHashProvider() }.getOrNull()
            ?: return@withContext VaultResult.Failure(
                "INSTALLATION_IDENTITY_UNAVAILABLE",
                "Android could not provide a stable installation identity. Activation is blocked until device policy can be verified.",
            )
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        when (val result = safeApiCall {
            buildApi(normalizedUrl).installationPolicyStatus(
                InstallationPolicyStatusRequestDto(installationIdentityHash),
            )
        }) {
            is VaultResult.Success -> VaultResult.Success(result.data.isGlobalDeviceBanned)
            is VaultResult.Failure -> result
        }
    }

    suspend fun activateDevice(
        serverUrl: String,
        activationCode: String,
    ): VaultResult<PersistedDeviceBinding> = withContext(Dispatchers.IO) {
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        val installationIdentityHash = runCatching { installationIdentityHashProvider() }.getOrNull()

        val banMarker = try {
            bindingStore.loadGlobalDeviceBanMarker()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: GlobalDeviceBanMarkerUnavailableException) {
            return@withContext VaultResult.Failure(
                "GLOBAL_DEVICE_BAN_MARKER_UNAVAILABLE",
                error.message ?: "The saved installation restriction cannot be verified. Recovery remains blocked.",
            )
        }

        if (banMarker != null && banMarker.serverUrl != normalizedUrl) {
            return@withContext VaultResult.Failure(
                "GLOBAL_DEVICE_BAN_SERVER_MISMATCH",
                "This installation is restricted to its previously saved FolioVault server. Restore access using the same server origin.",
            )
        }

        try {
            bindingStore.saveServerUrl(normalizedUrl)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return@withContext VaultResult.Failure(
                "LOCAL_STORAGE_ERROR",
                "This device could not save the Recipient server setting. Check local storage and try again.",
            )
        }

        val existingBindings = try {
            bindingStore.loadBindings()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: LocalBindingKeyUnavailableException) {
            return@withContext VaultResult.Failure(
                "LOCAL_BINDING_KEY_UNAVAILABLE",
                "The local encryption key is unavailable. Recover the existing local vault before activating another document.",
            )
        } catch (_: LocalBindingDataUnavailableException) {
            return@withContext VaultResult.Failure(
                "LOCAL_BINDING_DATA_UNAVAILABLE",
                "The saved local document records cannot be verified. Recover the local vault before activating another document.",
            )
        } catch (_: Exception) {
            return@withContext VaultResult.Failure(
                "LOCAL_BINDING_STORE_UNAVAILABLE",
                "The existing local document records could not be read. No new activation request was sent.",
            )
        }

        val api = buildApi(normalizedUrl)
        val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".take(100).ifBlank { "Android Device" }
        var pendingAttestation: PersistedPendingDeviceAttestation? = null
        val activationDigest = MessageDigest.getInstance("SHA-256")
            .digest(activationCode.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val hasExistingServerIdentity = banMarker != null || existingBindings.isNotEmpty()

        var savedPending = try {
            bindingStore.loadPendingDeviceAttestation()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: LocalBindingKeyUnavailableException) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_KEY_UNAVAILABLE",
                error.message ?: "The pending activation proof cannot be decrypted. The existing device identity is preserved.",
            )
        } catch (error: LocalBindingDataUnavailableException) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                error.message ?: "The pending activation proof cannot be verified. The existing device identity is preserved.",
            )
        }

        var savedReplacement = try {
            bindingStore.loadPendingDeviceAttestationReplacement()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: LocalBindingKeyUnavailableException) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_KEY_UNAVAILABLE",
                error.message ?: "The encrypted attestation replacement cannot be recovered.",
            )
        } catch (error: LocalBindingDataUnavailableException) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                error.message ?: "The encrypted attestation replacement cannot be verified.",
            )
        } catch (_: Exception) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                "The encrypted attestation replacement could not be read. The original key is preserved.",
            )
        }

        if (savedPending != null && savedPending.serverUrl != normalizedUrl) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_SERVER_MISMATCH",
                "A pending activation belongs to a different server. No device identity or proof was changed.",
            )
        }
        if (savedReplacement != null && savedReplacement.serverUrl != normalizedUrl) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_SERVER_MISMATCH",
                "A pending attestation replacement belongs to a different server. No device identity or proof was changed.",
            )
        }

        val pendingForActivation = savedReplacement ?: savedPending
        if (pendingForActivation != null &&
            pendingForActivation.activationCodeSha256 != activationDigest
        ) {
            val pendingKeyMatchesCommittedGrant = existingBindings.any { binding ->
                binding.serverUrl == pendingForActivation.serverUrl &&
                    pendingForActivation.keyFingerprint != null &&
                    binding.keyFingerprint.equals(pendingForActivation.keyFingerprint, ignoreCase = true)
            }
            if (pendingKeyMatchesCommittedGrant) {
                // Activation committed before local cleanup. Clear both encrypted
                // pending records only because the same key is now locally committed.
                bindingStore.clearPendingDeviceAttestation()
                savedPending = null
                savedReplacement = null
            } else {
                val nowEpochSeconds = System.currentTimeMillis() / 1000L
                if (
                    savedReplacement != null &&
                    savedReplacement.expiresAtEpochSeconds > nowEpochSeconds
                ) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_REPLACEMENT_IN_PROGRESS",
                        "A newer attestation replacement is already pending. Resume it with the same Owner-issued activation code.",
                    )
                }
                if (
                    savedReplacement != null &&
                    savedPending?.activationCodeSha256 == activationDigest
                ) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_REPLACEMENT_EXPIRED",
                        "The previous replacement challenge expired. Request a new Owner-issued activation code before restarting recovery.",
                    )
                }
                if (!canRestartExpiredFirstActivationAttestation(
                        pending = pendingForActivation,
                        newActivationCodeSha256 = activationDigest,
                        serverUrl = normalizedUrl,
                        nowEpochSeconds = nowEpochSeconds,
                        existingBindings = existingBindings,
                        banMarker = banMarker,
                    )
                ) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_IDENTITY_MISMATCH",
                        "A different activation is pending, but its first-attestation challenge has not expired or this installation has a saved binding/restriction. No key or pending authorization was changed.",
                    )
                }

                // The server is the authority for whether this key has ever been
                // registered. A local empty binding list alone is not proof that it
                // is unregistered. Ask for a challenge using the original public key.
                val existingForReplacement = try {
                    keyManager.getExistingDeviceKeyIfPresent()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_KEY_UNAVAILABLE",
                        "The existing Android Keystore identity cannot be checked. No key was deleted.",
                    )
                }
                if (
                    pendingForActivation.keyFingerprint != null &&
                    existingForReplacement == null
                ) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_KEY_LOST",
                        "The original pending Android Keystore key is unavailable. A replacement will not be generated.",
                    )
                }
                if (
                    pendingForActivation.publicKeySpkiB64 != null &&
                    existingForReplacement?.publicKeySpkiB64 != pendingForActivation.publicKeySpkiB64
                ) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_KEY_MISMATCH",
                        "The current Android Keystore key does not match the encrypted pending identity. No key was deleted.",
                    )
                }
                if (
                    pendingForActivation.keyFingerprint != null &&
                    existingForReplacement != null &&
                    !pendingForActivation.keyFingerprint.equals(
                        existingForReplacement.fingerprint,
                        ignoreCase = true,
                    )
                ) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_KEY_MISMATCH",
                        "The current Android Keystore fingerprint does not match the encrypted pending identity. No key was deleted.",
                    )
                }

                val freshChallengeResult = safeApiCall {
                    api.createActivationAttestationChallenge(
                        ActivationAttestationChallengeRequestDto(
                            activationCode = activationCode.trim(),
                            publicKeySpkiB64 = existingForReplacement?.publicKeySpkiB64,
                    installationIdentityHash = installationIdentityHash,
                        ),
                    )
                }
                val freshChallenge = when (freshChallengeResult) {
                    is VaultResult.Success -> freshChallengeResult.data
                    is VaultResult.Failure -> {
                        if (
                            freshChallengeResult.code == "DEVICE_POLICY_BANNED" &&
                            existingForReplacement != null
                        ) {
                            val markerResult = persistGlobalDeviceBan(
                                normalizedUrl,
                                existingForReplacement.fingerprint,
                            )
                            if (markerResult is VaultResult.Failure) return@withContext markerResult
                        }
                        return@withContext freshChallengeResult
                    }
                }
                if (!freshChallenge.required) {
                    return@withContext VaultResult.Failure(
                        "ATTESTATION_RECOVERY_UNAVAILABLE",
                        "The server did not issue a fresh Android attestation challenge. The original key and pending authorization remain unchanged.",
                    )
                }
                val freshChallengeId = freshChallenge.challengeId
                    ?: return@withContext VaultResult.Failure(
                        "ATTESTATION_CHALLENGE_INVALID",
                        "The server omitted the replacement challenge ID.",
                    )
                val freshChallengeB64 = freshChallenge.challengeB64
                    ?: return@withContext VaultResult.Failure(
                        "ATTESTATION_CHALLENGE_INVALID",
                        "The server omitted the replacement challenge bytes.",
                    )
                val freshExpiry = freshChallenge.expiresAt?.let { parseIsoEpochSeconds(it) }
                    ?: return@withContext VaultResult.Failure(
                        "ATTESTATION_CHALLENGE_INVALID",
                        "The server omitted the replacement challenge expiry.",
                    )
                val freshChallengeBytes = try {
                    android.util.Base64.decode(freshChallengeB64, android.util.Base64.DEFAULT)
                } catch (_: IllegalArgumentException) {
                    return@withContext VaultResult.Failure(
                        "ATTESTATION_CHALLENGE_INVALID",
                        "The server returned malformed replacement challenge bytes.",
                    )
                }
                if (
                    freshChallengeId.length != 36 ||
                    freshChallengeBytes.size != 32 ||
                    freshExpiry <= nowEpochSeconds
                ) {
                    freshChallengeBytes.fill(0)
                    return@withContext VaultResult.Failure(
                        "ATTESTATION_CHALLENGE_INVALID",
                        "The replacement challenge ID, bytes or expiry are invalid.",
                    )
                }
                freshChallengeBytes.fill(0)

                if (freshChallenge.proofOnly && existingForReplacement == null) {
                    return@withContext VaultResult.Failure(
                        "ACTIVATION_RECOVERY_IDENTITY_MISMATCH",
                        "The server requires proof from an already registered key, but the original Android Keystore identity is unavailable.",
                    )
                }

                val serverAllowsNewFirstActivationKey = serverAllowsFirstActivationKeyReplacement(
                    challengeRequired = freshChallenge.required,
                    proofOnly = freshChallenge.proofOnly,
                )
                if (!freshChallenge.proofOnly && !serverAllowsNewFirstActivationKey) {
                    return@withContext VaultResult.Failure(
                        "ATTESTATION_RECOVERY_UNAVAILABLE",
                        "The server did not authorize a new first-activation key. The original key remains intact.",
                    )
                }
                val replacementRecord = PersistedPendingDeviceAttestation(
                    serverUrl = normalizedUrl,
                    activationCodeSha256 = activationDigest,
                    challengeId = freshChallengeId,
                    challengeB64 = freshChallengeB64,
                    expiresAtEpochSeconds = freshExpiry,
                    publicKeySpkiB64 = existingForReplacement?.publicKeySpkiB64.takeUnless {
                        serverAllowsNewFirstActivationKey
                    },
                    keyFingerprint = existingForReplacement?.fingerprint.takeUnless {
                        serverAllowsNewFirstActivationKey
                    },
                    keySecurityLevel = existingForReplacement?.securityLevel?.apiValue.takeUnless {
                        serverAllowsNewFirstActivationKey
                    },
                    certificateChainB64 = emptyList(),
                    requiresCertificateAttestation = serverAllowsNewFirstActivationKey,
                    replacementSourceKeyFingerprint = existingForReplacement?.fingerprint.takeIf {
                        serverAllowsNewFirstActivationKey
                    },
                    replacementSourcePublicKeySpkiB64 = existingForReplacement?.publicKeySpkiB64.takeIf {
                        serverAllowsNewFirstActivationKey
                    },
                )
                try {
                    bindingStore.savePendingDeviceAttestationReplacement(replacementRecord)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: LocalBindingKeyUnavailableException) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_KEY_UNAVAILABLE",
                        "The new recovery challenge could not be saved securely. The old pending authorization and key remain intact.",
                    )
                } catch (_: LocalBindingDataUnavailableException) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                        "The new recovery challenge could not be encrypted and verified. The old pending authorization remains intact.",
                    )
                } catch (_: Exception) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                        "The new recovery challenge could not be durably saved. The old pending authorization and key remain intact.",
                    )
                }
                savedReplacement = replacementRecord
            }
        }

        // While a separate replacement intent exists, the older pending record is
        // deliberately retained on disk but must not be treated as this activation.
        if (savedReplacement != null && savedPending?.activationCodeSha256 != activationDigest) {
            savedPending = null
        }

        // Reuse of an existing signing key must also be proved to the server. This
        // challenge is not embedded into the old key's immutable certificate; the
        // backend accepts it only for the exact public key it already has on record.
        val keyMeta = try {
            var recoveredDeviceKey: DeviceKeyMetadata? = null
            if (savedReplacement != null) {
                val replacement = savedReplacement!!
                if (replacement.activationCodeSha256 != activationDigest) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_REPLACEMENT_IN_PROGRESS",
                        "The pending replacement belongs to a different Owner-issued activation code.",
                    )
                }
                if (replacement.expiresAtEpochSeconds <= System.currentTimeMillis() / 1000L) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_EXPIRED",
                        "The replacement attestation challenge expired. Request a new Owner-issued activation code; the original key remains preserved.",
                    )
                }
                if (existingBindings.isNotEmpty() || banMarker != null) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_IDENTITY_MISMATCH",
                        "A local binding or installation restriction now exists. The replacement is blocked and no key will be deleted.",
                    )
                }
                val replacementChallengeBytes = try {
                    android.util.Base64.decode(replacement.challengeB64, android.util.Base64.DEFAULT)
                } catch (_: IllegalArgumentException) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_INVALID",
                        "The encrypted replacement challenge is malformed.",
                    )
                }
                if (replacementChallengeBytes.size != 32) {
                    replacementChallengeBytes.fill(0)
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_INVALID",
                        "The encrypted replacement challenge must contain exactly 32 bytes.",
                    )
                }

                val (completedDeviceKey, completedCertificateChain) = try {
                    val existingReplacementKey = keyManager.getExistingDeviceKeyIfPresent()
                    if (!replacement.requiresCertificateAttestation) {
                        val existing = existingReplacementKey
                            ?: return@withContext VaultResult.Failure(
                                "PENDING_ATTESTATION_KEY_LOST",
                                "The already registered Android Keystore key is unavailable. A replacement cannot be created.",
                            )
                        if (
                            replacement.publicKeySpkiB64 != existing.publicKeySpkiB64 ||
                            replacement.keyFingerprint.isNullOrBlank() ||
                            !replacement.keyFingerprint.equals(existing.fingerprint, ignoreCase = true) ||
                            (replacement.keySecurityLevel != null &&
                                replacement.keySecurityLevel != existing.securityLevel.apiValue)
                        ) {
                            return@withContext VaultResult.Failure(
                                "PENDING_DEVICE_PROOF_IDENTITY_MISMATCH",
                                "The proof-only replacement does not match the original registered Android Keystore identity.",
                            )
                        }
                        existing to emptyList()
                    } else {
                        val previousFingerprint = replacement.replacementSourceKeyFingerprint
                        val existingKeyHasSourceFingerprint = existingReplacementKey != null &&
                            !previousFingerprint.isNullOrBlank() &&
                            existingReplacementKey.fingerprint.equals(previousFingerprint, ignoreCase = true)
                        val attested = if (existingKeyHasSourceFingerprint) {
                            val sourceKey = existingReplacementKey
                                ?: return@withContext VaultResult.Failure(
                                    "PENDING_ATTESTATION_KEY_UNAVAILABLE",
                                    "The original source key is no longer available. No key was deleted.",
                                )
                            if (!pendingAttestationSourceKeyMatches(
                                    replacement,
                                    sourceKey.fingerprint,
                                    sourceKey.publicKeySpkiB64,
                                )) {
                                return@withContext VaultResult.Failure(
                                    "PENDING_ATTESTATION_KEY_MISMATCH",
                                    "The source fingerprint matches but the full public key does not. No key was deleted.",
                                )
                            }
                            val latestBindings = try {
                                bindingStore.loadBindings()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                return@withContext VaultResult.Failure(
                                    "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                                    "Local binding state cannot be re-verified before key replacement. No key was deleted.",
                                )
                            }
                            val latestBanMarker = try {
                                bindingStore.loadGlobalDeviceBanMarker()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                return@withContext VaultResult.Failure(
                                    "GLOBAL_DEVICE_BAN_MARKER_UNAVAILABLE",
                                    "The installation restriction cannot be re-verified before key replacement. No key was deleted.",
                                )
                            }
                            if (latestBindings.isNotEmpty() || latestBanMarker != null) {
                                return@withContext VaultResult.Failure(
                                    "PENDING_ATTESTATION_IDENTITY_MISMATCH",
                                    "A local binding or global-ban marker exists. The original Android Keystore identity remains intact.",
                                )
                            }
                            // The encrypted replacement authorization was committed before
                            // deleting this exact, never-registered source alias.
                            keyManager.deleteDeviceKey(sourceKey.alias)
                            if (keyManager.getExistingDeviceKeyIfPresent() != null) {
                                return@withContext VaultResult.Failure(
                                    "PENDING_ATTESTATION_KEY_REPLACEMENT_FAILED",
                                    "The stale unregistered key alias could not be removed. The replacement challenge remains saved.",
                                )
                            }
                            keyManager.getOrCreateAttestedDeviceKey(replacementChallengeBytes)
                        } else if (existingReplacementKey != null) {
                            // A process may have stopped after creating the new key but
                            // before saving its certificate metadata. Recover only that
                            // newly created alias; never delete an identity that differs
                            // from the recorded source fingerprint.
                            keyManager.getExistingAttestedDeviceKey()
                        } else {
                            if (
                                replacement.publicKeySpkiB64 != null ||
                                replacement.keyFingerprint != null
                            ) {
                                return@withContext VaultResult.Failure(
                                    "PENDING_ATTESTATION_KEY_LOST",
                                    "The replacement key metadata was saved, but its Android Keystore alias is missing. A second key will not be generated.",
                                )
                            }
                            keyManager.getOrCreateAttestedDeviceKey(replacementChallengeBytes)
                        }
                        if (
                            previousFingerprint != null &&
                            attested.deviceKey.fingerprint.equals(previousFingerprint, ignoreCase = true)
                        ) {
                            return@withContext VaultResult.Failure(
                                "PENDING_ATTESTATION_KEY_MISMATCH",
                                "The replacement did not create a new first-activation key. The prior identity remains blocked.",
                            )
                        }
                        if (
                            replacement.publicKeySpkiB64 != null &&
                            replacement.publicKeySpkiB64 != attested.deviceKey.publicKeySpkiB64 ||
                            replacement.keyFingerprint != null &&
                            !replacement.keyFingerprint.equals(attested.deviceKey.fingerprint, ignoreCase = true) ||
                            replacement.keySecurityLevel != null &&
                            replacement.keySecurityLevel != attested.deviceKey.securityLevel.apiValue ||
                            (replacement.certificateChainB64.isNotEmpty() &&
                                replacement.certificateChainB64 != attested.certificateChainB64)
                        ) {
                            return@withContext VaultResult.Failure(
                                "PENDING_ATTESTATION_KEY_MISMATCH",
                                "The recovered replacement key or certificate chain does not match the encrypted recovery state.",
                            )
                        }
                        attested.deviceKey to attested.certificateChainB64
                    }
                } finally {
                    // The one-use server challenge is sensitive transient material, including on early returns.
                    replacementChallengeBytes.fill(0)
                }

                val completedReplacement = completePendingDeviceAttestationReplacement(
                    pending = replacement,
                    publicKeySpkiB64 = completedDeviceKey.publicKeySpkiB64,
                    keyFingerprint = completedDeviceKey.fingerprint,
                    keySecurityLevel = completedDeviceKey.securityLevel.apiValue,
                    certificateChainB64 = completedCertificateChain,
                )
                try {
                    // Persist all new identity and certificate metadata before the
                    // atomic promotion removes the original pending authorization.
                    bindingStore.savePendingDeviceAttestationReplacement(completedReplacement)
                    bindingStore.promotePendingDeviceAttestationReplacement(completedReplacement)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: LocalBindingKeyUnavailableException) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_KEY_UNAVAILABLE",
                        "The completed replacement could not be stored securely. The previous pending record remains available.",
                    )
                } catch (_: LocalBindingDataUnavailableException) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                        "The completed replacement could not be verified in encrypted storage. The previous pending record remains available.",
                    )
                } catch (_: Exception) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                        "The new key and certificate metadata could not be durably promoted. Retry with the same activation code.",
                    )
                }
                savedPending = completedReplacement
                savedReplacement = null
                pendingAttestation = completedReplacement
                recoveredDeviceKey = completedDeviceKey
            }
            if (savedPending != null && recoveredDeviceKey == null) {
                if (savedPending.expiresAtEpochSeconds <= System.currentTimeMillis() / 1000L) {
                    if (!savedPending.requiresCertificateAttestation) {
                        // Proof-only challenges are deliberately short-lived. The server
                        // can issue another one for this same registered key, including
                        // after a committed activation whose response was lost.
                        bindingStore.clearPendingDeviceAttestation()
                        savedPending = null
                    } else {
                        return@withContext VaultResult.Failure(
                            "PENDING_ATTESTATION_EXPIRED",
                            "The original certificate-attestation challenge expired with its activation code. The existing signing key is preserved; request a new Owner-issued activation.",
                        )
                    }
                }
                if (savedPending != null) {
                val challengeBytes = try {
                    android.util.Base64.decode(savedPending.challengeB64, android.util.Base64.DEFAULT)
                } catch (_: IllegalArgumentException) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_INVALID",
                        "The saved activation challenge is malformed.",
                    )
                }
                if (challengeBytes.size != 32) {
                    return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_INVALID",
                        "The saved activation challenge must contain exactly 32 bytes.",
                    )
                }

                val existingKey = keyManager.getExistingDeviceKeyIfPresent()
                recoveredDeviceKey = if (savedPending.requiresCertificateAttestation) {
                    if (existingKey == null && (savedPending.publicKeySpkiB64 != null || hasExistingServerIdentity)) {
                        return@withContext VaultResult.Failure(
                            "PENDING_ATTESTATION_KEY_LOST",
                            "The original signing key for this attestation challenge is unavailable. A replacement key will not be generated.",
                        )
                    }
                    val attested = if (existingKey == null) {
                        // Crash occurred after the server challenge was encrypted locally,
                        // but before the corresponding Android Keystore key was created.
                        keyManager.getOrCreateAttestedDeviceKey(challengeBytes)
                    } else {
                        // Re-read the certificate chain from the exact original alias.
                        keyManager.getExistingAttestedDeviceKey()
                    }
                    if (
                        savedPending.publicKeySpkiB64 != null &&
                        savedPending.publicKeySpkiB64 != attested.deviceKey.publicKeySpkiB64 ||
                        savedPending.keyFingerprint != null &&
                        !savedPending.keyFingerprint.equals(attested.deviceKey.fingerprint, ignoreCase = true) ||
                        savedPending.keySecurityLevel != null &&
                        savedPending.keySecurityLevel != attested.deviceKey.securityLevel.apiValue ||
                        savedPending.certificateChainB64.isNotEmpty() &&
                        savedPending.certificateChainB64 != attested.certificateChainB64
                    ) {
                        return@withContext VaultResult.Failure(
                            "PENDING_ATTESTATION_KEY_MISMATCH",
                            "The recovered Android Keystore key or certificate chain does not match the saved attestation proof.",
                        )
                    }
                    pendingAttestation = savedPending.copy(
                        publicKeySpkiB64 = attested.deviceKey.publicKeySpkiB64,
                        keyFingerprint = attested.deviceKey.fingerprint,
                        keySecurityLevel = attested.deviceKey.securityLevel.apiValue,
                        certificateChainB64 = attested.certificateChainB64,
                    )
                    bindingStore.savePendingDeviceAttestation(pendingAttestation!!)
                    attested.deviceKey
                } else {
                    val existing = existingKey ?: return@withContext VaultResult.Failure(
                        "PENDING_ATTESTATION_KEY_LOST",
                        "The original registered device key for this activation proof is unavailable. A replacement key will not be generated.",
                    )
                    if (
                        savedPending.publicKeySpkiB64 != existing.publicKeySpkiB64 ||
                        savedPending.keyFingerprint.isNullOrBlank() ||
                        !savedPending.keyFingerprint.equals(existing.fingerprint, ignoreCase = true) ||
                        (savedPending.keySecurityLevel != null && savedPending.keySecurityLevel != existing.securityLevel.apiValue) ||
                        savedPending.certificateChainB64.isNotEmpty()
                    ) {
                        return@withContext VaultResult.Failure(
                            "PENDING_DEVICE_PROOF_IDENTITY_MISMATCH",
                            "The currently available Android Keystore identity does not match the encrypted pending proof.",
                        )
                    }
                    pendingAttestation = savedPending
                    existing
                }
                }
            }
            if (savedPending == null) {
                val existing = keyManager.getExistingDeviceKeyIfPresent()
                if (hasExistingServerIdentity && existing == null) {
                    return@withContext VaultResult.Failure(
                        "LOCAL_DEVICE_KEY_UNAVAILABLE",
                        "A previously registered or restricted device identity has no available Android Keystore key. A replacement will not be created.",
                    )
                }
                val challengeResult = safeApiCall {
                    api.createActivationAttestationChallenge(
                        ActivationAttestationChallengeRequestDto(
                            activationCode = activationCode.trim(),
                            publicKeySpkiB64 = existing?.publicKeySpkiB64,
                        ),
                    )
                }
                val challenge = when (challengeResult) {
                    is VaultResult.Success -> challengeResult.data
                    is VaultResult.Failure -> return@withContext VaultResult.Failure(
                        challengeResult.code,
                        challengeResult.message,
                        challengeResult.httpStatus,
                    )
                }
                if (challenge.required) {
                    val challengeId = challenge.challengeId
                        ?: return@withContext VaultResult.Failure(
                            "ATTESTATION_CHALLENGE_INVALID",
                            "The server omitted the activation challenge ID.",
                        )
                    val challengeB64 = challenge.challengeB64
                        ?: return@withContext VaultResult.Failure(
                            "ATTESTATION_CHALLENGE_INVALID",
                            "The server omitted the activation challenge bytes.",
                        )
                    val challengeBytes = try {
                        android.util.Base64.decode(challengeB64, android.util.Base64.DEFAULT)
                    } catch (_: IllegalArgumentException) {
                        return@withContext VaultResult.Failure(
                            "ATTESTATION_CHALLENGE_INVALID",
                            "The server returned malformed activation challenge bytes.",
                        )
                    }
                    if (challengeBytes.size != 32) {
                        return@withContext VaultResult.Failure(
                            "ATTESTATION_CHALLENGE_INVALID",
                            "The server challenge must contain exactly 32 bytes.",
                        )
                    }
                    val expiresAt = challenge.expiresAt?.let { parseIsoEpochSeconds(it) }
                        ?: return@withContext VaultResult.Failure(
                            "ATTESTATION_CHALLENGE_INVALID",
                            "The server omitted the challenge expiry.",
                        )

                    if (existing != null) {
                        if (!challenge.proofOnly) {
                            return@withContext VaultResult.Failure(
                                "LOCAL_DEVICE_KEY_ATTESTATION_STATE_LOST",
                                "An existing Android Keystore key has no matching server-side registration. It will not be re-attested or silently replaced.",
                            )
                        }
                        // Existing identities are not re-keyed. Save a proof-only
                        // challenge so process death can retry with the exact same key.
                        pendingAttestation = PersistedPendingDeviceAttestation(
                            serverUrl = normalizedUrl,
                            activationCodeSha256 = activationDigest,
                            challengeId = challengeId,
                            challengeB64 = challengeB64,
                            expiresAtEpochSeconds = expiresAt,
                            publicKeySpkiB64 = existing.publicKeySpkiB64,
                            keyFingerprint = existing.fingerprint,
                            keySecurityLevel = existing.securityLevel.apiValue,
                            certificateChainB64 = emptyList(),
                            requiresCertificateAttestation = false,
                        )
                        bindingStore.savePendingDeviceAttestation(pendingAttestation!!)
                        existing
                    } else {
                        if (challenge.proofOnly) {
                            return@withContext VaultResult.Failure(
                                "ACTIVATION_CHALLENGE_IDENTITY_MISMATCH",
                                "The server marked a new device key as proof-only, but no original Android Keystore identity is available.",
                            )
                        }
                        val initialPending = PersistedPendingDeviceAttestation(
                            serverUrl = normalizedUrl,
                            activationCodeSha256 = activationDigest,
                            challengeId = challengeId,
                            challengeB64 = challengeB64,
                            expiresAtEpochSeconds = expiresAt,
                            requiresCertificateAttestation = true,
                        )
                        // The encrypted write must complete before creating a key whose
                        // certificate extension permanently embeds this challenge.
                        bindingStore.savePendingDeviceAttestation(initialPending)
                        val attested = keyManager.getOrCreateAttestedDeviceKey(challengeBytes)
                        pendingAttestation = initialPending.copy(
                            publicKeySpkiB64 = attested.deviceKey.publicKeySpkiB64,
                            keyFingerprint = attested.deviceKey.fingerprint,
                            keySecurityLevel = attested.deviceKey.securityLevel.apiValue,
                            certificateChainB64 = attested.certificateChainB64,
                        )
                        bindingStore.savePendingDeviceAttestation(pendingAttestation!!)
                        attested.deviceKey
                    }
                } else {
                    existing ?: keyManager.getOrCreateDeviceKey()
                }
            } else {
                recoveredDeviceKey ?: return@withContext VaultResult.Failure(
                    "PENDING_ATTESTATION_RECOVERY_INCOMPLETE",
                    "The encrypted pending attestation proof could not be recovered for the original Android Keystore key. No replacement key was created.",
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: DeviceKeyUnavailableException) {
            return@withContext VaultResult.Failure(
                "LOCAL_DEVICE_KEY_UNAVAILABLE",
                "The original Android Keystore key is unavailable or this device cannot provide the required attestation chain.",
            )
        } catch (_: LocalBindingKeyUnavailableException) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_KEY_UNAVAILABLE",
                "The pending activation proof cannot be saved or recovered. The original device identity is preserved.",
            )
        } catch (_: LocalBindingDataUnavailableException) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                "The pending activation proof cannot be verified. The original device identity is preserved.",
            )
        } catch (_: Exception) {
            return@withContext VaultResult.Failure(
                "PENDING_ATTESTATION_DATA_UNAVAILABLE",
                "The Android Keystore operation or encrypted attestation recovery could not be completed. The saved pending state is preserved for retry.",
            )
        }

        if (banMarker != null && !keyMeta.fingerprint.equals(banMarker.keyFingerprint, ignoreCase = true)) {
            return@withContext VaultResult.Failure(
                "LOCAL_DEVICE_IDENTITY_MISMATCH",
                "The available Android Keystore key does not match this installation's saved global-ban identity. No activation request was sent.",
            )
        }

        val attestationProofSignatureB64 = try {
            pendingAttestation?.let { pending ->
                val challengeBytes = android.util.Base64.decode(pending.challengeB64, android.util.Base64.DEFAULT)
                keyManager.signPayload(challengeBytes, keyMeta.alias)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return@withContext VaultResult.Failure(
                "DEVICE_ATTESTATION_PROOF_UNAVAILABLE",
                "The original Android Keystore identity could not sign its saved attestation challenge. No replacement key was created.",
            )
        }
        var response = safeApiCall {
            api.activate(ActivateRequestDto(
                activationCode = activationCode.trim(),
                publicKeySpkiB64 = keyMeta.publicKeySpkiB64,
                        installationIdentityHash = installationIdentityHash,
                keyAlgorithm = keyMeta.algorithm,
                keySecurityLevel = keyMeta.securityLevel.apiValue,
                deviceLabel = deviceLabel,
                attestationChallengeId = pendingAttestation?.challengeId,
                attestationChallengeB64 = pendingAttestation?.challengeB64,
                attestationCertificateChainB64 = pendingAttestation?.certificateChainB64 ?: emptyList(),
                attestationProofSignatureB64 = attestationProofSignatureB64,
            ))
        }
        if (response is VaultResult.Failure && response.code == "ACTIVATION_RECOVERY_CHALLENGE_REQUIRED") {
            // The server committed the first activation but the HTTP response was
            // lost (or a prior recovery proof was already consumed). Never replay that
            // signature: request a fresh one-time challenge for the same saved key.
            val freshChallengeResult = safeApiCall {
                api.createActivationAttestationChallenge(
                    ActivationAttestationChallengeRequestDto(
                        activationCode = activationCode.trim(),
                        publicKeySpkiB64 = keyMeta.publicKeySpkiB64,
                        installationIdentityHash = installationIdentityHash,
                    ),
                )
            }
            val freshChallenge = when (freshChallengeResult) {
                is VaultResult.Success -> freshChallengeResult.data
                is VaultResult.Failure -> return@withContext freshChallengeResult
            }
            if (!freshChallenge.required || !freshChallenge.proofOnly) {
                return@withContext VaultResult.Failure(
                    "ACTIVATION_RECOVERY_CHALLENGE_INVALID",
                    "The server did not issue a proof-only recovery challenge for the already registered device identity.",
                )
            }
            val freshChallengeId = freshChallenge.challengeId
                ?: return@withContext VaultResult.Failure("ACTIVATION_RECOVERY_CHALLENGE_INVALID", "The server omitted the one-time recovery challenge ID.")
            val freshChallengeB64 = freshChallenge.challengeB64
                ?: return@withContext VaultResult.Failure("ACTIVATION_RECOVERY_CHALLENGE_INVALID", "The server omitted the one-time recovery challenge bytes.")
            val freshExpiry = freshChallenge.expiresAt?.let { parseIsoEpochSeconds(it) }
                ?: return@withContext VaultResult.Failure("ACTIVATION_RECOVERY_CHALLENGE_INVALID", "The server omitted the recovery challenge expiry.")
            val freshChallengeBytes = try {
                android.util.Base64.decode(freshChallengeB64, android.util.Base64.DEFAULT)
            } catch (_: IllegalArgumentException) {
                return@withContext VaultResult.Failure("ACTIVATION_RECOVERY_CHALLENGE_INVALID", "The server returned malformed recovery challenge bytes.")
            }
            if (freshChallengeBytes.size != 32) {
                return@withContext VaultResult.Failure("ACTIVATION_RECOVERY_CHALLENGE_INVALID", "The recovery challenge must contain exactly 32 bytes.")
            }
            val previousPending = pendingAttestation
                ?: return@withContext VaultResult.Failure("ACTIVATION_RECOVERY_STATE_MISSING", "The encrypted pending device identity is unavailable.")
            val proofOnlyPending = previousPending.copy(
                challengeId = freshChallengeId,
                challengeB64 = freshChallengeB64,
                expiresAtEpochSeconds = freshExpiry,
                certificateChainB64 = emptyList(),
                requiresCertificateAttestation = false,
            )
            try {
                bindingStore.savePendingDeviceAttestation(proofOnlyPending)
            } catch (_: LocalBindingKeyUnavailableException) {
                return@withContext VaultResult.Failure("PENDING_ATTESTATION_KEY_UNAVAILABLE", "The fresh recovery proof could not be saved securely. The original device key is preserved.")
            } catch (_: LocalBindingDataUnavailableException) {
                return@withContext VaultResult.Failure("PENDING_ATTESTATION_DATA_UNAVAILABLE", "The fresh recovery proof could not be verified in encrypted local storage.")
            }
            pendingAttestation = proofOnlyPending
            val freshSignature = try {
                keyManager.signPayload(freshChallengeBytes, keyMeta.alias)
            } catch (_: Exception) {
                return@withContext VaultResult.Failure(
                    "DEVICE_ATTESTATION_PROOF_UNAVAILABLE",
                    "The original Android Keystore key could not sign the one-time recovery challenge.",
                )
            }
            response = safeApiCall {
                api.activate(ActivateRequestDto(
                    activationCode = activationCode.trim(),
                    publicKeySpkiB64 = keyMeta.publicKeySpkiB64,
                        installationIdentityHash = installationIdentityHash,
                    keyAlgorithm = keyMeta.algorithm,
                    keySecurityLevel = keyMeta.securityLevel.apiValue,
                    deviceLabel = deviceLabel,
                    attestationChallengeId = freshChallengeId,
                    attestationChallengeB64 = freshChallengeB64,
                    attestationCertificateChainB64 = emptyList(),
                    attestationProofSignatureB64 = freshSignature,
                ))
            }
        }
        when (response) {
            is VaultResult.Failure -> {
                if (response.code == "DEVICE_POLICY_BANNED") {
                    val markerResult = persistGlobalDeviceBan(normalizedUrl, keyMeta.fingerprint)
                    if (markerResult is VaultResult.Failure) return@withContext markerResult
                }
                response
            }
            is VaultResult.Success -> {
                val body = response.data
                if (!body.keyFingerprint.equals(keyMeta.fingerprint, ignoreCase = true)) {
                    tokenVault.clearRecipientTokens()
                    return@withContext VaultResult.Failure(
                        "ACTIVATION_KEY_IDENTITY_MISMATCH",
                        "The server activation identity does not match this installation's Android Keystore key. No local grant was saved.",
                    )
                }
                try {
                    body.document.serverEpochSeconds?.let { syncClockOffset(it) }
                    existingBindings
                        .filter { it.serverUrl == normalizedUrl && it.documentId == body.document.documentId }
                        .forEach { tokenVault.clearRecipientToken(it.deviceId) }

                    val binding = PersistedDeviceBinding(
                        serverUrl = normalizedUrl,
                        deviceId = body.deviceId,
                        documentId = body.document.documentId,
                        activationRef = body.activationRef,
                        recipientLabel = body.document.recipientLabel,
                        documentTitle = body.document.title,
                        ownerNote = body.document.ownerNote,
                        pageCount = body.document.pageCount,
                        folderId = body.document.folderId,
                        folderName = body.document.folderName,
                        keyFingerprint = body.keyFingerprint,
                        keySecurityLevel = body.keySecurityLevel,
                        keyAlias = keyMeta.alias,
                        isGlobalBanRecoveryPending = body.globalBanRecoveryPending,
                    )

                    if (body.globalBanRecoveryPending) {
                        // Make the restriction durable before saving the pending
                        // grant. No token from the activation response is retained.
                        val markerResult = persistGlobalDeviceBan(normalizedUrl, body.keyFingerprint)
                        if (markerResult is VaultResult.Failure) return@withContext markerResult
                        bindingStore.saveBinding(binding)
                        if (pendingAttestation != null) bindingStore.clearPendingDeviceAttestation()
                        return@withContext completeGlobalBanRecovery(binding)
                    }

                    val expEpoch = parseIsoEpochSeconds(body.tokenExpiresAt)
                    if (banMarker != null) {
                        // The Owner may have unbanned this key after every old recovery-
                        // locked document was removed or reassigned. A successful ordinary
                        // activation is a fresh server policy check; atomically save that
                        // new grant and clear the stale installation marker only afterwards.
                        bindingStore.saveBindingAfterGlobalBanRecovery(binding, banMarker)
                    } else {
                        bindingStore.saveBinding(binding)
                    }
                    if (pendingAttestation != null) bindingStore.clearPendingDeviceAttestation()
                    val tokenPublication = publishRecipientTokenIfAllowed(
                        binding,
                        body.accessToken,
                        expEpoch,
                    )
                    if (tokenPublication is VaultResult.Failure) return@withContext tokenPublication
                    VaultResult.Success(binding)
                } catch (cancelled: CancellationException) {
                    tokenVault.clearRecipientToken(body.deviceId)
                    throw cancelled
                } catch (_: LocalBindingKeyUnavailableException) {
                    tokenVault.clearRecipientToken(body.deviceId)
                    VaultResult.Failure(
                        "LOCAL_BINDING_KEY_UNAVAILABLE",
                        "The local encryption key is unavailable. Do not reuse this one-time code; recover the local vault first.",
                    )
                } catch (_: LocalBindingDataUnavailableException) {
                    tokenVault.clearRecipientToken(body.deviceId)
                    VaultResult.Failure(
                        "LOCAL_BINDING_DATA_UNAVAILABLE",
                        "The server accepted activation, but existing encrypted local grants could not be verified. Do not reuse this one-time code; recover the local grant data first.",
                    )
                } catch (_: Exception) {
                    tokenVault.clearRecipientToken(body.deviceId)
                    VaultResult.Failure(
                        "LOCAL_BINDING_SAVE_FAILED",
                        "The server accepted activation, but this device could not save the encrypted grant. Ask the Owner to issue a new one-time code after local storage is available.",
                    )
                }
            }
        }
    }

    suspend fun completeGlobalBanRecovery(
        binding: PersistedDeviceBinding,
    ): VaultResult<PersistedDeviceBinding> =
        renewAccessToken(binding, completeGlobalBanRecovery = true)

    suspend fun renewAccessToken(
        binding: PersistedDeviceBinding,
        completeGlobalBanRecovery: Boolean = false,
    ): VaultResult<PersistedDeviceBinding> = withContext(Dispatchers.IO) {
        if (!completeGlobalBanRecovery) {
            val preflight = withRecipientAccessGate(binding) {
                VaultResult.Success(Unit)
            }
            if (preflight is VaultResult.Failure) return@withContext preflight
        }
        val api = buildApi(binding.serverUrl)
        val challengeResult = safeApiCall {
            api.createChallenge(
                ChallengeRequestDto(
                    deviceId = binding.deviceId,
                    documentId = binding.documentId,
                ),
            )
        }
        val challenge = when (challengeResult) {
            is VaultResult.Failure -> {
                if (challengeResult.code == "DEVICE_POLICY_BANNED") {
                    val markerResult = persistGlobalDeviceBan(binding)
                    if (markerResult is VaultResult.Failure) return@withContext markerResult
                }
                return@withContext challengeResult
            }
            is VaultResult.Success -> challengeResult.data
        }

        val timestampIso = Instant.ofEpochSecond(adjustedEpochSeconds()).toString()
        val payload = RequestProofSigner.buildChallengePayload(
            nonceB64 = challenge.nonceB64,
            deviceId = binding.deviceId,
            documentId = binding.documentId,
            timestampIso = timestampIso,
        )
        val signatureB64 = try {
            keyManager.signPayload(payload, binding.keyAlias)
        } catch (_: DeviceKeyUnavailableException) {
            return@withContext VaultResult.Failure(
                "LOCAL_DEVICE_KEY_UNAVAILABLE",
                "The saved device signing key is missing or permanently unavailable. A replacement key cannot complete global-ban recovery.",
            )
        } catch (_: Exception) {
            return@withContext VaultResult.Failure(
                "KEYSTORE_SIGN_ERROR",
                "Failed to sign challenge with the saved Android Keystore key.",
            )
        }

        val exchangeResult = safeApiCall {
            api.exchangeToken(
                TokenExchangeRequestDto(
                    deviceId = binding.deviceId,
                    documentId = binding.documentId,
                    nonceId = challenge.nonceId,
                    timestampIso = timestampIso,
                    signatureB64 = signatureB64,
                ),
            )
        }

        when (exchangeResult) {
            is VaultResult.Failure -> {
                if (exchangeResult.code == "DEVICE_POLICY_BANNED") {
                    val markerResult = persistGlobalDeviceBan(binding)
                    if (markerResult is VaultResult.Failure) return@withContext markerResult
                }
                exchangeResult
            }
            is VaultResult.Success -> {
                val data = exchangeResult.data
                if (completeGlobalBanRecovery && !data.globalBanRecoveryConfirmed) {
                    tokenVault.clearRecipientToken(binding.deviceId)
                    return@withContext VaultResult.Failure(
                        "GLOBAL_BAN_RECOVERY_NOT_CONFIRMED",
                        "The server did not confirm recovery for this signing key. The local installation restriction remains in place.",
                    )
                }
                try {
                    data.document.serverEpochSeconds?.let { syncClockOffset(it) }
                    val updated = binding.copy(
                        documentTitle = data.document.title,
                        recipientLabel = data.document.recipientLabel,
                        ownerNote = data.document.ownerNote,
                        pageCount = data.document.pageCount,
                        folderId = data.document.folderId,
                        folderName = data.document.folderName,
                        isGlobalBanRecoveryPending = if (completeGlobalBanRecovery) false else binding.isGlobalBanRecoveryPending,
                    )

                    if (completeGlobalBanRecovery) {
                        val marker = bindingStore.loadGlobalDeviceBanMarker()
                            ?: throw GlobalDeviceBanMarkerUnavailableException(
                                "The installation restriction marker is missing; recovery cannot be finalized locally.",
                            )
                        if (
                            marker.serverUrl != binding.serverUrl ||
                            !marker.keyFingerprint.equals(binding.keyFingerprint, ignoreCase = true)
                        ) {
                            throw GlobalDeviceBanMarkerMismatchException()
                        }
                        // This single DataStore edit persists the encrypted,
                        // server-confirmed binding and only then removes the marker.
                        bindingStore.saveBindingAfterGlobalBanRecovery(updated, marker)
                    } else {
                        bindingStore.updateExistingBinding(updated)
                    }

                    // Never publish the returned token to RAM before the encrypted
                    // binding is safely saved (and, during recovery, the marker cleared).
                    val tokenPublication = publishRecipientTokenIfAllowed(
                        binding,
                        data.accessToken,
                        parseIsoEpochSeconds(data.tokenExpiresAt),
                    )
                    if (tokenPublication is VaultResult.Failure) return@withContext tokenPublication
                    VaultResult.Success(updated)
                } catch (cancelled: CancellationException) {
                    tokenVault.clearRecipientToken(binding.deviceId)
                    throw cancelled
                } catch (_: LocalBindingRecordNoLongerExistsException) {
                    tokenVault.clearRecipientToken(binding.deviceId)
                    VaultResult.Failure(
                        "LOCAL_BINDING_RECORD_REMOVED",
                        "This document binding was removed while renewal was in progress. Refresh the local vault before continuing.",
                    )
                } catch (_: LocalBindingKeyUnavailableException) {
                    tokenVault.clearRecipientToken(binding.deviceId)
                    VaultResult.Failure(
                        "LOCAL_BINDING_KEY_UNAVAILABLE",
                        "The local encryption key is unavailable. Recover the local vault before renewing access.",
                    )
                } catch (_: LocalBindingDataUnavailableException) {
                    tokenVault.clearRecipientToken(binding.deviceId)
                    VaultResult.Failure(
                        "LOCAL_BINDING_DATA_UNAVAILABLE",
                        "The encrypted local grant list could not be verified after renewal. Recover the local grant data before continuing.",
                    )
                } catch (error: GlobalDeviceBanMarkerUnavailableException) {
                    tokenVault.clearRecipientToken(binding.deviceId)
                    VaultResult.Failure(
                        "GLOBAL_DEVICE_BAN_MARKER_UNAVAILABLE",
                        error.message ?: "The global device restriction marker cannot be verified. Access remains blocked.",
                    )
                } catch (error: GlobalDeviceBanMarkerMismatchException) {
                    tokenVault.clearRecipientToken(binding.deviceId)
                    VaultResult.Failure(
                        "GLOBAL_DEVICE_BAN_IDENTITY_MISMATCH",
                        error.message ?: "The recovery identity does not match this installation.",
                    )
                } catch (_: Exception) {
                    tokenVault.clearRecipientToken(binding.deviceId)
                    VaultResult.Failure(
                        if (completeGlobalBanRecovery) "GLOBAL_BAN_RECOVERY_LOCAL_FINALIZE_FAILED" else "LOCAL_BINDING_SAVE_FAILED",
                        if (completeGlobalBanRecovery) {
                            "The server confirmed the original signing key, but local encrypted recovery could not be finalized. The restriction marker remains for retry."
                        } else {
                            "The server renewed access, but this device could not update the encrypted grant. Check local storage and retry renewal."
                        },
                    )
                }
            }
        }
    }

    suspend fun refreshDocumentMeta(binding: PersistedDeviceBinding): VaultResult<PersistedDeviceBinding> =
        withContext(Dispatchers.IO) {
            val tokenRes = ensureValidRecipientToken(binding)
            if (tokenRes is VaultResult.Failure) return@withContext tokenRes

            val token = tokenVault.recipientToken(binding.deviceId)
                ?: return@withContext VaultResult.Failure("TOKEN_MISSING", "Access token unavailable.")

            val path = "/api/v1/documents/${binding.documentId}"
            val ts = adjustedEpochSeconds()
            val nonce = RequestProofSigner.generateNonceHex()
            val payload = RequestProofSigner.buildCanonicalRequestPayload(
                method = "GET",
                path = path,
                queryItems = emptyList(),
                deviceId = binding.deviceId,
                rawToken = token,
                timestampSeconds = ts,
                nonce = nonce,
            )
            val signature = try {
                keyManager.signPayload(payload, binding.keyAlias)
            } catch (_: DeviceKeyUnavailableException) {
                return@withContext VaultResult.Failure(
                    "LOCAL_DEVICE_KEY_UNAVAILABLE",
                    "The saved device signing key is missing or permanently unavailable. Ask the Owner to revoke the old device grants before reactivation.",
                )
            } catch (_: Exception) {
                return@withContext VaultResult.Failure("KEYSTORE_SIGN_ERROR", "Device signing failed.")
            }

            val api = buildApi(binding.serverUrl)
            val metaRes = safeRecipientApiCall(binding) {
                api.getDocumentMeta(
                    documentId = binding.documentId,
                    authorization = "Bearer $token",
                    deviceId = binding.deviceId,
                    timestamp = ts.toString(),
                    nonce = nonce,
                    signature = signature,
                )
            }

            when (metaRes) {
                is VaultResult.Failure -> {
                    if (metaRes.code == "TOKEN_EXPIRED" || metaRes.code == "REQUEST_TIMESTAMP_EXPIRED") {
                        syncServerTime(api)
                        // Preserve the renewal failure itself. A local encrypted
                        // binding write failure or server revocation is more actionable
                        // than returning the original expired-token response.
                        return@withContext renewAccessToken(binding)
                    }
                    metaRes
                }
                is VaultResult.Success -> {
                    val doc = metaRes.data
                    doc.serverEpochSeconds?.let { syncClockOffset(it) }
                    val updated = binding.copy(
                        documentTitle = doc.title,
                        recipientLabel = doc.recipientLabel,
                        ownerNote = doc.ownerNote,
                        pageCount = doc.pageCount,
                        folderId = doc.folderId,
                        folderName = doc.folderName,
                    )
                    try {
                        bindingStore.updateExistingBinding(updated)
                        VaultResult.Success(updated)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: LocalBindingRecordNoLongerExistsException) {
                        tokenVault.clearRecipientToken(binding.deviceId)
                        VaultResult.Failure(
                            "LOCAL_BINDING_RECORD_REMOVED",
                            "This document binding was removed while its details were refreshing. Refresh the local vault before continuing.",
                        )
                    } catch (_: LocalBindingKeyUnavailableException) {
                        VaultResult.Failure(
                            "LOCAL_BINDING_KEY_UNAVAILABLE",
                            "The local encryption key is unavailable. Recover the local vault before opening this document.",
                        )
                    } catch (_: LocalBindingDataUnavailableException) {
                        VaultResult.Failure(
                            "LOCAL_BINDING_DATA_UNAVAILABLE",
                            "The encrypted local grant list could not be verified while refreshing this document. Recover the local grant data before continuing.",
                        )
                    } catch (_: Exception) {
                        VaultResult.Failure(
                            "LOCAL_METADATA_SAVE_FAILED",
                            "Server access was confirmed, but the refreshed document details could not be saved locally. Check storage and retry.",
                        )
                    }
                }
            }
        }

    suspend fun fetchProtectedPageBitmap(
        binding: PersistedDeviceBinding,
        pageNumber: Int,
        retriedAfterRefresh: Boolean = false,
    ): VaultResult<Bitmap> = withContext(Dispatchers.IO) {
        val preflight = withRecipientAccessGate(binding) {
            VaultResult.Success(Unit)
        }
        if (preflight is VaultResult.Failure) return@withContext preflight
        val tokenRes = ensureValidRecipientToken(binding)
        if (tokenRes is VaultResult.Failure) return@withContext tokenRes

        val token = tokenVault.recipientToken(binding.deviceId)
            ?: return@withContext VaultResult.Failure("TOKEN_MISSING", "Access token unavailable.")

        val path = "/api/v1/documents/${binding.documentId}/pages/$pageNumber"
        val ts = adjustedEpochSeconds()
        val nonce = RequestProofSigner.generateNonceHex()
        val payload = RequestProofSigner.buildCanonicalRequestPayload(
            method = "GET",
            path = path,
            queryItems = emptyList(),
            deviceId = binding.deviceId,
            rawToken = token,
            timestampSeconds = ts,
            nonce = nonce,
        )
        val signature = try {
            keyManager.signPayload(payload, binding.keyAlias)
        } catch (_: DeviceKeyUnavailableException) {
            return@withContext VaultResult.Failure(
                "LOCAL_DEVICE_KEY_UNAVAILABLE",
                "The saved device signing key is missing or permanently unavailable. Ask the Owner to revoke the old device grants before reactivation.",
            )
        } catch (_: Exception) {
            return@withContext VaultResult.Failure("KEYSTORE_SIGN_ERROR", "Device signing failed.")
        }

        val request = Request.Builder()
            .url("${binding.serverUrl}$path")
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Authorization", "Bearer $token")
            .header("X-Device-Id", binding.deviceId)
            .header("X-Request-Timestamp", ts.toString())
            .header("X-Request-Nonce", nonce)
            .header("X-Request-Signature", signature)
            .build()

        return@withContext try {
            httpClient.newCall(request).awaitResponse().use { resp ->
                if (!resp.isSuccessful) {
                    val err = persistGlobalBanOnRecipientFailure(
                        binding,
                        parseErrorBody(resp.body?.string(), resp.code),
                    )
                    if (!retriedAfterRefresh &&
                        (err.code == "TOKEN_EXPIRED" || err.code == "REQUEST_TIMESTAMP_EXPIRED")
                    ) {
                        syncServerTime(buildApi(binding.serverUrl))
                        when (val renew = renewAccessToken(binding)) {
                            is VaultResult.Success -> {
                                return@use fetchProtectedPageBitmap(
                                    binding = renew.data,
                                    pageNumber = pageNumber,
                                    retriedAfterRefresh = true,
                                )
                            }
                            is VaultResult.Failure -> return@use renew
                        }
                    }
                    err
                } else {
                    withRecipientAccessGate(binding) {
                        val rawBytes = resp.body?.bytes()
                            ?: return@withRecipientAccessGate VaultResult.Failure("EMPTY_IMAGE", "Page image response was empty.")
                        try {
                            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                                ?: return@withRecipientAccessGate VaultResult.Failure("DECODE_ERROR", "Unable to render protected page image.")
                            VaultResult.Success(bitmap)
                        } finally {
                            rawBytes.fill(0)
                        }
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            VaultResult.Failure(
                "NETWORK_ERROR",
                "Could not reach server. If using a free-tier host, it may be waking up from sleep.",
            )
        } catch (_: Exception) {
            VaultResult.Failure("UNEXPECTED_ERROR", "Failed to load protected page.")
        }
    }

    suspend fun unlinkBinding(binding: PersistedDeviceBinding) {
        tokenVault.clearRecipientToken(binding.deviceId)
        bindingStore.removeBinding(binding.deviceId)
        // All document grants on this install share one hardware-backed signing key.
        // Keep it until the last local grant is removed. If the post-removal read fails,
        // retain the key: preserving a possibly still-needed shared identity is safer
        // than deleting it based on an unreadable/unknown grant count.
        val remainingBindings = try {
            bindingStore.loadBindings()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return
        }
        if (remainingBindings.isEmpty()) {
            // Local unlink must never delete the only signing identity needed to
            // complete a pending installation-wide ban recovery.
            val globalBanMarkerPresent = try {
                bindingStore.loadGlobalDeviceBanMarker() != null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                true
            }
            if (!globalBanMarkerPresent) {
                try {
                    keyManager.deleteDeviceKey(binding.keyAlias)
                } catch (_: Exception) {
                    // A retained unused alias is non-authorizing; never undo local unlink.
                }
            }
        }
    }

    // --- Owner Console Operations ---

    suspend fun ownerLogin(
        serverUrl: String,
        passphrase: String,
        mfaCode: String? = null,
    ): VaultResult<Int> = withContext(Dispatchers.IO) {
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        bindingStore.saveServerUrl(normalizedUrl)
        val api = buildApi(normalizedUrl)
        when (val res = safeApiCall { api.ownerLogin(OwnerLoginRequestDto(passphrase, mfaCode?.takeIf { it.isNotBlank() })) }) {
            is VaultResult.Failure -> res
            is VaultResult.Success -> {
                tokenVault.setOwnerSession(
                    token = res.data.sessionToken,
                    expiresAtEpochSec = parseIsoEpochSeconds(res.data.expiresAt),
                    credentialVersion = res.data.credentialVersion,
                )
                VaultResult.Success(res.data.credentialVersion)
            }
        }
    }

    suspend fun ownerMfaEnroll(
        serverUrl: String,
        passphrase: String,
        bootstrapSecret: String,
    ): VaultResult<OwnerMfaEnrollResponseDto> = withContext(Dispatchers.IO) {
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerMfaEnroll(
                OwnerMfaEnrollRequestDto(passphrase, bootstrapSecret),
            )
        }
    }

    suspend fun ownerMfaConfirm(
        serverUrl: String,
        passphrase: String,
        totpCode: String,
    ): VaultResult<OwnerMfaConfirmResponseDto> = withContext(Dispatchers.IO) {
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerMfaConfirm(
                OwnerMfaConfirmRequestDto(passphrase, totpCode),
            )
        }
    }

    suspend fun ownerLogout(serverUrl: String): VaultResult<Unit> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
        // Local sign-out must not depend on network availability.
        tokenVault.clearOwnerSession()
        if (token == null) return@withContext VaultResult.Success(Unit)
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure(
                "INVALID_URL",
                it.message ?: "The local session was cleared, but remote logout could not be confirmed.",
            )
        }
        when (val result = safeApiCall { buildApi(normalizedUrl).ownerLogout("Bearer $token") }) {
            is VaultResult.Failure -> result
            is VaultResult.Success -> VaultResult.Success(Unit)
        }
    }

    suspend fun ownerRevokeAllSessions(serverUrl: String): VaultResult<Int> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        when (val res = safeApiCall { buildApi(normalizedUrl).ownerRevokeAllSessions("Bearer $token") }) {
            is VaultResult.Failure -> res
            is VaultResult.Success -> {
                tokenVault.clearOwnerSession()
                VaultResult.Success(res.data.revokedSessions)
            }
        }
    }

    suspend fun ownerRotateCredential(
        serverUrl: String,
        currentPassphrase: String,
        newPassphrase: String,
    ): VaultResult<Int> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        val res = safeApiCall {
            buildApi(normalizedUrl).ownerRotateCredential(
                authorization = "Bearer $token",
                body = OwnerRotateRequestDto(currentPassphrase, newPassphrase),
            )
        }
        when (res) {
            is VaultResult.Failure -> res
            is VaultResult.Success -> {
                tokenVault.setOwnerSession(
                    token = res.data.sessionToken,
                    expiresAtEpochSec = parseIsoEpochSeconds(res.data.expiresAt),
                    credentialVersion = res.data.credentialVersion,
                )
                VaultResult.Success(res.data.credentialVersion)
            }
        }
    }

    suspend fun ownerListDocuments(serverUrl: String): VaultResult<List<OwnerDocumentItemDto>> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(normalizedUrl).ownerListDocuments("Bearer $token") }
        }


    suspend fun ownerStorageInventory(serverUrl: String): VaultResult<OwnerStorageInventoryDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerStorageInventory("Bearer $token") }
    }

    suspend fun ownerAuditHistory(
        serverUrl: String,
        limit: Int = 100,
        offset: Int = 0,
    ): VaultResult<List<SecurityAuditEventDto>> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerAuditHistory("Bearer $token", limit, offset) }
    }

    suspend fun ownerClearAuditHistory(serverUrl: String): VaultResult<OwnerActionResponseDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(normalizedUrl).ownerClearAuditHistory("Bearer $token") }
        }

    suspend fun ownerAccessHistory(
        serverUrl: String,
        limit: Int = 50,
        offset: Int = 0,
    ): VaultResult<OwnerAccessHistoryDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerAccessHistory("Bearer $token", limit, offset) }
    }

    suspend fun ownerClearAccessHistory(serverUrl: String): VaultResult<OwnerAccessHistoryClearDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(normalizedUrl).ownerClearAccessHistory("Bearer $token") }
        }

    suspend fun ownerStorageCleanup(serverUrl: String): VaultResult<OwnerStorageCleanupDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerStorageCleanup("Bearer $token") }
    }

    suspend fun ownerListFolders(serverUrl: String): VaultResult<List<OwnerFolderDto>> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerListFolders("Bearer $token") }
    }

    suspend fun ownerCreateFolder(serverUrl: String, name: String): VaultResult<OwnerFolderDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerCreateFolder("Bearer $token", FolderNameRequestDto(name.trim())) }
    }

    suspend fun ownerRenameFolder(serverUrl: String, folderId: String, name: String): VaultResult<OwnerFolderDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerRenameFolder("Bearer $token", folderId, FolderNameRequestDto(name.trim())) }
    }

    suspend fun ownerDeleteFolder(serverUrl: String, folderId: String): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerDeleteFolder("Bearer $token", folderId) }
    }

    suspend fun ownerMoveDocumentToFolder(serverUrl: String, documentId: String, folderId: String?): VaultResult<FolderDocumentDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerMoveDocumentToFolder(
                "Bearer $token",
                documentId,
                MoveDocumentFolderRequestDto(folderId),
            )
        }
    }

    suspend fun ownerIssueFolderActivationCodes(serverUrl: String, folderId: String): VaultResult<FolderAssignmentResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerIssueFolderActivationCodes("Bearer $token", folderId) }
    }

    suspend fun ownerDeleteDocument(serverUrl: String, documentId: String): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerDeleteDocument("Bearer $token", documentId) }
    }

    suspend fun ownerUploadPdf(
        serverUrl: String,
        pdfBytes: ByteArray,
        fileName: String,
        title: String,
        recipientLabel: String,
        ownerNote: String,
        folderId: String? = null,
        sourceIdentity: String,
        onUploadProgress: (Long, Long) -> Unit = { _, _ -> },
    ): VaultResult<OwnerDocumentUploadResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        try {
            val operationFingerprint = ownerUploadOperationFingerprint(
                normalizedUrl, sourceIdentity, fileName, title, recipientLabel, ownerNote, folderId, pdfBytes,
            )
            val idempotencyKey = try {
                bindingStore.getOrCreateOwnerUploadRequestId(operationFingerprint)
            } catch (error: Exception) {
                return@withContext VaultResult.Failure(
                    "UPLOAD_RETRY_IDENTITY_UNAVAILABLE",
                    "The app could not securely preserve this upload's retry identity. The PDF was not sent; resolve local vault storage before retrying.",
                )
            }
            val filePart = MultipartBody.Part.createFormData(
                name = "file",
                filename = fileName.ifBlank { "document.pdf" },
                body = ProgressRequestBody(
                    delegate = pdfBytes.toRequestBody("application/pdf".toMediaType()),
                    onProgress = onUploadProgress,
                ),
            )
            val textType = "text/plain".toMediaType()
            val result = safeApiCall {
                buildApi(normalizedUrl).ownerUploadDocument(
                    authorization = "Bearer $token",
                    idempotencyKey = idempotencyKey,
                    file = filePart,
                    title = title.trim().toRequestBody(textType),
                    recipientLabel = recipientLabel.trim().toRequestBody(textType),
                    ownerNote = ownerNote.trim().toRequestBody(textType),
                    folderId = folderId?.takeIf { it.isNotBlank() }?.toRequestBody(textType),
                )
            }
            if (result is VaultResult.Success) {
                try {
                    bindingStore.clearOwnerUploadRequestId(operationFingerprint, idempotencyKey)
                } catch (error: Exception) {
                    return@withContext VaultResult.Failure(
                        "UPLOAD_CONFIRMATION_PENDING",
                        "The server accepted this PDF, but the app could not clear its protected retry record. Re-select the same file to confirm the existing upload; do not start a new copy.",
                        503,
                    )
                }
            }
            result
        } finally {
            pdfBytes.fill(0)
        }
    }

    private class ProgressRequestBody(
        private val delegate: RequestBody,
        private val onProgress: (Long, Long) -> Unit,
    ) : RequestBody() {
        override fun contentType() = delegate.contentType()

        override fun contentLength(): Long = delegate.contentLength()

        override fun writeTo(sink: BufferedSink) {
            val totalBytes = contentLength()
            var writtenBytes = 0L
            val countingSink = object : ForwardingSink(sink) {
                override fun write(source: Buffer, byteCount: Long) {
                    super.write(source, byteCount)
                    writtenBytes += byteCount
                    onProgress(writtenBytes, totalBytes)
                }
            }
            val bufferedSink = countingSink.buffer()
            delegate.writeTo(bufferedSink)
            bufferedSink.flush()
        }
    }

    suspend fun ownerGenerateActivationCode(
        serverUrl: String,
        documentId: String,
    ): VaultResult<GenerateActivationCodeResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerGenerateActivationCode("Bearer $token", documentId) }
    }

    suspend fun ownerToggleDocumentAccess(
        serverUrl: String,
        documentId: String,
        isEnabled: Boolean,
    ): VaultResult<OwnerDocumentUploadResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerUpdateDocumentAccess(
                authorization = "Bearer $token",
                documentId = documentId,
                body = UpdateDocumentAccessRequestDto(isEnabled),
            )
        }
    }

    suspend fun ownerRevokeDevice(
        serverUrl: String,
        deviceId: String,
    ): VaultResult<DeviceSummaryDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerRevokeDevice("Bearer $token", deviceId) }
    }


    suspend fun ownerSetDocumentGrantBan(
        serverUrl: String,
        deviceId: String,
        banned: Boolean,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            val api = buildApi(normalizedUrl)
            if (banned) api.ownerBanDocumentGrant("Bearer $token", deviceId)
            else api.ownerUnbanDocumentGrant("Bearer $token", deviceId)
        }
    }

    suspend fun ownerSetGlobalDeviceBan(
        serverUrl: String,
        deviceId: String,
        keyFingerprint: String,
        banned: Boolean,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            val api = buildApi(normalizedUrl)
            if (banned) {
                val localKey = runCatching { keyManager.getExistingDeviceKeyIfPresent() }.getOrNull()
                val localKeyFingerprints = localKey?.let { metadata ->
                    val fullFingerprint = runCatching {
                        MessageDigest.getInstance("SHA-256")
                            .digest(android.util.Base64.decode(metadata.publicKeySpkiB64, android.util.Base64.DEFAULT))
                            .joinToString("") { byte -> (byte.toInt() and 0xff).toString(16).padStart(2, '0') }
                            .uppercase()
                    }.getOrNull()
                    listOfNotNull(metadata.fingerprint.uppercase(), fullFingerprint)
                }.orEmpty()
                val installationIdentityHash = if (
                    localKeyFingerprints.any { it.equals(keyFingerprint, ignoreCase = true) }
                ) runCatching { installationIdentityHashProvider() }.getOrNull() else null
                api.ownerBanDeviceGlobally(
                    "Bearer $token",
                    deviceId,
                    GlobalDeviceBanRequestDto(
                        keyFingerprint = keyFingerprint,
                        installationIdentityHash = installationIdentityHash,
                    ),
                )
            } else {
                api.ownerUnbanDeviceGlobally("Bearer $token", deviceId)
            }
        }
    }

    suspend fun ownerListGlobalDeviceBans(
        serverUrl: String,
    ): VaultResult<List<GlobalDeviceBanDto>> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerListGlobalDeviceBans("Bearer $token") }
    }

    suspend fun ownerUnbanGlobalDeviceKey(
        serverUrl: String,
        fingerprint: String,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerUnbanGlobalDeviceKey("Bearer $token", fingerprint) }
    }


    suspend fun ownerListRenewalRequests(serverUrl: String): VaultResult<List<RenewalRequestDto>> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid URL.")
            }
            safeApiCall { buildApi(normalized).ownerRenewalRequests("Bearer $token") }
        }

    suspend fun ownerDecideRenewal(
        serverUrl: String,
        requestId: String,
        approve: Boolean,
    ): VaultResult<RenewalRequestDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid URL.")
        }
        safeApiCall {
            val api = buildApi(normalized)
            if (approve) api.ownerApproveRenewal("Bearer $token", requestId)
            else api.ownerDenyRenewal("Bearer $token", requestId)
        }
    }

    suspend fun ownerNotifications(serverUrl: String): VaultResult<List<VaultNotificationDto>> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid URL.")
            }
            when (val result = safeApiCall { buildApi(normalized).ownerNotifications("Bearer $token") }) {
                is VaultResult.Failure -> result
                is VaultResult.Success -> VaultResult.Success(result.data.items)
            }
        }

    suspend fun ownerMarkNotificationRead(
        serverUrl: String,
        notificationId: String,
    ): VaultResult<VaultNotificationDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid URL.")
        }
        safeApiCall { buildApi(normalized).ownerMarkNotificationRead("Bearer $token", notificationId) }
    }

    // --- Owner / Recipient text chat ---
    suspend fun ownerChatInbox(serverUrl: String): VaultResult<ChatInboxResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalized).ownerChatInbox("Bearer $token") }
    }

    suspend fun ownerChatTimeline(serverUrl: String, conversationId: String): VaultResult<ChatTimelineResponseDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(normalized).ownerChatTimeline("Bearer $token", conversationId) }
        }

    suspend fun ownerAcceptChatRequest(serverUrl: String, conversationId: String, requestId: String): VaultResult<ChatRequestItemDto> =
        ownerChatRequestDecision(serverUrl, conversationId, requestId, accept = true)

    suspend fun ownerRejectChatRequest(serverUrl: String, conversationId: String, requestId: String): VaultResult<ChatRequestItemDto> =
        ownerChatRequestDecision(serverUrl, conversationId, requestId, accept = false)

    private suspend fun ownerChatRequestDecision(
        serverUrl: String,
        conversationId: String,
        requestId: String,
        accept: Boolean,
    ): VaultResult<ChatRequestItemDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            if (accept) buildApi(normalized).ownerAcceptChatRequest("Bearer $token", conversationId, requestId)
            else buildApi(normalized).ownerRejectChatRequest("Bearer $token", conversationId, requestId)
        }
    }

    suspend fun ownerSendChatMessage(serverUrl: String, conversationId: String, body: String): VaultResult<ChatMessageItemDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall {
                buildApi(normalized).ownerSendChatMessage("Bearer $token", conversationId, ChatMessageCreateDto(body.trim()))
            }
        }

    suspend fun ownerChatReports(serverUrl: String, status: String = "open"): VaultResult<List<ChatReportDto>> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(normalized).ownerChatReports("Bearer $token", status) }
                .let { result -> when (result) {
                    is VaultResult.Failure -> result
                    is VaultResult.Success -> VaultResult.Success(result.data.reports)
                } }
        }

    suspend fun ownerReviewChatReport(
        serverUrl: String,
        reportId: String,
        decision: String,
        reviewNote: String = "",
    ): VaultResult<ChatReportDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        if (decision !in setOf("dismiss", "hide_message", "block_conversation")) {
            return@withContext VaultResult.Failure("INVALID_CHAT_REVIEW_ACTION", "Unsupported report review action.")
        }
        safeApiCall {
            buildApi(normalized).ownerReviewChatReport(
                "Bearer $token", reportId, ChatReportReviewDto(decision, reviewNote.trim()),
            )
        }
    }

    suspend fun ownerChatLifecycle(
        serverUrl: String,
        conversationId: String,
        action: String,
    ): VaultResult<ChatConversationStateDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        if (action !in setOf("close", "reopen", "block", "unblock")) {
            return@withContext VaultResult.Failure("INVALID_CHAT_ACTION", "Unsupported conversation action.")
        }
        safeApiCall { buildApi(normalized).ownerChatLifecycle("Bearer $token", conversationId, action) }
    }

    suspend fun ownerResetDevicePolicy(serverUrl: String, deviceId: String): VaultResult<OwnerActionResponseDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalized = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(normalized).ownerResetDevicePolicy("Bearer $token", deviceId) }
        }

    suspend fun recipientCreateChatRequest(
        binding: PersistedDeviceBinding,
        initialMessage: String,
    ): VaultResult<ChatRequestItemDto> = withContext(Dispatchers.IO) {
        val proof = recipientChatProof(binding, "POST", "/api/v1/documents/" + binding.documentId + "/chat/requests")
        if (proof is VaultResult.Failure) return@withContext proof
        proof as VaultResult.Success
        safeRecipientApiCall(binding) {
            buildApi(binding.serverUrl).recipientCreateChatRequest(
                binding.documentId, ChatRequestCreateDto(initialMessage.trim()),
                proof.data.authorization, proof.data.deviceId, proof.data.timestamp, proof.data.nonce, proof.data.signature,
            )
        }
    }

    suspend fun recipientChatTimeline(binding: PersistedDeviceBinding): VaultResult<ChatTimelineResponseDto> =
        withContext(Dispatchers.IO) {
            val proof = recipientChatProof(binding, "GET", "/api/v1/documents/" + binding.documentId + "/chat")
            if (proof is VaultResult.Failure) return@withContext proof
            proof as VaultResult.Success
            safeRecipientApiCall(binding) {
                buildApi(binding.serverUrl).recipientChatTimeline(
                    binding.documentId, proof.data.authorization, proof.data.deviceId,
                    proof.data.timestamp, proof.data.nonce, proof.data.signature,
                )
            }
        }

    suspend fun recipientSendChatMessage(
        binding: PersistedDeviceBinding,
        body: String,
    ): VaultResult<ChatMessageItemDto> = withContext(Dispatchers.IO) {
        val path = "/api/v1/documents/" + binding.documentId + "/chat/messages"
        val proof = recipientChatProof(binding, "POST", path)
        if (proof is VaultResult.Failure) return@withContext proof
        proof as VaultResult.Success
        safeRecipientApiCall(binding) {
            buildApi(binding.serverUrl).recipientSendChatMessage(
                binding.documentId, ChatMessageCreateDto(body.trim()),
                proof.data.authorization, proof.data.deviceId, proof.data.timestamp,
                proof.data.nonce, proof.data.signature,
            )
        }
    }

    suspend fun recipientReportChat(
        binding: PersistedDeviceBinding,
        messageId: String?,
        category: String,
        details: String,
    ): VaultResult<ChatReportDto> = withContext(Dispatchers.IO) {
        val path = "/api/v1/documents/${binding.documentId}/chat/reports"
        val proof = recipientChatProof(binding, "POST", path)
        if (proof is VaultResult.Failure) return@withContext proof
        proof as VaultResult.Success
        safeRecipientApiCall(binding) {
            buildApi(binding.serverUrl).recipientReportChat(
                binding.documentId,
                ChatReportCreateDto(messageId, category, details.trim()),
                proof.data.authorization,
                proof.data.deviceId,
                proof.data.timestamp,
                proof.data.nonce,
                proof.data.signature,
            )
        }
    }

    suspend fun recipientChatLifecycle(
        binding: PersistedDeviceBinding,
        action: String,
    ): VaultResult<ChatConversationStateDto> = withContext(Dispatchers.IO) {
        if (action !in setOf("close", "reopen", "block", "unblock")) {
            return@withContext VaultResult.Failure(
                "INVALID_CHAT_ACTION",
                "Unsupported conversation action.",
            )
        }
        val path = "/api/v1/documents/${binding.documentId}/chat/$action"
        val proof = recipientChatProof(binding, "POST", path)
        if (proof is VaultResult.Failure) return@withContext proof
        proof as VaultResult.Success
        safeRecipientApiCall(binding) {
            buildApi(binding.serverUrl).recipientChatLifecycle(
                binding.documentId,
                action,
                proof.data.authorization,
                proof.data.deviceId,
                proof.data.timestamp,
                proof.data.nonce,
                proof.data.signature,
            )
        }
    }

    suspend fun getDocumentPreparationStatus(
        binding: PersistedDeviceBinding,
    ): VaultResult<DocumentPreparationStatusDto> = withContext(Dispatchers.IO) {
        val path = "/api/v1/documents/${binding.documentId}/preparation"
        val proof = recipientChatProof(binding, "GET", path)
        if (proof is VaultResult.Failure) return@withContext proof
        proof as VaultResult.Success
        safeRecipientApiCall(binding) {
            buildApi(binding.serverUrl).getDocumentPreparation(
                binding.documentId,
                proof.data.authorization,
                proof.data.deviceId,
                proof.data.timestamp,
                proof.data.nonce,
                proof.data.signature,
            )
        }
    }

    suspend fun retryDocumentPreparation(
        binding: PersistedDeviceBinding,
    ): VaultResult<DocumentPreparationStatusDto> = withContext(Dispatchers.IO) {
        val path = "/api/v1/documents/${binding.documentId}/preparation/retry"
        val proof = recipientChatProof(binding, "POST", path)
        if (proof is VaultResult.Failure) return@withContext proof
        proof as VaultResult.Success
        safeRecipientApiCall(binding) {
            buildApi(binding.serverUrl).retryDocumentPreparation(
                binding.documentId,
                proof.data.authorization,
                proof.data.deviceId,
                proof.data.timestamp,
                proof.data.nonce,
                proof.data.signature,
            )
        }
    }

    suspend fun recipientNotifications(
        binding: PersistedDeviceBinding,
    ): VaultResult<List<VaultNotificationDto>> = withContext(Dispatchers.IO) {
        val path = "/api/v1/documents/${binding.documentId}/notifications"
        val proof = recipientChatProof(binding, "GET", path)
        if (proof is VaultResult.Failure) return@withContext proof
        proof as VaultResult.Success
        when (val result = safeRecipientApiCall(binding) {
            buildApi(binding.serverUrl).recipientNotifications(
                binding.documentId,
                proof.data.authorization,
                proof.data.deviceId,
                proof.data.timestamp,
                proof.data.nonce,
                proof.data.signature,
            )
        }) {
            is VaultResult.Failure -> result
            is VaultResult.Success -> VaultResult.Success(result.data.items)
        }
    }

    suspend fun recipientMarkNotificationRead(
        binding: PersistedDeviceBinding,
        notificationId: String,
    ): VaultResult<VaultNotificationDto> = withContext(Dispatchers.IO) {
        val path = "/api/v1/documents/${binding.documentId}/notifications/$notificationId/read"
        val proof = recipientChatProof(binding, "POST", path)
        if (proof is VaultResult.Failure) return@withContext proof
        proof as VaultResult.Success
        safeRecipientApiCall(binding) {
            buildApi(binding.serverUrl).recipientMarkNotificationRead(
                binding.documentId,
                notificationId,
                proof.data.authorization,
                proof.data.deviceId,
                proof.data.timestamp,
                proof.data.nonce,
                proof.data.signature,
            )
        }
    }

    private suspend fun recipientChatProof(
        binding: PersistedDeviceBinding,
        method: String,
        path: String,
    ): VaultResult<RecipientRequestProof> {
        val tokenResult = ensureValidRecipientToken(binding)
        if (tokenResult is VaultResult.Failure) return tokenResult
        val token = tokenVault.recipientToken(binding.deviceId)
            ?: return VaultResult.Failure("TOKEN_MISSING", "Access token unavailable.")
        val timestamp = adjustedEpochSeconds().toString()
        val nonce = RequestProofSigner.generateNonceHex()
        val payload = RequestProofSigner.buildCanonicalRequestPayload(
            method = method,
            path = path,
            queryItems = emptyList(),
            deviceId = binding.deviceId,
            rawToken = token,
            timestampSeconds = timestamp.toLong(),
            nonce = nonce,
        )
        val signature = try {
            keyManager.signPayload(payload, binding.keyAlias)
        } catch (_: DeviceKeyUnavailableException) {
            return VaultResult.Failure(
                "LOCAL_DEVICE_KEY_UNAVAILABLE",
                "The saved device signing key is missing or permanently unavailable. Ask the Owner to revoke the old device grants before reactivation.",
            )
        } catch (_: Exception) {
            return VaultResult.Failure("KEYSTORE_SIGN_ERROR", "Device signing failed.")
        }
        return VaultResult.Success(
            RecipientRequestProof(
                authorization = "Bearer $token",
                deviceId = binding.deviceId,
                timestamp = timestamp,
                nonce = nonce,
                signature = signature,
            ),
        )
    }

    suspend fun checkServiceHealth(serverUrl: String): VaultResult<HealthDto> =
        withContext(Dispatchers.IO) {
            val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure(
                    "INVALID_URL",
                    it.message ?: "Invalid server URL.",
                )
            }
            safeApiCall { buildApi(normalizedUrl).health() }
        }

    private suspend fun ensureValidRecipientToken(binding: PersistedDeviceBinding): VaultResult<Unit> {
        if (hasValidRecipientTokenInMemory(binding)) return VaultResult.Success(Unit)
        return when (val res = renewAccessToken(binding)) {
            is VaultResult.Failure -> {
                tokenVault.clearRecipientToken(binding.deviceId)
                res
            }
            is VaultResult.Success -> VaultResult.Success(Unit)
        }
    }

    private suspend fun syncServerTime(api: FolioVaultApi) {
        try {
            val res = api.health()
            if (res.isSuccessful) {
                res.body()?.serverEpochSeconds?.let { syncClockOffset(it) }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
        }
    }

    private fun syncClockOffset(serverEpochSeconds: Long) {
        val localEpoch = System.currentTimeMillis() / 1000L
        serverClockOffsetSeconds = serverEpochSeconds - localEpoch
    }

    private fun adjustedEpochSeconds(): Long {
        return (System.currentTimeMillis() / 1000L) + serverClockOffsetSeconds
    }

    private fun parseIsoEpochSeconds(iso: String): Long {
        return try {
            Instant.parse(iso).epochSecond
        } catch (_: Exception) {
            adjustedEpochSeconds() + 86_400L
        }
    }

    private suspend fun <T> safeApiCall(block: suspend () -> Response<T>): VaultResult<T> {
        return try {
            val response = block()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    VaultResult.Success(body)
                } else {
                    VaultResult.Failure("EMPTY_RESPONSE", "Server returned an empty body.", response.code())
                }
            } else {
                parseErrorBody(response.errorBody()?.string(), response.code())
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            VaultResult.Failure(
                "NETWORK_ERROR",
                "Cannot reach server. Check your URL or wait briefly if the free-tier server is waking up.",
            )
        } catch (_: Exception) {
            VaultResult.Failure("UNEXPECTED_ERROR", "An unexpected error occurred while contacting the server.")
        }
    }

    private fun parseErrorBody(rawBody: String?, httpStatus: Int): VaultResult.Failure {
        if (!rawBody.isNullOrBlank()) {
            try {
                val parsed = errorAdapter.fromJson(rawBody)
                val detail = parsed?.detail
                if (detail != null) {
                    return VaultResult.Failure(detail.code, detail.message, httpStatus)
                }
            } catch (_: Exception) {
            }
        }
        return VaultResult.Failure(
            code = "HTTP_$httpStatus",
            message = "Server returned status $httpStatus.",
            httpStatus = httpStatus,
        )
    }

    companion object {
        const val DEFAULT_PLACEHOLDER_URL = BuildConfig.DEFAULT_SERVER_URL
    }
}
