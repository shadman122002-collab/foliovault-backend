package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.example.security.DeviceSigningBackend
import com.example.security.InMemoryTokenVault
import com.example.security.PersistedDeviceBinding
import com.example.security.RequestProofSigner
import com.example.security.SecureBindingStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.net.URI
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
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

class VaultRepository(
    private val bindingStore: SecureBindingStore,
    private val keyManager: DeviceSigningBackend,
    private val tokenVault: InMemoryTokenVault,
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val errorAdapter = moshi.adapter(ApiErrorWrapperDto::class.java)

    // Strictly NO HTTP disk cache and NO sensitive header/body logging
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(null)
        .connectTimeout(30, TimeUnit.SECONDS)
        // Free-tier staging may need a cold-start window; avoid surfacing a false
        // network failure while the service is waking or a protected PDF is rendering.
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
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
            if (uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) {
                return Result.failure(
                    IllegalArgumentException("Server URL must not contain credentials, query parameters, or a fragment."),
                )
            }
            if (uri.port == 0 || uri.port > 65535) {
                return Result.failure(IllegalArgumentException("Server URL contains an invalid port."))
            }
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase() ?: return Result.failure(
                IllegalArgumentException("Server URL must include a valid host."),
            )
            val isLocalHost = host == "10.0.2.2" || host == "127.0.0.1" || host == "localhost"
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
        return bindingStore.loadServerUrl() ?: DEFAULT_PLACEHOLDER_URL
    }

    suspend fun saveServerUrl(url: String) {
        bindingStore.saveServerUrl(url)
    }

    suspend fun loadBindings(): List<PersistedDeviceBinding> = bindingStore.loadBindings()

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

    fun ownerSessionToken(): String? = tokenVault.ownerSessionToken
    fun ownerCredentialVersion(): Int = tokenVault.ownerCredentialVersion
    fun ownerSessionExpiresAtEpoch(): Long = tokenVault.ownerSessionExpiresAtEpochSec

    suspend fun restoreOwnerSession(): Boolean = withContext(Dispatchers.IO) {
        val saved = bindingStore.loadOwnerSession() ?: return@withContext false
        if (saved.expiresAtEpochSec <= adjustedEpochSeconds()) {
            bindingStore.clearOwnerSession()
            tokenVault.clearOwnerSession()
            return@withContext false
        }
        tokenVault.setOwnerSession(saved.token, saved.expiresAtEpochSec, saved.credentialVersion)
        true
    }

    suspend fun clearOwnerSession() = withContext(Dispatchers.IO) {
        tokenVault.clearOwnerSession()
        bindingStore.clearOwnerSession()
    }

    suspend fun activateDevice(
        serverUrl: String,
        activationCode: String,
    ): VaultResult<PersistedDeviceBinding> = withContext(Dispatchers.IO) {
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        bindingStore.saveServerUrl(normalizedUrl)

        val keyMeta = try {
            keyManager.getOrCreateDeviceKey()
        } catch (invalidated: com.example.security.DeviceKeyPermanentlyInvalidatedException) {
            return@withContext VaultResult.Failure(
                "DEVICE_KEY_INVALIDATED",
                "This device's Android Keystore signing key was permanently invalidated. Ask the Owner to revoke this device binding and issue a fresh activation code; the consumed code cannot be reused.",
            )
        } catch (_: Exception) {
            return@withContext VaultResult.Failure(
                "KEYSTORE_ERROR",
                "Unable to initialize Android Keystore device key.",
            )
        }

        val api = buildApi(normalizedUrl)
        val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".take(100).ifBlank { "Android Device" }

        val response = safeApiCall {
            api.activate(
                ActivateRequestDto(
                    activationCode = activationCode.trim(),
                    publicKeySpkiB64 = keyMeta.publicKeySpkiB64,
                    keyAlgorithm = keyMeta.algorithm,
                    keySecurityLevel = keyMeta.securityLevel.apiValue,
                    deviceLabel = deviceLabel,
                ),
            )
        }

        return@withContext when (response) {
            is VaultResult.Failure -> response
            is VaultResult.Success -> {
                val body = response.data
                body.document.serverEpochSeconds?.let { syncClockOffset(it) }
                // Token entries are keyed by server device/grant ID. Do not clear other
                // recipients' tokens merely because they share the same PDF document.
                val expEpoch = parseIsoEpochSeconds(body.tokenExpiresAt)
                tokenVault.setRecipientToken(body.deviceId, body.accessToken, expEpoch)

                val binding = PersistedDeviceBinding(
                    serverUrl = normalizedUrl,
                    deviceId = body.deviceId,
                    documentId = body.document.documentId,
                    activationRef = body.activationRef,
                    recipientLabel = body.document.recipientLabel,
                    documentTitle = body.document.title,
                    ownerNote = body.document.ownerNote,
                    pageCount = body.document.pageCount,
                    keyFingerprint = body.keyFingerprint,
                    keySecurityLevel = body.keySecurityLevel,
                    keyAlias = keyMeta.alias,
                )
                bindingStore.saveBinding(binding)
                VaultResult.Success(binding)
            }
        }
    }

    suspend fun renewAccessToken(binding: PersistedDeviceBinding): VaultResult<PersistedDeviceBinding> =
        withContext(Dispatchers.IO) {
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
                is VaultResult.Failure -> return@withContext challengeResult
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
            } catch (invalidated: com.example.security.DeviceKeyPermanentlyInvalidatedException) {
                return@withContext VaultResult.Failure(
                    "DEVICE_KEY_INVALIDATED",
                    "This device's Android Keystore signing key was permanently invalidated. Ask the Owner to revoke this device binding and issue a fresh activation code; the consumed code cannot be reused.",
                )
            } catch (_: Exception) {
                return@withContext VaultResult.Failure(
                    "KEYSTORE_SIGN_ERROR",
                    "Failed to sign challenge with Android Keystore key.",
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

            return@withContext when (exchangeResult) {
                is VaultResult.Failure -> exchangeResult
                is VaultResult.Success -> {
                    val data = exchangeResult.data
                    data.document.serverEpochSeconds?.let { syncClockOffset(it) }
                    tokenVault.setRecipientToken(
                        binding.deviceId,
                        data.accessToken,
                        parseIsoEpochSeconds(data.tokenExpiresAt),
                    )
                    val updated = binding.copy(
                        // The server rotates the one-time activation reference at the
                        // 24-hour boundary. Persist it with this exact device binding.
                        activationRef = data.activationRef,
                        documentTitle = data.document.title,
                        recipientLabel = data.document.recipientLabel,
                        ownerNote = data.document.ownerNote,
                        pageCount = data.document.pageCount,
                    )
                    bindingStore.saveBinding(updated)
                    VaultResult.Success(updated)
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
            } catch (invalidated: com.example.security.DeviceKeyPermanentlyInvalidatedException) {
                return@withContext VaultResult.Failure(
                "DEVICE_KEY_INVALIDATED",
                "This device's Android Keystore signing key was permanently invalidated. Ask the Owner to revoke this device binding and issue a fresh activation code; the consumed code cannot be reused.",
                )
            } catch (_: Exception) {
                return@withContext VaultResult.Failure("KEYSTORE_SIGN_ERROR", "Device signing failed.")
            }

            val api = buildApi(binding.serverUrl)
            val metaRes = safeApiGet {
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
                    if (metaRes.code == "TOKEN_EXPIRED" || metaRes.code == "REQUEST_TIMESTAMP_EXPIRED" || metaRes.code == "ACCESS_EXPIRED") {
                        syncServerTime(api)
                        val renewed = renewAccessToken(binding)
                        if (renewed is VaultResult.Success) {
                            return@withContext renewed
                        }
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
                    )
                    bindingStore.saveBinding(updated)
                    VaultResult.Success(updated)
                }
            }
        }

    suspend fun startPdfPreparation(
        binding: PersistedDeviceBinding,
    ): VaultResult<PdfPreparationStatusDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/documents/${binding.documentId}/prepare",
    ) { api, headers ->
        api.startPdfPreparation(
            documentId = binding.documentId,
            authorization = headers.authorization,
            deviceId = headers.deviceId,
            timestamp = headers.timestamp,
            nonce = headers.nonce,
            signature = headers.signature,
        )
    }

    suspend fun getPdfPreparationStatus(
        binding: PersistedDeviceBinding,
    ): VaultResult<PdfPreparationStatusDto> = recipientChatCall(
        binding = binding,
        method = "GET",
        path = "/api/v1/documents/${binding.documentId}/preparation",
    ) { api, headers ->
        api.getPdfPreparationStatus(
            documentId = binding.documentId,
            authorization = headers.authorization,
            deviceId = headers.deviceId,
            timestamp = headers.timestamp,
            nonce = headers.nonce,
            signature = headers.signature,
        )
    }

    suspend fun fetchProtectedPageBitmap(
        binding: PersistedDeviceBinding,
        pageNumber: Int,
        retriedAfterRefresh: Boolean = false,
        networkRetryCount: Int = 0,
        pagePreparationRetryCount: Int = 0,
    ): VaultResult<Bitmap> = withContext(Dispatchers.IO) {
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
        } catch (invalidated: com.example.security.DeviceKeyPermanentlyInvalidatedException) {
            return@withContext VaultResult.Failure(
                "DEVICE_KEY_INVALIDATED",
                "This device's Android Keystore signing key was permanently invalidated. Ask the Owner to revoke this device binding and issue a fresh activation code; the consumed code cannot be reused.",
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

        try {
            var pageIsPreparing = false
            val responseResult = httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = parseErrorBody(resp.body?.string(), resp.code)
                    when {
                        err.code == "PAGE_PREPARING" -> {
                            pageIsPreparing = true
                            err
                        }
                        !retriedAfterRefresh &&
                            (err.code == "TOKEN_EXPIRED" || err.code == "REQUEST_TIMESTAMP_EXPIRED" || err.code == "ACCESS_EXPIRED") -> {
                            syncServerTime(buildApi(binding.serverUrl))
                            val renew = renewAccessToken(binding)
                            if (renew is VaultResult.Success) {
                                fetchProtectedPageBitmap(
                                    binding = renew.data,
                                    pageNumber = pageNumber,
                                    retriedAfterRefresh = true,
                                    networkRetryCount = networkRetryCount,
                                    pagePreparationRetryCount = pagePreparationRetryCount,
                                )
                            } else {
                                err
                            }
                        }
                        err.httpStatus in setOf(500, 502, 503, 504) && networkRetryCount < 2 -> {
                            delay(700L * (networkRetryCount + 1))
                            fetchProtectedPageBitmap(
                                binding = binding,
                                pageNumber = pageNumber,
                                retriedAfterRefresh = retriedAfterRefresh,
                                networkRetryCount = networkRetryCount + 1,
                                pagePreparationRetryCount = pagePreparationRetryCount,
                            )
                        }
                        else -> err
                    }
                } else {
                    val rawBytes = resp.body?.bytes()
                        ?: return@use VaultResult.Failure("EMPTY_IMAGE", "Page image response was empty.")
                    try {
                        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                            ?: return@use VaultResult.Failure("DECODE_ERROR", "Unable to render protected page image.")
                        VaultResult.Success(bitmap)
                    } finally {
                        rawBytes.fill(0)
                    }
                }
            }
            if (pageIsPreparing) {
                if (pagePreparationRetryCount >= 60) {
                    return@withContext VaultResult.Failure(
                        "PAGE_PREPARATION_TIMEOUT",
                        "This page is taking longer than expected to prepare. Retry shortly.",
                        503,
                    )
                }
                // Matches the API Retry-After cadence and keeps lookahead requests
                // under the per-device rate limit while the server prepares pages.
                delay(2_000L)
                return@withContext fetchProtectedPageBitmap(
                    binding = binding,
                    pageNumber = pageNumber,
                    retriedAfterRefresh = retriedAfterRefresh,
                    networkRetryCount = networkRetryCount,
                    pagePreparationRetryCount = pagePreparationRetryCount + 1,
                )
            }
            responseResult
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            if (networkRetryCount < 2) {
                delay(700L * (networkRetryCount + 1))
                return@withContext fetchProtectedPageBitmap(
                    binding = binding,
                    pageNumber = pageNumber,
                    retriedAfterRefresh = retriedAfterRefresh,
                    networkRetryCount = networkRetryCount + 1,
                    pagePreparationRetryCount = pagePreparationRetryCount,
                )
            }
            VaultResult.Failure(
                "NETWORK_ERROR",
                "Could not reach server after automatic retries. If using a free-tier host, it may be waking up from sleep.",
            )
        } catch (_: Exception) {
            VaultResult.Failure("UNEXPECTED_ERROR", "Failed to load protected page.")
        }
    }

    suspend fun unlinkBinding(binding: PersistedDeviceBinding) {
        tokenVault.clearRecipientToken(binding.deviceId)
        bindingStore.removeBinding(binding.deviceId)
        // All document grants on this install share one hardware-backed signing key.
        // Keep it until the last local grant is removed.
        if (bindingStore.loadBindings().isEmpty()) {
            try {
                keyManager.deleteDeviceKey(binding.keyAlias)
            } catch (_: Exception) {
            }
        }
    }

    // --- Owner Console Operations ---

    suspend fun ownerLogin(serverUrl: String, passphrase: String): VaultResult<Int> =
        withContext(Dispatchers.IO) {
            val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            bindingStore.saveServerUrl(normalizedUrl)
            val api = buildApi(normalizedUrl)
            when (val res = safeApiCall { api.ownerLogin(OwnerLoginRequestDto(passphrase)) }) {
                is VaultResult.Failure -> res
                is VaultResult.Success -> {
                    val expiresAt = parseIsoEpochSeconds(res.data.expiresAt)
                    tokenVault.setOwnerSession(
                        token = res.data.sessionToken,
                        expiresAtEpochSec = expiresAt,
                        credentialVersion = res.data.credentialVersion,
                    )
                    bindingStore.saveOwnerSession(
                        token = res.data.sessionToken,
                        expiresAtEpochSec = expiresAt,
                        credentialVersion = res.data.credentialVersion,
                    )
                    VaultResult.Success(res.data.credentialVersion)
                }
            }
        }

    suspend fun ownerLogout(serverUrl: String): VaultResult<Unit> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
        tokenVault.clearOwnerSession()
        bindingStore.clearOwnerSession()
        if (token == null) return@withContext VaultResult.Success(Unit)
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrNull() ?: return@withContext VaultResult.Success(Unit)
        safeApiCall { buildApi(normalizedUrl).ownerLogout("Bearer $token") }
        VaultResult.Success(Unit)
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
                bindingStore.clearOwnerSession()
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
                val expiresAt = parseIsoEpochSeconds(res.data.expiresAt)
                tokenVault.setOwnerSession(
                    token = res.data.sessionToken,
                    expiresAtEpochSec = expiresAt,
                    credentialVersion = res.data.credentialVersion,
                )
                bindingStore.saveOwnerSession(
                    token = res.data.sessionToken,
                    expiresAtEpochSec = expiresAt,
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
            safeApiGet { buildApi(normalizedUrl).ownerListDocuments("Bearer $token") }
        }

    suspend fun ownerListFolders(serverUrl: String): VaultResult<List<OwnerFolderDto>> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiGet { buildApi(url).ownerListFolders("Bearer $token") }
        }

    suspend fun ownerCreateFolder(serverUrl: String, name: String): VaultResult<OwnerFolderDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(url).ownerCreateFolder("Bearer $token", FolderCreateRequestDto(name.trim())) }
        }

    suspend fun ownerRenameFolder(serverUrl: String, folderId: String, name: String): VaultResult<OwnerFolderDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(url).ownerRenameFolder("Bearer $token", folderId, FolderCreateRequestDto(name.trim())) }
        }

    suspend fun ownerDeleteFolder(serverUrl: String, folderId: String): VaultResult<FolderActionResponseDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(url).ownerDeleteFolder("Bearer $token", folderId) }
        }

    suspend fun ownerMoveDocumentToFolder(serverUrl: String, folderId: String, documentId: String): VaultResult<OwnerActionResponseDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(url).ownerMoveDocumentToFolder("Bearer $token", folderId, documentId) }
        }

    suspend fun ownerRemoveDocumentFromFolder(serverUrl: String, folderId: String, documentId: String): VaultResult<OwnerActionResponseDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(url).ownerRemoveDocumentFromFolder("Bearer $token", folderId, documentId) }
        }

    suspend fun ownerAssignFolderToRecipient(serverUrl: String, folderId: String, recipientLabel: String): VaultResult<FolderAssignResponseDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall {
                buildApi(url).ownerAssignFolderToRecipient(
                    "Bearer $token", folderId, FolderAssignRecipientRequestDto(recipientLabel.trim()),
                )
            }
        }

    suspend fun ownerListRenewalRequests(serverUrl: String): VaultResult<List<OwnerRenewalRequestDto>> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiGet { buildApi(url).ownerListRenewalRequests("Bearer $token") }
        }

    suspend fun ownerDecideRenewalRequest(
        serverUrl: String,
        requestId: String,
        approve: Boolean,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val url = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(url).ownerDecideRenewalRequest(
                "Bearer $token", requestId, RenewalDecisionRequestDto(approve),
            )
        }
    }

    suspend fun ownerListNotifications(serverUrl: String): VaultResult<List<AppNotificationDto>> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiGet { buildApi(url).ownerListNotifications("Bearer $token", limit = 30) }
        }

    suspend fun ownerMarkNotificationRead(serverUrl: String, notificationId: String): VaultResult<OwnerActionResponseDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val url = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiCall { buildApi(url).ownerMarkNotificationRead("Bearer $token", notificationId) }
        }

    suspend fun ownerAccessHistory(serverUrl: String): VaultResult<OwnerAccessHistoryDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiGet { buildApi(normalizedUrl).ownerAccessHistory("Bearer $token", limit = 50) }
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

    suspend fun ownerStorageInventory(serverUrl: String): VaultResult<OwnerStorageInventoryDto> =
        withContext(Dispatchers.IO) {
            val token = tokenVault.ownerSessionToken
                ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
            val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
                return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
            }
            safeApiGet { buildApi(normalizedUrl).ownerStorageInventory("Bearer $token") }
        }

    suspend fun ownerDeleteOrphanStorageObject(
        serverUrl: String,
        blobKey: String,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerDeleteOrphanStorageObject(
                authorization = "Bearer $token",
                body = DeleteStorageObjectRequestDto(blobKey),
            )
        }
    }

    suspend fun ownerDeleteDocument(
        serverUrl: String,
        documentId: String,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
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
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): VaultResult<OwnerDocumentUploadResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        val filePart = MultipartBody.Part.createFormData(
            name = "file",
            filename = fileName.ifBlank { "document.pdf" },
            body = ProgressRequestBody(pdfBytes, "application/pdf".toMediaType(), onProgress),
        )
        val textType = "text/plain".toMediaType()
        try {
            safeApiCall {
                buildApi(normalizedUrl).ownerUploadDocument(
                    authorization = "Bearer $token",
                    file = filePart,
                    title = title.trim().toRequestBody(textType),
                    recipientLabel = recipientLabel.trim().toRequestBody(textType),
                    ownerNote = ownerNote.trim().toRequestBody(textType),
                )
            }
        } finally {
            pdfBytes.fill(0)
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

    suspend fun ownerCreateRecipientGrant(
        serverUrl: String,
        documentId: String,
        recipientLabel: String,
    ): VaultResult<GenerateActivationCodeResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        if (recipientLabel.trim().isBlank()) {
            return@withContext VaultResult.Failure("INVALID_RECIPIENT", "Enter a recipient name or label.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerCreateRecipientGrant(
                authorization = "Bearer $token",
                documentId = documentId,
                body = CreateRecipientGrantRequestDto(recipientLabel.trim()),
            )
        }
    }

    suspend fun ownerReissueGrantActivationCode(
        serverUrl: String,
        grantId: String,
    ): VaultResult<GenerateActivationCodeResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerReissueGrantActivationCode("Bearer $token", grantId) }
    }

    suspend fun ownerRevokeRecipientGrant(
        serverUrl: String,
        grantId: String,
    ): VaultResult<OwnerGrantItemDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerRevokeRecipientGrant("Bearer $token", grantId) }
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


    private data class RecipientChatProofHeaders(
        val authorization: String,
        val deviceId: String,
        val timestamp: String,
        val nonce: String,
        val signature: String,
    )

    private suspend fun <T> recipientChatCall(
        binding: PersistedDeviceBinding,
        method: String,
        path: String,
        queryItems: List<Pair<String, String>> = emptyList(),
        request: suspend (FolioVaultApi, RecipientChatProofHeaders) -> Response<T>,
    ): VaultResult<T> = withContext(Dispatchers.IO) {
        var activeBinding = binding
        for (attempt in 0..1) {
            when (val tokenResult = ensureValidRecipientToken(activeBinding)) {
                is VaultResult.Failure -> return@withContext tokenResult
                is VaultResult.Success -> Unit
            }
            val token = tokenVault.recipientToken(activeBinding.deviceId)
                ?: return@withContext VaultResult.Failure("TOKEN_MISSING", "Access token unavailable.")
            val timestamp = adjustedEpochSeconds()
            val nonce = RequestProofSigner.generateNonceHex()
            val payload = RequestProofSigner.buildCanonicalRequestPayload(
                method = method,
                path = path,
                queryItems = queryItems,
                deviceId = activeBinding.deviceId,
                rawToken = token,
                timestampSeconds = timestamp,
                nonce = nonce,
            )
            val signature = try {
                keyManager.signPayload(payload, activeBinding.keyAlias)
            } catch (invalidated: com.example.security.DeviceKeyPermanentlyInvalidatedException) {
                return@withContext VaultResult.Failure(
                "DEVICE_KEY_INVALIDATED",
                "This device's Android Keystore signing key was permanently invalidated. Ask the Owner to revoke this device binding and issue a fresh activation code; the consumed code cannot be reused.",
                )
            } catch (_: Exception) {
                return@withContext VaultResult.Failure("KEYSTORE_SIGN_ERROR", "Device signing failed.")
            }
            val headers = RecipientChatProofHeaders(
                authorization = "Bearer $token",
                deviceId = activeBinding.deviceId,
                timestamp = timestamp.toString(),
                nonce = nonce,
                signature = signature,
            )
            val api = buildApi(activeBinding.serverUrl)
            val apiResult = if (method.equals("GET", ignoreCase = true)) {
                safeApiGet { request(api, headers) }
            } else {
                safeApiCall { request(api, headers) }
            }
            when (val result = apiResult) {
                is VaultResult.Success -> return@withContext result
                is VaultResult.Failure -> {
                    val expired = result.code in setOf(
                        "TOKEN_EXPIRED",
                        "REQUEST_TIMESTAMP_EXPIRED",
                        "ACCESS_EXPIRED",
                    )
                    if (!expired || attempt == 1) return@withContext result
                    syncServerTime(api)
                    when (val renewed = renewAccessToken(activeBinding)) {
                        is VaultResult.Failure -> return@withContext renewed
                        is VaultResult.Success -> activeBinding = renewed.data
                    }
                }
            }
        }
        VaultResult.Failure("TOKEN_REFRESH_FAILED", "Unable to refresh the device authorization token.")
    }

    suspend fun recipientCreateChatRequest(
        binding: PersistedDeviceBinding,
        initialMessage: String,
    ): VaultResult<ChatRequestDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/chat/requests",
    ) { api, h ->
        api.recipientCreateChatRequest(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
            OwnerChatRequestCreateDto(binding.deviceId, initialMessage.trim()),
        )
    }

    suspend fun recipientListAssignedFolders(
        binding: PersistedDeviceBinding,
    ): VaultResult<List<RecipientFolderDto>> = recipientChatCall(
        binding = binding,
        method = "GET",
        path = "/api/v1/recipient/folders",
    ) { api, h ->
        api.recipientListAssignedFolders(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
        )
    }

    suspend fun recipientListNotifications(
        binding: PersistedDeviceBinding,
    ): VaultResult<List<AppNotificationDto>> = recipientChatCall(
        binding = binding,
        method = "GET",
        path = "/api/v1/recipient/notifications",
    ) { api, h ->
        api.recipientListNotifications(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature, limit = 30,
        )
    }

    suspend fun reportCaptureEventFromCurrentBinding(activeDeviceId: String?): VaultResult<CaptureEventResponseDto> {
        if (activeDeviceId.isNullOrBlank()) {
            return VaultResult.Failure("NO_ACTIVE_PROTECTED_DOCUMENT", "No protected PDF is currently open; no capture-policy event was submitted.")
        }
        val binding = loadBindings().firstOrNull {
            it.deviceId == activeDeviceId && hasValidRecipientTokenInMemory(it)
        } ?: return VaultResult.Failure("RECIPIENT_BINDING_UNAVAILABLE", "The active protected PDF's approved device binding is unavailable.")
        return recipientChatCall(
            binding = binding,
            method = "POST",
            path = "/api/v1/security/capture-event",
        ) { api, h ->
            api.recipientReportCaptureEvent(
                h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
            )
        }
    }

    suspend fun recipientMarkNotificationRead(
        binding: PersistedDeviceBinding,
        notificationId: String,
    ): VaultResult<OwnerActionResponseDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/recipient/notifications/$notificationId/read",
    ) { api, h ->
        api.recipientMarkNotificationRead(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature, notificationId,
        )
    }

    suspend fun recipientBlockChat(
        binding: PersistedDeviceBinding,
        conversationId: String,
    ): VaultResult<OwnerActionResponseDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/chat/conversations/$conversationId/block",
    ) { api, h ->
        api.recipientBlockChat(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature, conversationId,
        )
    }

    suspend fun recipientReportChat(
        binding: PersistedDeviceBinding,
        conversationId: String,
        reason: String,
    ): VaultResult<OwnerActionResponseDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/chat/conversations/$conversationId/report",
    ) { api, h ->
        api.recipientReportChat(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
            conversationId, ChatReportRequestDto(reason.trim()),
        )
    }

    suspend fun recipientListChatRequests(
        binding: PersistedDeviceBinding,
    ): VaultResult<List<ChatRequestDto>> = recipientChatCall(
        binding = binding,
        method = "GET",
        path = "/api/v1/chat/requests",
    ) { api, h ->
        api.recipientListChatRequests(h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature)
    }

    suspend fun recipientDecideChatRequest(
        binding: PersistedDeviceBinding,
        requestId: String,
        accept: Boolean,
    ): VaultResult<ChatRequestDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/chat/requests/$requestId/decision",
    ) { api, h ->
        api.recipientDecideChatRequest(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
            requestId, ChatRequestDecisionDto(accept),
        )
    }

    suspend fun recipientListChatMessages(
        binding: PersistedDeviceBinding,
        conversationId: String,
        markRead: Boolean = false,
    ): VaultResult<List<ChatMessageDto>> = recipientChatCall(
        binding = binding,
        method = "GET",
        path = "/api/v1/chat/conversations/$conversationId/messages",
        queryItems = listOf("mark_read" to markRead.toString()),
    ) { api, h ->
        api.recipientListChatMessages(h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature, conversationId, markRead)
    }

    suspend fun recipientListChatReviewQueue(
        binding: PersistedDeviceBinding,
        conversationId: String,
        markRead: Boolean = false,
    ): VaultResult<List<ChatMessageDto>> = recipientChatCall(
        binding = binding,
        method = "GET",
        path = "/api/v1/chat/conversations/$conversationId/review-queue",
        queryItems = listOf("mark_read" to markRead.toString()),
    ) { api, h ->
        api.recipientListChatReviewQueue(h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature, conversationId, markRead)
    }

    suspend fun recipientSendChatMessage(
        binding: PersistedDeviceBinding,
        conversationId: String,
        message: String,
    ): VaultResult<ChatMessageDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/chat/conversations/$conversationId/messages",
    ) { api, h ->
        api.recipientSendChatMessage(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
            conversationId, ChatMessageCreateDto(message),
        )
    }

    suspend fun recipientReviewChatMessage(
        binding: PersistedDeviceBinding,
        messageId: String,
        approve: Boolean,
    ): VaultResult<ChatMessageDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/chat/messages/$messageId/review",
    ) { api, h ->
        api.recipientReviewChatMessage(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
            messageId, ChatMessageDecisionDto(approve),
        )
    }

    suspend fun recipientChatPresence(
        binding: PersistedDeviceBinding,
        conversationId: String,
    ): VaultResult<ChatPresenceDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/chat/conversations/$conversationId/presence",
    ) { api, h ->
        api.recipientChatPresence(h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature, conversationId)
    }


    suspend fun ownerSetChatBlocked(
        serverUrl: String,
        conversationId: String,
        blocked: Boolean,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        val api = buildApi(normalizedUrl)
        safeApiCall {
            if (blocked) api.ownerBlockChat("Bearer $token", conversationId)
            else api.ownerUnblockChat("Bearer $token", conversationId)
        }
    }

    suspend fun ownerCreateChatRequest(
        serverUrl: String,
        grantId: String,
        initialMessage: String,
    ): VaultResult<ChatRequestDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerCreateChatRequest(
                "Bearer $token",
                OwnerChatRequestCreateDto(grantId, initialMessage.trim()),
            )
        }
    }

    suspend fun ownerDecideChatRequest(
        serverUrl: String,
        requestId: String,
        accept: Boolean,
    ): VaultResult<ChatRequestDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerDecideChatRequest(
                "Bearer $token", requestId, ChatRequestDecisionDto(accept),
            )
        }
    }

    suspend fun ownerListChatRequests(
        serverUrl: String,
        grantId: String,
    ): VaultResult<List<ChatRequestDto>> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiGet { buildApi(normalizedUrl).ownerListChatRequests("Bearer $token", grantId) }
    }

    suspend fun ownerListChatMessages(
        serverUrl: String,
        grantId: String,
        markRead: Boolean = false,
    ): VaultResult<List<ChatMessageDto>> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiGet { buildApi(normalizedUrl).ownerListChatMessages("Bearer $token", grantId, markRead) }
    }

    suspend fun ownerListChatReviewQueue(
        serverUrl: String,
        grantId: String,
        markRead: Boolean = false,
    ): VaultResult<List<ChatMessageDto>> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiGet { buildApi(normalizedUrl).ownerListChatReviewQueue("Bearer $token", grantId, markRead) }
    }

    suspend fun ownerSendChatMessage(
        serverUrl: String,
        conversationId: String,
        message: String,
    ): VaultResult<ChatMessageDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerSendChatMessage(
                "Bearer $token", conversationId, ChatMessageCreateDto(message),
            )
        }
    }

    suspend fun ownerReviewChatMessage(
        serverUrl: String,
        messageId: String,
        approve: Boolean,
    ): VaultResult<ChatMessageDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerReviewChatMessage(
                "Bearer $token", messageId, ChatMessageDecisionDto(approve),
            )
        }
    }


    suspend fun ownerResetCaptureBan(
        serverUrl: String,
        grantId: String,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerResetCaptureBan("Bearer $token", grantId) }
    }

    suspend fun ownerResetChatLanguageBan(
        serverUrl: String,
        grantId: String,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerResetChatLanguageBan("Bearer $token", grantId) }
    }

    suspend fun ownerChatPresence(
        serverUrl: String,
        conversationId: String,
    ): VaultResult<ChatPresenceDto> = withContext(Dispatchers.IO) {
        val token = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        safeApiCall { buildApi(normalizedUrl).ownerChatPresence("Bearer $token", conversationId) }
    }

    private suspend fun ensureValidRecipientToken(binding: PersistedDeviceBinding): VaultResult<Unit> {
        if (hasValidRecipientTokenInMemory(binding)) return VaultResult.Success(Unit)
        return when (val res = renewAccessToken(binding)) {
            is VaultResult.Failure -> res
            is VaultResult.Success -> VaultResult.Success(Unit)
        }
    }

    private suspend fun syncServerTime(api: FolioVaultApi) {
        try {
            val res = api.health()
            if (res.isSuccessful) {
                res.body()?.serverEpochSeconds?.let { syncClockOffset(it) }
            }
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

    /**
     * Bounded retry policy for idempotent GET requests only. Mutating POST/PATCH/DELETE
     * calls continue through safeApiCall and are never replayed without an idempotency key.
     */
    private suspend fun <T> safeApiGet(block: suspend () -> Response<T>): VaultResult<T> {
        val retryDelaysMs = longArrayOf(450L, 1_250L)
        var attempt = 0
        while (true) {
            val result = safeApiCall(block)
            val failure = result as? VaultResult.Failure ?: return result
            val retryable = failure.code == "NETWORK_ERROR" ||
                failure.httpStatus in setOf(408, 502, 503, 504)
            if (!retryable || attempt >= retryDelaysMs.size) return result
            delay(retryDelaysMs[attempt])
            attempt += 1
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
            // Never turn coroutine cancellation into a normal API failure. In particular,
            // navigating away must cancel the in-flight upload/request instead of continuing
            // to mutate UI state in the background.
            throw cancelled
        } catch (_: IOException) {
            VaultResult.Failure(
                "NETWORK_ERROR",
                "The server did not respond in time. Check the connection and retry; a free-tier server may still be waking from idle.",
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
        const val DEFAULT_PLACEHOLDER_URL = "https://your-foliovault-api.onrender.com"
    }

    suspend fun recipientRegisterPushTokenWithChallenge(
        binding: PersistedDeviceBinding,
        token: String,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val normalizedToken = token.trim()
        if (normalizedToken.length < 20 || normalizedToken.length > 4096) {
            return@withContext VaultResult.Failure("INVALID_PUSH_TOKEN", "Firebase returned an invalid push token.")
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
            is VaultResult.Failure -> return@withContext challengeResult
            is VaultResult.Success -> challengeResult.data
        }
        val timestampIso = Instant.ofEpochSecond(adjustedEpochSeconds()).toString()
        val payload = RequestProofSigner.buildFcmTokenRegistrationPayload(
            nonceB64 = challenge.nonceB64,
            deviceId = binding.deviceId,
            documentId = binding.documentId,
            timestampIso = timestampIso,
            rawFcmToken = normalizedToken,
        )
        val signatureB64 = try {
            keyManager.signPayload(payload, binding.keyAlias)
        } catch (invalidated: com.example.security.DeviceKeyPermanentlyInvalidatedException) {
            return@withContext VaultResult.Failure(
                "DEVICE_KEY_INVALIDATED",
                "This device's Android Keystore signing key was permanently invalidated. Ask the Owner to revoke this device binding and issue a fresh activation code; the consumed code cannot be reused.",
            )
        } catch (_: Exception) {
            return@withContext VaultResult.Failure(
                "KEYSTORE_SIGN_ERROR",
                "Failed to sign the FCM registration challenge with Android Keystore.",
            )
        }
        safeApiCall {
            api.recipientRegisterPushTokenWithChallenge(
                FcmTokenChallengeRegistrationRequestDto(
                    deviceId = binding.deviceId,
                    documentId = binding.documentId,
                    nonceId = challenge.nonceId,
                    timestampIso = timestampIso,
                    signatureB64 = signatureB64,
                    token = normalizedToken,
                ),
            )
        }
    }

    suspend fun recipientRegisterPushToken(
        binding: PersistedDeviceBinding,
        token: String,
    ): VaultResult<OwnerActionResponseDto> {
        val normalizedToken = token.trim()
        if (normalizedToken.length < 20 || normalizedToken.length > 4096) {
            return VaultResult.Failure("INVALID_PUSH_TOKEN", "Firebase returned an invalid push token.")
        }
        return recipientChatCall(
            binding = binding,
            method = "POST",
            path = "/api/v1/recipient/push-token",
        ) { api, h ->
            api.recipientRegisterPushToken(
                h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
                FcmTokenRegistrationRequestDto(normalizedToken),
            )
        }
    }


    suspend fun ownerRegisterPushToken(
        serverUrl: String,
        token: String,
    ): VaultResult<OwnerActionResponseDto> = withContext(Dispatchers.IO) {
        val sessionToken = tokenVault.ownerSessionToken
            ?: return@withContext VaultResult.Failure("OWNER_AUTH_REQUIRED", "Sign in to Owner Console first.")
        val normalizedUrl = currentServerUrlOrDefault(serverUrl).getOrElse {
            return@withContext VaultResult.Failure("INVALID_URL", it.message ?: "Invalid server URL.")
        }
        val normalizedToken = token.trim()
        if (normalizedToken.length < 20 || normalizedToken.length > 4096) {
            return@withContext VaultResult.Failure("INVALID_PUSH_TOKEN", "Firebase returned an invalid push token.")
        }
        safeApiCall {
            buildApi(normalizedUrl).ownerRegisterPushToken(
                "Bearer $sessionToken",
                FcmTokenRegistrationRequestDto(normalizedToken),
            )
        }
    }



    suspend fun recipientUpdateReaderPresence(
        binding: PersistedDeviceBinding,
        sessionId: String,
        isReading: Boolean,
    ): VaultResult<OwnerActionResponseDto> = recipientChatCall(
        binding = binding,
        method = "POST",
        path = "/api/v1/recipient/reader-presence",
    ) { api, h ->
        api.recipientUpdateReaderPresence(
            h.authorization, h.deviceId, h.timestamp, h.nonce, h.signature,
            ReaderPresenceRequestDto(sessionId, isReading),
        )
    }


}

private class ProgressRequestBody(
    private val bytes: ByteArray,
    private val mediaType: okhttp3.MediaType,
    private val onProgress: (Long, Long) -> Unit,
) : RequestBody() {
    override fun contentType(): okhttp3.MediaType = mediaType

    override fun contentLength(): Long = bytes.size.toLong()

    override fun writeTo(sink: BufferedSink) {
        val total = bytes.size.toLong()
        var offset = 0
        val chunkSize = 64 * 1024
        while (offset < bytes.size) {
            val count = minOf(chunkSize, bytes.size - offset)
            sink.write(bytes, offset, count)
            offset += count
            onProgress(offset.toLong(), total)
        }
        if (bytes.isEmpty()) onProgress(0L, 0L)
    }
}
