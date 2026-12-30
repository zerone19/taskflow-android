package com.taskflow.app.data.model

enum class PlanKind(val label: String) {
    PERSONAL("Personal"),
    COLLABORATION("Kolaborasi")
}

enum class PlanStatus(val label: String) {
    ACTIVE("Aktif"),
    PAUSED("Dijeda"),
    COMPLETED("Selesai"),
    ARCHIVED("Diarsipkan")
}

data class Plan(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val kind: PlanKind = PlanKind.PERSONAL,
    val icon: String = "flag",
    val colorHex: Long = 0xFF6735E8L,
    val startDay: String? = null,
    val targetDay: String? = null,
    val notes: String = "",
    val status: PlanStatus = PlanStatus.ACTIVE,
    val members: List<String> = emptyList(),
    val roomCode: String? = null,
    val ownerAccountId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class PlanSection(
    val id: Long = 0,
    val planId: Long,
    val name: String,
    val position: Int = 0
)
