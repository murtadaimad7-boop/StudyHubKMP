package com.studyhub.kmp

data class StudySubject(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val entryHtml: String,
    val videoCount: Int
)

object StudyCatalog {
    const val APP_TITLE_AR = "الموسوعة الدراسية الشاملة"
    const val ENTRY_HTML = "index.html"

    val subjects: List<StudySubject> = listOf(
        StudySubject("iot", "إنترنت الأشياء", "Internet of Things (IoT)", "iot/index.html", 0),
        StudySubject("os", "أنظمة التشغيل", "Operating Systems (OS)", "os/index.html", 11),
        StudySubject("dip", "معالجة الصور الرقمية", "Digital Image Processing", "dip/index.html", 7),
        StudySubject("cyber", "الأمن السيبراني", "Cybersecurity", "cyber/index.html", 5)
    )

    fun totalVideos(): Int = subjects.sumOf { it.videoCount }

    fun normalizeAssetPath(rawPath: String): String {
        return rawPath
            .removePrefix("file:///android_asset/")
            .removePrefix("/")
            .trim()
    }
}
