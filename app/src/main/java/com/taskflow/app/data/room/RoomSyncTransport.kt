package com.taskflow.app.data.room

import com.taskflow.app.data.model.LocalAccount
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.RoomSyncState
import com.taskflow.app.data.repository.PlanRepository

data class RoomPullResult(
    val messages: List<RoomMessage>,
    val members: List<String>
)

/**
 * Abstraction for Room Plan online communication.
 * Implemented locally by [LocalRoomSyncTransport] and over HTTPS D1 by [CloudflareRoomSyncTransport].
 */
interface RoomSyncTransport {
    val isCloudConnected: Boolean
    val statusLabel: String
    suspend fun checkHealth(): Result<Unit>
    suspend fun ensureRoomCreated(plan: Plan, account: LocalAccount, online: Boolean): Boolean
    suspend fun joinRoomByInviteId(inviteId: String, account: LocalAccount, online: Boolean): Result<Plan?>
    suspend fun inviteMember(
        roomCode: String,
        inviteId: String,
        memberName: String,
        account: LocalAccount,
        online: Boolean
    ): Boolean
    suspend fun publishMessage(
        roomCode: String,
        message: RoomMessage,
        account: LocalAccount,
        online: Boolean
    ): RoomSyncState
    suspend fun fetchNewMessages(
        roomCode: String,
        planId: Long,
        since: Long,
        account: LocalAccount,
        online: Boolean
    ): Result<RoomPullResult>
}

class LocalRoomSyncTransport(
    private val planRepository: PlanRepository
) : RoomSyncTransport {
    override val isCloudConnected: Boolean = false
    override val statusLabel: String = "Mode lokal"

    override suspend fun checkHealth(): Result<Unit> =
        Result.failure(IllegalStateException("Layanan sinkronisasi belum tersedia."))

    override suspend fun ensureRoomCreated(plan: Plan, account: LocalAccount, online: Boolean): Boolean = false

    override suspend fun joinRoomByInviteId(
        inviteId: String,
        account: LocalAccount,
        online: Boolean
    ): Result<Plan?> = Result.success(planRepository.getPlanByRoomCode(inviteId))

    override suspend fun inviteMember(
        roomCode: String,
        inviteId: String,
        memberName: String,
        account: LocalAccount,
        online: Boolean
    ): Boolean = false

    override suspend fun publishMessage(
        roomCode: String,
        message: RoomMessage,
        account: LocalAccount,
        online: Boolean
    ): RoomSyncState = if (online) RoomSyncState.PENDING_SYNC else RoomSyncState.LOCAL_ONLY

    override suspend fun fetchNewMessages(
        roomCode: String,
        planId: Long,
        since: Long,
        account: LocalAccount,
        online: Boolean
    ): Result<RoomPullResult> = Result.success(RoomPullResult(emptyList(), emptyList()))
}
