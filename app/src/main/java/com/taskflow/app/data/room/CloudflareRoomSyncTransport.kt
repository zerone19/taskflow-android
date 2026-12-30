package com.taskflow.app.data.room

import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.LocalAccount
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.RoomMessageKind
import com.taskflow.app.data.model.RoomSyncState
import com.taskflow.app.data.plan.MiniJson
import com.taskflow.app.data.repository.PlanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object CloudflareRoomApi {
    private const val MAX_RESPONSE_BYTES = 512 * 1024

    fun normalizeBaseUrl(raw: String): String? {
        val clean = raw.trim().trimEnd('/')
        if (clean.isEmpty()) return null
        if (!clean.startsWith("https://", ignoreCase = true)) return null
        return runCatching {
            val url = URL(clean)
            if (url.protocol.equals("https", ignoreCase = true) && url.host.isNotBlank()) clean else null
        }.getOrNull()
    }

    fun parseJoinResponse(json: String): Result<Plan> = runCatching {
        val root = MiniJson.parse(json) as? Map<*, *>
            ?: error("Respons server tidak valid.")
        val room = root["room"] as? Map<*, *>
            ?: error("Data Room tidak ditemukan.")
        val roomCode = (room["roomCode"] as? String)?.trim()?.takeIf(AccountIds::isValid)
            ?: error("Kode Room tidak valid.")
        val name = (room["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Room $roomCode"
        val description = (room["description"] as? String)?.trim().orEmpty()
        val icon = (room["icon"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "flag"
        val colorHex = (room["colorHex"] as? Number)?.toLong() ?: 0xFF6735E8L
        val ownerAccountId = (room["ownerAccountId"] as? String)?.trim()?.takeIf(AccountIds::isValid)
        val members = parseStringList(root["members"])
        val now = System.currentTimeMillis()
        Plan(
            name = name,
            description = description,
            kind = PlanKind.COLLABORATION,
            icon = icon,
            colorHex = colorHex,
            members = members,
            roomCode = roomCode,
            ownerAccountId = ownerAccountId,
            createdAt = (room["createdAt"] as? Number)?.toLong() ?: now,
            updatedAt = (room["updatedAt"] as? Number)?.toLong() ?: now
        )
    }

    fun parseMessagesResponse(json: String, planId: Long): Result<RoomPullResult> = runCatching {
        val root = MiniJson.parse(json) as? Map<*, *>
            ?: error("Respons pesan tidak valid.")
        val rawMessages = root["messages"] as? List<*> ?: emptyList<Any?>()
        val messages = rawMessages.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val body = (obj["body"] as? String)?.trim().orEmpty()
            if (body.isEmpty()) return@mapNotNull null
            val senderId = (obj["senderAccountId"] as? String)?.trim().orEmpty()
            val senderName = (obj["senderName"] as? String)?.trim().orEmpty().ifEmpty { "Anggota" }
            val kind = (obj["kind"] as? String)?.let {
                runCatching { RoomMessageKind.valueOf(it) }.getOrNull()
            } ?: RoomMessageKind.CHAT
            val createdAt = (obj["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            RoomMessage(
                planId = planId,
                senderAccountId = senderId,
                senderName = senderName,
                body = body,
                kind = kind,
                syncState = RoomSyncState.SYNCED,
                createdAt = createdAt
            )
        }
        val members = parseStringList(root["members"])
        RoomPullResult(messages = messages, members = members)
    }

    internal fun readResponseBody(connection: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        if (stream == null) return ""
        return stream.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(4096)
            var total = 0
            while (true) {
                val read = input.read(chunk)
                if (read <= 0) break
                total += read
                require(total <= MAX_RESPONSE_BYTES) { "Respons server terlalu besar." }
                buffer.write(chunk, 0, read)
            }
            buffer.toString(Charsets.UTF_8.name())
        }
    }

    private fun parseStringList(value: Any?): List<String> {
        val list = value as? List<*> ?: return emptyList()
        return list.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .distinctBy { it.lowercase() }
    }
}

class CloudflareRoomSyncTransport(
    private val planRepository: PlanRepository,
    private val baseUrlProvider: () -> String
) : RoomSyncTransport {

    private fun normalizedUrl(): String? = CloudflareRoomApi.normalizeBaseUrl(baseUrlProvider())

    override val isCloudConnected: Boolean
        get() = normalizedUrl() != null

    override val statusLabel: String
        get() = if (isCloudConnected) {
            "Sinkronisasi online · Aktif"
        } else {
            "Mode lokal"
        }

    override suspend fun checkHealth(): Result<Unit> {
        val base = normalizedUrl() ?: return Result.failure(
            IllegalStateException("Layanan sinkronisasi belum tersedia.")
        )
        return request(base, "GET", "/health", account = null, body = null).map { Unit }
    }

    override suspend fun ensureRoomCreated(
        plan: Plan,
        account: LocalAccount,
        online: Boolean
    ): Boolean {
        val base = normalizedUrl() ?: return false
        val code = plan.roomCode?.takeIf(AccountIds::isValid) ?: return false
        if (!online || account.authToken.length < 32) return false
        val payload = MiniJson.stringify(
            linkedMapOf<String, Any?>(
                "roomCode" to code,
                "name" to plan.name,
                "description" to plan.description,
                "icon" to plan.icon,
                "colorHex" to plan.colorHex,
                "members" to plan.members
            )
        )
        return request(base, "POST", "/rooms", account, payload).isSuccess
    }

    override suspend fun joinRoomByInviteId(
        inviteId: String,
        account: LocalAccount,
        online: Boolean
    ): Result<Plan?> {
        val local = planRepository.getPlanByRoomCode(inviteId)
        val base = normalizedUrl()
        if (base == null || !online || account.authToken.length < 32) {
            return Result.success(local)
        }
        val response = request(base, "POST", "/rooms/$inviteId/join", account, "{}")
        return response.fold(
            onSuccess = { json ->
                CloudflareRoomApi.parseJoinResponse(json).map { remote ->
                    local?.copy(
                        name = remote.name,
                        description = remote.description,
                        members = (local.members + remote.members).distinctBy { it.lowercase() },
                        ownerAccountId = local.ownerAccountId ?: remote.ownerAccountId
                    ) ?: remote
                }
            },
            onFailure = { err ->
                if (local != null) Result.success(local) else Result.failure(err)
            }
        )
    }

    override suspend fun inviteMember(
        roomCode: String,
        inviteId: String,
        memberName: String,
        account: LocalAccount,
        online: Boolean
    ): Boolean {
        val base = normalizedUrl() ?: return false
        if (!online || account.authToken.length < 32) return false
        val payload = MiniJson.stringify(
            linkedMapOf<String, Any?>(
                "accountId" to inviteId,
                "displayName" to memberName.ifBlank { "Anggota" }
            )
        )
        return request(base, "POST", "/rooms/$roomCode/invite", account, payload).isSuccess
    }

    override suspend fun publishMessage(
        roomCode: String,
        message: RoomMessage,
        account: LocalAccount,
        online: Boolean
    ): RoomSyncState {
        if (!online) return RoomSyncState.LOCAL_ONLY
        val base = normalizedUrl() ?: return RoomSyncState.PENDING_SYNC
        if (account.authToken.length < 32) return RoomSyncState.PENDING_SYNC
        val clientId = "${roomCode}_${message.senderAccountId}_${message.createdAt}_${message.body.hashCode()}"
        val payload = MiniJson.stringify(
            linkedMapOf<String, Any?>(
                "clientId" to clientId,
                "body" to message.body,
                "kind" to message.kind.name,
                "createdAt" to message.createdAt
            )
        )
        return if (request(base, "POST", "/rooms/$roomCode/messages", account, payload).isSuccess) {
            RoomSyncState.SYNCED
        } else {
            RoomSyncState.PENDING_SYNC
        }
    }

    override suspend fun fetchNewMessages(
        roomCode: String,
        planId: Long,
        since: Long,
        account: LocalAccount,
        online: Boolean
    ): Result<RoomPullResult> {
        val base = normalizedUrl() ?: return Result.success(RoomPullResult(emptyList(), emptyList()))
        if (!online || account.authToken.length < 32) {
            return Result.success(RoomPullResult(emptyList(), emptyList()))
        }
        val query = if (since > 0) "?since=$since" else ""
        return request(base, "GET", "/rooms/$roomCode/messages$query", account, null).fold(
            onSuccess = { json -> CloudflareRoomApi.parseMessagesResponse(json, planId) },
            onFailure = { err -> Result.failure(err) }
        )
    }

    private suspend fun request(
        baseUrl: String,
        method: String,
        path: String,
        account: LocalAccount?,
        body: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 5_000
                readTimeout = 5_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
                if (account != null) {
                    setRequestProperty("X-Account-Id", account.accountId)
                    setRequestProperty("X-Account-Token", account.authToken)
                    setRequestProperty(
                        "X-Account-Name",
                        URLEncoder.encode(account.displayName, Charsets.UTF_8.name())
                    )
                }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    outputStream.use { out -> out.write(body.toByteArray(Charsets.UTF_8)) }
                }
            }
            val code = connection.responseCode
            val text = CloudflareRoomApi.readResponseBody(connection, code)
            if (code in 200..299) {
                Result.success(text)
            } else {
                val message = runCatching {
                    (MiniJson.parse(text) as? Map<*, *>)?.get("error") as? String
                }.getOrNull() ?: "Server merespons kode $code."
                Result.failure(IllegalStateException(message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}
