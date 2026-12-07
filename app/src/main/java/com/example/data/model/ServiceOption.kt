package com.example.data.model

data class ServiceItem(
    val id: String,
    val name: String,
    val durationMinutes: Int,
    val subtitle: String,
    val priceTl: Int = 0,
    val active: Boolean = true,
    val sortOrder: Int = 0
)

enum class ReminderOption(val minutesBefore: Int?, val label: String) {
    NONE(null, "Hatırlatıcı Yok"),
    MIN_30(30, "30 dk önce"),
    HOUR_1(60, "1 saat önce"),
    HOUR_2(120, "2 saat önce");

    companion object {
        fun fromMinutes(minutes: Int?): ReminderOption =
            entries.firstOrNull { it.minutesBefore == minutes } ?: NONE
    }
}

object BarberCatalog {
    val services = listOf(
        ServiceItem(
            id = "haircut",
            name = "Saç Kesimi",
            durationMinutes = 30,
            subtitle = "Yıkama & fön dahil klasik veya modern kesim",
            priceTl = 300,
            active = true,
            sortOrder = 1
        ),
        ServiceItem(
            id = "beard_cut",
            name = "Sakal Kesimi",
            durationMinutes = 20,
            subtitle = "Şekillendirme, sıcak havlu & ustura",
            priceTl = 180,
            active = true,
            sortOrder = 2
        ),
        ServiceItem(
            id = "hair_beard",
            name = "Saç Sakal Kesimi",
            durationMinutes = 45,
            subtitle = "Saç kesimi, sakal tasarımı ve bakım",
            priceTl = 450,
            active = true,
            sortOrder = 3
        ),
        ServiceItem(
            id = "skin_care",
            name = "Cilt Bakımı",
            durationMinutes = 25,
            subtitle = "Maske, buhar ve yüz bakımı",
            priceTl = 250,
            active = true,
            sortOrder = 4
        ),
        ServiceItem(
            id = "kids_cut",
            name = "Çocuk Tıraşı",
            durationMinutes = 25,
            subtitle = "Özenli çocuk saç kesimi",
            priceTl = 220,
            active = true,
            sortOrder = 5
        )
    )

    val timeSlots = listOf(
        "07:00", "07:30", "08:00", "08:30",
        "09:00", "09:30", "10:00", "10:30",
        "11:00", "11:30", "12:00", "12:30",
        "13:00", "13:30", "14:00", "14:30",
        "15:00", "15:30", "16:00", "16:30",
        "17:00", "17:30", "18:00", "18:30",
        "19:00", "19:30", "20:00", "20:30",
        "21:00", "21:30", "22:00", "22:30",
        "23:00", "23:30"
    )

    const val SHOP_NAME = "Raks Berber"
    const val SHOP_ADDRESS = "Merkez Mah. Atatürk Cad. No: 24"
    const val SHOP_HOURS = "Her gün 09:00 – 23:00"
    const val SHOP_PHONE = "+90 545 732 37 00"
    const val SHOP_PHONE_RAW = "+905457323700"
    const val SHOP_WHATSAPP_DIGITS = "905457323700"
    const val GOOGLE_REVIEW_URL = "https://share.google/rGoFyVa5z8Xfqah2l"
    const val WEB_APP_URL = "https://son-son.raksberber.workers.dev"
    const val PRIVACY_POLICY_URL = "https://son-son.raksberber.workers.dev/privacy.html"
    const val ACCOUNT_DELETION_URL = "https://son-son.raksberber.workers.dev/privacy.html#account-deletion"
    const val VERSION_MANIFEST_URL = "https://son-son.raksberber.workers.dev/version.json"
    const val APK_DOWNLOAD_URL = "https://son-son.raksberber.workers.dev/raks-berber.apk"
    const val IOS_PWA_URL = "https://son-son.raksberber.workers.dev?ios=1"

    fun playStoreUrl(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"

    fun resolveDirectApkUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return APK_DOWNLOAD_URL
        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val clean = withScheme.trimEnd('/')
        return if (
            clean.contains("github.com/gameboxsiyahmaske-lang/Son-kontrol-", ignoreCase = true) ||
            clean.endsWith("/releases/latest") ||
            clean.endsWith("/releases")
        ) {
            APK_DOWNLOAD_URL
        } else {
            withScheme
        }
    }
}
