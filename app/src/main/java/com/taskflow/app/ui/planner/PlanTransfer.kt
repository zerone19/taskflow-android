package com.taskflow.app.ui.planner

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.plan.PlanBundle
import com.taskflow.app.data.plan.PlanTransferCodec
import com.taskflow.app.data.repository.SubtaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

internal object PlanTransfer {
    fun fileName(planName: String): String {
        val clean = planName.trim().replace(Regex("""[^A-Za-z0-9._-]+"""), "_").trim('_')
        val base = clean.ifEmpty { "Plan_TaskFlow" }.take(48)
        return "$base.taskflow"
    }

    suspend fun exportToJson(
        plan: Plan,
        sections: List<PlanSection>,
        tasks: List<Task>,
        subtaskRepository: SubtaskRepository,
        roomMessages: List<RoomMessage> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        val planTasks = tasks.filter { it.planId == plan.id }
        val subtasks = planTasks.associate { task ->
            task.id to subtaskRepository.getSubtasksForTask(task.id).first()
        }
        val bundle = PlanTransferCodec.buildBundle(plan, sections, planTasks, subtasks, roomMessages)
        PlanTransferCodec.encode(bundle)
    }

    suspend fun sharePlanFile(
        context: Context,
        plan: Plan,
        sections: List<PlanSection>,
        tasks: List<Task>,
        subtaskRepository: SubtaskRepository,
        roomMessages: List<RoomMessage> = emptyList()
    ): Intent {
        val json = exportToJson(plan, sections, tasks, subtaskRepository, roomMessages)
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared_plans").apply { mkdirs() }
            val file = File(dir, fileName(plan.name))
            file.writeText(json, Charsets.UTF_8)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Plan TaskFlow · ${plan.name}")
            putExtra(Intent.EXTRA_TEXT, "Salinan Plan '${plan.name}' (${plan.kind.label}). Impor lewat tab Plan di TaskFlow.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Bagikan ${plan.name}")
    }

    suspend fun writeToUri(context: Context, uri: Uri, json: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Tidak dapat menulis ke lokasi berkas.")
            }
        }

    suspend fun readBundleFromUri(context: Context, uri: Uri): Result<PlanBundle> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read <= 0) break
                        total += read
                        require(total <= PlanTransferCodec.MAX_BYTES) {
                            "Ukuran berkas melebihi batas 2 MB."
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: error("Gagal membaca berkas yang dipilih.")
                PlanTransferCodec.decode(bytes.toString(Charsets.UTF_8)).getOrThrow()
            }
        }
}
