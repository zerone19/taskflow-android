package com.taskflow.app.ui.planner

internal val categoryGroups = linkedMapOf(
    "Pendidikan" to listOf("Mata Kuliah", "Tugas Kuliah", "Ujian", "Praktikum", "Belajar"),
    "Pekerjaan" to listOf("Kerjaan", "Rapat", "Proyek", "Freelance", "Wawancara"),
    "Agenda & sosial" to listOf("Event", "Organisasi", "Keluarga", "Komunitas", "Perjalanan"),
    "Keseharian" to listOf("Kesehatan", "Olahraga", "Keuangan", "Belanja", "Hobi")
)

internal fun parseTags(input: String): List<String> =
    input.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }

internal fun List<String>.hasTag(tag: String) = any { it.equals(tag, ignoreCase = true) }

internal fun List<String>.toggleTag(tag: String): String =
    (if (hasTag(tag)) filterNot { it.equals(tag, ignoreCase = true) } else this + tag)
        .joinToString(", ")
