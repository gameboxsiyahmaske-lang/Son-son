package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.model.BarberCatalog
import com.example.data.model.ServiceItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val badge: String) {
    ADMIN("Yönetici", "YÖNETİCİ PANELİ"),
    STAFF("Personel", "PERSONEL PANELİ"),
    CUSTOMER("Müşteri", "MÜŞTERİ HESABI")
}

@Keep
@IgnoreExtraProperties
data class UserProfileModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String? = null,
    val preferredHairStyle: String = "Fade",
    val preferredBeardStyle: String = "Ustura tıraşı",
    val favoriteStaffId: String? = null,
    val visitCount: Long = 0L,
    val loyaltyPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffModel(
    @DocumentId val id: String = "",
    val shopId: String = SHOP_ID,
    val name: String = "",
    val role: String = "Usta Berber",
    val workingHours: String = "09:00 - 23:00",
    val email: String? = null,
    val isOwnerAdmin: Boolean = false,
    val photoBase64: String? = null,
    val active: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val SHOP_ID = "raks_main"
    }
}

@Keep
@IgnoreExtraProperties
data class ServiceModel(
    @DocumentId val id: String = "",
    val shopId: String = StaffModel.SHOP_ID,
    val name: String = "",
    val subtitle: String = "",
    val durationMinutes: Long = 30L,
    val priceTl: Long = 0L,
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toServiceItem(): ServiceItem = ServiceItem(
        id = id,
        name = name,
        durationMinutes = durationMinutes.toInt().coerceIn(5, 240),
        subtitle = subtitle,
        priceTl = priceTl.toInt().coerceAtLeast(0),
        active = active,
        sortOrder = sortOrder.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class AppointmentModel(
    @DocumentId val id: String = "",
    val shopId: String = StaffModel.SHOP_ID,
    val userId: String = "",
    val customerName: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val priceTl: Long = 0L,
    val durationMinutes: Long = 30L,
    val hairStyle: String = "Fade",
    val beardStyle: String = "—",
    val staffId: String = "",
    val staffName: String = "",
    val dateIso: String = "",
    val timeSlot: String = "",
    val startEpochMillis: Long = 0L,
    val note: String? = null,
    val loyaltyPointsAwarded: Long = 0L,
    val loyaltyPointsSpent: Long = 0L,
    val loyaltyRewardUsed: Boolean = false,
    val loyaltyRewardTitle: String? = null,
    val customerPhone: String? = null,
    val bookingSource: String = SOURCE_APP,
    val createdByUid: String? = null,
    val status: String = STATUS_CONFIRMED,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val STATUS_CONFIRMED = "CONFIRMED"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_NO_SHOW = "NO_SHOW"
        const val STATUS_CANCELLED = "CANCELLED"
        const val SOURCE_APP = "APP"
        const val SOURCE_MANUAL = "MANUAL"
    }
}

@Keep
@IgnoreExtraProperties
data class BarberBlockModel(
    @DocumentId val id: String = "",
    val shopId: String = StaffModel.SHOP_ID,
    val staffId: String = "",
    val staffName: String = "",
    val dateIso: String = "",
    val timeSlot: String = "",
    val reason: String = "Mola",
    val isFullDay: Boolean = false,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopSettingsModel(
    @DocumentId val id: String = "",
    val shopId: String = StaffModel.SHOP_ID,
    val announcement: String = "",
    val shopOpen: Boolean = true,
    val shopAddress: String = BarberCatalog.SHOP_ADDRESS,
    val openTime: String = "09:00",
    val closeTime: String = "23:00",
    val workingDays: String = "Her Gün",
    val showPrices: Boolean = true,
    val loyaltyEnabled: Boolean = true,
    val loyaltyPointsPerVisit: Long = 10L,
    val loyaltyTargetPoints: Long = 50L,
    val loyaltyRewardTitle: String = "Ücretsiz Saç veya Cilt Bakımı",
    val loyaltyRewardNote: String = "Hedef puana ulaşınca randevu özetinde ödülünüzü kullanabilirsiniz.",
    val downloadPageUrl: String = "",
    val apkDownloadUrl: String = "",
    val iosDownloadUrl: String = "",
    val latestVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val updateNotes: String = "",
    val adminEmails: List<String> = listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com"),
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopReviewModel(
    @DocumentId val id: String = "",
    val shopId: String = StaffModel.SHOP_ID,
    val userId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val staffName: String? = null,
    val serviceName: String? = null,
    val redirectedToGoogle: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
