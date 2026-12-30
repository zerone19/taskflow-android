package com.taskflow.app.data.plan

import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.PlanStatus
import com.taskflow.app.data.model.Priority
import com.taskflow.app.data.model.ReminderType
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.RoomMessageKind
import com.taskflow.app.data.model.RoomSyncState
import com.taskflow.app.data.model.Subtask
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.PlanRepository
import com.taskflow.app.data.repository.SubtaskRepository
import com.taskflow.app.data.repository.TaskRepository

data class PlanTransferSection(
    val key: String,
    val name: String,
    val position: Int
)

data class PlanTransferSubtask(
    val title: String,
    val completed: Boolean
)

data class PlanTransferItem(
    val title: String,
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val completed: Boolean = false,
    val cancelled: Boolean = false,
    val isEvent: Boolean = false,
    val planDay: String? = null,
    val startAt: Long? = null,
    val endAt: Long? = null,
    val dueDay: String? = null,
    val dueDate: Long? = null,
    val reminderAt: Long? = null,
    val reminderType: ReminderType = ReminderType.NOTIFICATION,
    val tags: List<String> = emptyList(),
    val sectionKey: String? = null,
    val assignee: String? = null,
    val subtasks: List<PlanTransferSubtask> = emptyList()
)

data class PlanTransferRoomMessage(
    val senderAccountId: String,
    val senderName: String,
    val body: String,
    val kind: RoomMessageKind = RoomMessageKind.CHAT,
    val createdAt: Long = System.currentTimeMillis()
)

data class PlanBundle(
    val plan: Plan,
    val sections: List<PlanTransferSection>,
    val items: List<PlanTransferItem>,
    val roomMessages: List<PlanTransferRoomMessage> = emptyList()
)

object PlanTransferCodec {
    const val FORMAT = "taskflow-plan"
    const val VERSION = 1
    const val MAX_BYTES = 2 * 1024 * 1024
    private val ISO_DAY = Regex("""^\d{4}-\d{2}-\d{2}$""")

    fun buildBundle(
        plan: Plan,
        sections: List<PlanSection>,
        tasks: List<Task>,
        subtasksByTask: Map<Long, List<Subtask>>,
        roomMessages: List<RoomMessage> = emptyList()
    ): PlanBundle {
        val sortedSections = sections.sortedWith(compareBy({ it.position }, { it.id }))
        val keyById = sortedSections.mapIndexed { idx, s -> s.id to "s${idx + 1}" }.toMap()
        val transferSections = sortedSections.mapIndexed { idx, s ->
            PlanTransferSection(key = keyById.getValue(s.id), name = s.name, position = idx)
        }
        val transferItems = tasks.map { task ->
            PlanTransferItem(
                title = task.title,
                description = task.description,
                priority = task.priority,
                completed = task.completed,
                cancelled = task.cancelled,
                isEvent = task.isEvent,
                planDay = task.planDay,
                startAt = task.startAt,
                endAt = task.endAt,
                dueDay = task.dueDay,
                dueDate = task.dueDate,
                reminderAt = task.reminderAt,
                reminderType = task.reminderType,
                tags = task.tags,
                sectionKey = task.sectionId?.let { keyById[it] },
                assignee = task.assignee,
                subtasks = subtasksByTask[task.id].orEmpty().map {
                    PlanTransferSubtask(title = it.title, completed = it.completed)
                }
            )
        }
        val transferMessages = roomMessages.map { msg ->
            PlanTransferRoomMessage(
                senderAccountId = msg.senderAccountId,
                senderName = msg.senderName,
                body = msg.body,
                kind = msg.kind,
                createdAt = msg.createdAt
            )
        }
        return PlanBundle(
            plan = plan.copy(id = 0),
            sections = transferSections,
            items = transferItems,
            roomMessages = transferMessages
        )
    }

    fun encode(bundle: PlanBundle): String {
        val root = linkedMapOf<String, Any?>(
            "format" to FORMAT,
            "version" to VERSION,
            "plan" to linkedMapOf<String, Any?>(
                "name" to bundle.plan.name,
                "description" to bundle.plan.description,
                "kind" to bundle.plan.kind.name,
                "icon" to bundle.plan.icon,
                "colorHex" to bundle.plan.colorHex,
                "startDay" to bundle.plan.startDay,
                "targetDay" to bundle.plan.targetDay,
                "notes" to bundle.plan.notes,
                "status" to bundle.plan.status.name,
                "members" to bundle.plan.members,
                "roomCode" to bundle.plan.roomCode,
                "ownerAccountId" to bundle.plan.ownerAccountId
            ),
            "sections" to bundle.sections.map { s ->
                linkedMapOf<String, Any?>(
                    "key" to s.key,
                    "name" to s.name,
                    "position" to s.position
                )
            },
            "items" to bundle.items.map { item ->
                linkedMapOf<String, Any?>(
                    "title" to item.title,
                    "description" to item.description,
                    "priority" to item.priority.name,
                    "completed" to item.completed,
                    "cancelled" to item.cancelled,
                    "isEvent" to item.isEvent,
                    "planDay" to item.planDay,
                    "startAt" to item.startAt,
                    "endAt" to item.endAt,
                    "dueDay" to item.dueDay,
                    "dueDate" to item.dueDate,
                    "reminderAt" to item.reminderAt,
                    "reminderType" to item.reminderType.name,
                    "tags" to item.tags,
                    "sectionKey" to item.sectionKey,
                    "assignee" to item.assignee,
                    "subtasks" to item.subtasks.map { sub ->
                        linkedMapOf<String, Any?>(
                            "title" to sub.title,
                            "completed" to sub.completed
                        )
                    }
                )
            },
            "roomMessages" to bundle.roomMessages.map { msg ->
                linkedMapOf<String, Any?>(
                    "senderAccountId" to msg.senderAccountId,
                    "senderName" to msg.senderName,
                    "body" to msg.body,
                    "kind" to msg.kind.name,
                    "createdAt" to msg.createdAt
                )
            }
        )
        return MiniJson.stringify(root)
    }

    fun decode(raw: String): Result<PlanBundle> = runCatching {
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) {
            "Ukuran berkas terlalu besar (maksimal 2 MB)."
        }
        val root = MiniJson.parse(raw) as? Map<*, *>
            ?: error("Format berkas .taskflow tidak valid.")
        require(root["format"] == FORMAT) { "Berkas ini bukan berkas Plan TaskFlow." }
        val version = (root["version"] as? Number)?.toInt()
            ?: error("Versi berkas .taskflow tidak ditemukan.")
        require(version == VERSION) { "Versi berkas $version belum didukung aplikasi ini." }

        val planObj = root["plan"] as? Map<*, *>
            ?: error("Data Plan tidak ditemukan di dalam berkas.")
        val planName = (planObj["name"] as? String)?.trim().orEmpty()
        require(planName.isNotEmpty()) { "Nama Plan di berkas tidak boleh kosong." }

        val kind = (planObj["kind"] as? String)?.let { rawKind ->
            runCatching { PlanKind.valueOf(rawKind) }.getOrNull()
        } ?: PlanKind.PERSONAL
        val status = (planObj["status"] as? String)?.let { rawStatus ->
            runCatching { PlanStatus.valueOf(rawStatus) }.getOrNull()
        } ?: PlanStatus.ACTIVE
        val colorHex = (planObj["colorHex"] as? Number)?.toLong() ?: 0xFF6735E8L
        val icon = (planObj["icon"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "flag"
        val startDay = parseOptionalDay(planObj["startDay"])
        val targetDay = parseOptionalDay(planObj["targetDay"])
        val members = parseStringList(planObj["members"]).distinctBy { it.lowercase() }
        val roomCode = (planObj["roomCode"] as? String)?.trim()?.takeIf(AccountIds::isValid)
        val ownerAccountId = (planObj["ownerAccountId"] as? String)?.trim()?.takeIf(AccountIds::isValid)

        val plan = Plan(
            name = planName,
            description = (planObj["description"] as? String)?.trim().orEmpty(),
            kind = kind,
            icon = icon,
            colorHex = colorHex,
            startDay = startDay,
            targetDay = targetDay,
            notes = (planObj["notes"] as? String).orEmpty(),
            status = status,
            members = members,
            roomCode = roomCode,
            ownerAccountId = ownerAccountId
        )

        val rawSections = root["sections"] as? List<*> ?: emptyList<Any?>()
        val sections = rawSections.mapIndexedNotNull { idx, entry ->
            val obj = entry as? Map<*, *> ?: return@mapIndexedNotNull null
            val name = (obj["name"] as? String)?.trim().orEmpty()
            if (name.isEmpty()) return@mapIndexedNotNull null
            val key = (obj["key"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "s${idx + 1}"
            val pos = (obj["position"] as? Number)?.toInt() ?: idx
            PlanTransferSection(key = key, name = name, position = pos)
        }.distinctBy { it.key }
        val validKeys = sections.map { it.key }.toSet()

        val rawItems = root["items"] as? List<*> ?: emptyList<Any?>()
        val items = rawItems.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val title = (obj["title"] as? String)?.trim().orEmpty()
            if (title.isEmpty()) return@mapNotNull null
            val priority = (obj["priority"] as? String)?.let { p ->
                runCatching { Priority.valueOf(p) }.getOrNull()
            } ?: Priority.MEDIUM
            val startAt = (obj["startAt"] as? Number)?.toLong()
            val endAt = (obj["endAt"] as? Number)?.toLong()
            val hasValidRange = startAt != null && endAt != null && endAt > startAt
            val planDay = if (hasValidRange) null else parseOptionalDay(obj["planDay"])
            val dueDay = parseOptionalDay(obj["dueDay"])
            val dueDate = (obj["dueDate"] as? Number)?.toLong()
            val sectionKey = (obj["sectionKey"] as? String)?.trim()?.takeIf { it in validKeys }
            val assignee = (obj["assignee"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            val rawSubs = obj["subtasks"] as? List<*> ?: emptyList<Any?>()
            val subtasks = rawSubs.mapNotNull { subEntry ->
                val subObj = subEntry as? Map<*, *> ?: return@mapNotNull null
                val subTitle = (subObj["title"] as? String)?.trim().orEmpty()
                if (subTitle.isEmpty()) return@mapNotNull null
                PlanTransferSubtask(
                    title = subTitle,
                    completed = subObj["completed"] as? Boolean ?: false
                )
            }
            PlanTransferItem(
                title = title,
                description = (obj["description"] as? String).orEmpty(),
                priority = priority,
                completed = obj["completed"] as? Boolean ?: false,
                cancelled = obj["cancelled"] as? Boolean ?: false,
                isEvent = obj["isEvent"] as? Boolean ?: false,
                planDay = planDay,
                startAt = if (hasValidRange) startAt else null,
                endAt = if (hasValidRange) endAt else null,
                dueDay = dueDay,
                dueDate = dueDate,
                reminderAt = (obj["reminderAt"] as? Number)?.toLong(),
                reminderType = ReminderType.entries.find { it.name == (obj["reminderType"] as? String) } ?: ReminderType.NOTIFICATION,
                tags = parseStringList(obj["tags"]).distinctBy { it.lowercase() },
                sectionKey = sectionKey,
                assignee = assignee,
                subtasks = subtasks
            )
        }

        val rawMessages = root["roomMessages"] as? List<*> ?: emptyList<Any?>()
        val roomMessages = rawMessages.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val body = (obj["body"] as? String)?.trim().orEmpty()
            if (body.isEmpty()) return@mapNotNull null
            val senderId = (obj["senderAccountId"] as? String)?.trim().orEmpty()
            val senderName = (obj["senderName"] as? String)?.trim().orEmpty().ifEmpty { "Anggota" }
            val msgKind = (obj["kind"] as? String)?.let { k ->
                runCatching { RoomMessageKind.valueOf(k) }.getOrNull()
            } ?: RoomMessageKind.CHAT
            val createdAt = (obj["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            PlanTransferRoomMessage(
                senderAccountId = senderId,
                senderName = senderName,
                body = body,
                kind = msgKind,
                createdAt = createdAt
            )
        }

        PlanBundle(plan = plan, sections = sections, items = items, roomMessages = roomMessages)
    }

    suspend fun importBundle(
        bundle: PlanBundle,
        planRepository: PlanRepository,
        taskRepository: TaskRepository,
        subtaskRepository: SubtaskRepository
    ): Long {
        val now = System.currentTimeMillis()
        val planId = planRepository.insertPlan(
            bundle.plan.copy(id = 0, createdAt = now, updatedAt = now)
        )
        val sectionIdByKey = mutableMapOf<String, Long>()
        bundle.sections.sortedBy { it.position }.forEachIndexed { idx, section ->
            val sectionId = planRepository.insertSection(
                PlanSection(planId = planId, name = section.name, position = idx)
            )
            sectionIdByKey[section.key] = sectionId
        }
        for (item in bundle.items) {
            val taskId = taskRepository.insertTask(
                Task(
                    title = item.title,
                    description = item.description,
                    priority = item.priority,
                    completed = item.completed,
                    cancelled = item.cancelled,
                    isEvent = item.isEvent,
                    planDay = item.planDay,
                    startAt = item.startAt,
                    endAt = item.endAt,
                    dueDay = item.dueDay,
                    dueDate = item.dueDate,
                    reminderAt = item.reminderAt,
                    reminderType = item.reminderType,
                    tags = item.tags,
                    planId = planId,
                    sectionId = item.sectionKey?.let { sectionIdByKey[it] },
                    assignee = item.assignee,
                    createdAt = now,
                    updatedAt = now
                )
            )
            for (sub in item.subtasks) {
                subtaskRepository.insertSubtask(
                    Subtask(taskId = taskId, title = sub.title, completed = sub.completed)
                )
            }
        }
        for (msg in bundle.roomMessages) {
            planRepository.insertRoomMessage(
                RoomMessage(
                    planId = planId,
                    senderAccountId = msg.senderAccountId,
                    senderName = msg.senderName,
                    body = msg.body,
                    kind = msg.kind,
                    syncState = RoomSyncState.LOCAL_ONLY,
                    createdAt = msg.createdAt
                )
            )
        }
        return planId
    }

    private fun parseOptionalDay(value: Any?): String? {
        val text = (value as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return text.takeIf { ISO_DAY.matches(it) }
    }

    private fun parseStringList(value: Any?): List<String> {
        val list = value as? List<*> ?: return emptyList()
        return list.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
    }
}

/**
 * Minimal pure-Kotlin RFC-8259 JSON encoder/decoder so .taskflow files
 * stay dependency-free and unit-testable on the JVM without Android stubs.
 */
internal object MiniJson {
    fun stringify(value: Any?): String = buildString { writeValue(this, value) }

    private fun writeValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(value)
            is Number -> sb.append(value)
            is String -> writeString(sb, value)
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeString(sb, k.toString())
                    sb.append(':')
                    writeValue(sb, v)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (item in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeValue(sb, item)
                }
                sb.append(']')
            }
            else -> writeString(sb, value.toString())
        }
    }

    private fun writeString(sb: StringBuilder, text: String) {
        sb.append('"')
        for (ch in text) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u%04x".format(ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
    }

    fun parse(input: String): Any? {
        val parser = Parser(input)
        val result = parser.readValue(0)
        parser.skipWhitespace()
        require(parser.atEnd()) { "Karakter tambahan tidak valid pada berkas JSON." }
        return result
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun atEnd(): Boolean = pos >= s.length

        fun skipWhitespace() {
            while (pos < s.length && s[pos] in " \t\r\n") pos++
        }

        fun readValue(depth: Int): Any? {
            require(depth <= 32) { "Struktur JSON terlalu dalam." }
            skipWhitespace()
            require(!atEnd()) { "Berkas JSON terpotong." }
            return when (s[pos]) {
                '{' -> readObject(depth + 1)
                '[' -> readArray(depth + 1)
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                '-', in '0'..'9' -> readNumber()
                else -> error("Token JSON tidak dikenali pada posisi $pos.")
            }
        }

        private fun readObject(depth: Int): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < s.length && s[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                require(pos < s.length && s[pos] == '"') { "Kunci objek JSON harus berupa string." }
                val key = readString()
                skipWhitespace()
                require(pos < s.length && s[pos] == ':') { "Diharapkan ':' setelah kunci JSON." }
                pos++
                map[key] = readValue(depth)
                skipWhitespace()
                require(pos < s.length) { "Objek JSON tidak tertutup." }
                when (s[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Diharapkan ',' atau '}' pada objek JSON.")
                }
            }
        }

        private fun readArray(depth: Int): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < s.length && s[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(readValue(depth))
                skipWhitespace()
                require(pos < s.length) { "Array JSON tidak tertutup." }
                when (s[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Diharapkan ',' atau ']' pada array JSON.")
                }
            }
        }

        private fun readString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < s.length) {
                val ch = s[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(pos < s.length) { "Escape string terpotong." }
                        when (val esc = s[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                require(pos + 4 <= s.length) { "Escape unicode terpotong." }
                                val code = s.substring(pos, pos + 4).toInt(16)
                                pos += 4
                                sb.append(code.toChar())
                            }
                            else -> error("Escape karakter '\\$esc' tidak valid.")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("String JSON tidak tertutup.")
        }

        private fun readLiteral(expected: String, value: Any?): Any? {
            require(s.startsWith(expected, pos)) { "Literal JSON tidak valid." }
            pos += expected.length
            return value
        }

        private fun readNumber(): Number {
            val start = pos
            if (s[pos] == '-') pos++
            while (pos < s.length && s[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < s.length && s[pos] == '.') {
                isFloat = true
                pos++
                while (pos < s.length && s[pos] in '0'..'9') pos++
            }
            if (pos < s.length && (s[pos] == 'e' || s[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < s.length && (s[pos] == '+' || s[pos] == '-')) pos++
                while (pos < s.length && s[pos] in '0'..'9') pos++
            }
            val token = s.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }
    }
}
