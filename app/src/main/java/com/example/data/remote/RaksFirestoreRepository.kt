package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.local.ReminderConfigDao
import com.example.data.local.ReminderConfigEntity
import com.example.data.model.BarberCatalog
import com.example.reminder.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

class RecentLoginRequiredException :
    Exception("Hesap silme işlemi için son giriş doğrulaması gerekiyor.")

class RaksFirestoreRepository(
    private val db: FirebaseFirestore,
    private val reminderDao: ReminderConfigDao,
    private val appContext: Context
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısınız.")
    }

    fun isCurrentUserAdmin(shopSettings: ShopSettingsModel? = null): Boolean {
        val user = auth.currentUser ?: return false
        val email = user.email.orEmpty().trim().lowercase()
        if (email.isBlank()) return false
        val adminList = shopSettings?.adminEmails
            ?.map { it.trim().lowercase() }
            ?.filter { it.isNotEmpty() }
        if (adminList.isNullOrEmpty()) {
            return email == "gameboxsiyahmaske@gmail.com" || email == "sinasitokerr.is@gmail.com"
        }
        return adminList.contains(email)
    }

    fun isCurrentUserStaff(staffList: List<StaffModel>): Boolean {
        val user = auth.currentUser ?: return false
        val email = user.email.orEmpty().trim().lowercase()
        if (email.isBlank()) return false
        return staffList.any { it.email?.trim()?.lowercase() == email }
    }

    fun determineUserRole(shopSettings: ShopSettingsModel?, staffList: List<StaffModel>): UserRole {
        return when {
            isCurrentUserAdmin(shopSettings) -> UserRole.ADMIN
            isCurrentUserStaff(staffList) -> UserRole.STAFF
            else -> UserRole.CUSTOMER
        }
    }

    fun observeReminders(): Flow<Map<String, Int>> =
        reminderDao.observeAll().map { list ->
            list.associate { it.appointmentId to it.minutesBefore }
        }

    suspend fun setReminderConfig(appointmentId: String, minutesBefore: Int?) {
        if (minutesBefore == null) {
            reminderDao.deleteByAppointmentId(appointmentId)
        } else {
            reminderDao.upsert(ReminderConfigEntity(appointmentId, minutesBefore))
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfileModel?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfileModel::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeStaff(): Flow<List<StaffModel>> = flow {
        val uid = requireUserId()
        val path = "staff"
        emitAll(
            db.collection(path)
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppointments(): Flow<List<AppointmentModel>> = flow {
        val uid = requireUserId()
        val path = "appointments"
        emitAll(
            db.collection(path)
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppointmentModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.startEpochMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBarberBlocks(): Flow<List<BarberBlockModel>> = flow {
        val uid = requireUserId()
        val path = "barber_blocks"
        emitAll(
            db.collection(path)
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BarberBlockModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeShopSettings(): Flow<ShopSettingsModel?> = flow {
        val uid = requireUserId()
        val path = "shop_settings/${StaffModel.SHOP_ID}"
        emitAll(
            db.collection("shop_settings").document(StaffModel.SHOP_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ShopSettingsModel::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeServices(): Flow<List<ServiceModel>> = flow {
        val uid = requireUserId()
        val path = "services"
        emitAll(
            db.collection(path)
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileInitialized(defaultFullName: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to defaultFullName.trim().take(80),
                    "preferredHairStyle" to "Fade",
                    "preferredBeardStyle" to "Ustura tıraşı",
                    "visitCount" to 0L,
                    "loyaltyPoints" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureDefaultServicesSeeded(): Result<Unit> {
        val path = "services"
        return try {
            val uid = requireUserId()
            val existing = db.collection(path)
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .limit(1)
                .get()
                .await()
            if (existing.isEmpty) {
                val batch = db.batch()
                BarberCatalog.services.forEachIndexed { idx, item ->
                    val ref = db.collection(path).document(item.id)
                    batch.set(
                        ref,
                        mapOf(
                            "shopId" to StaffModel.SHOP_ID,
                            "name" to item.name,
                            "subtitle" to item.subtitle,
                            "durationMinutes" to item.durationMinutes.toLong(),
                            "priceTl" to item.priceTl.toLong(),
                            "active" to true,
                            "sortOrder" to (idx + 1).toLong(),
                            "createdByUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureDefaultStaffSeeded(): Result<Unit> {
        val path = "staff"
        return try {
            val uid = requireUserId()
            val existing = db.collection(path)
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .limit(1)
                .get()
                .await()
            if (existing.isEmpty) {
                val batch = db.batch()
                val recepRef = db.collection(path).document("recep_usta")
                val personel2Ref = db.collection(path).document("personel_2")
                batch.set(
                    recepRef,
                    mapOf(
                        "shopId" to StaffModel.SHOP_ID,
                        "name" to "Recep Usta (Yönetici)",
                        "role" to "Kurucu Usta Berber",
                        "workingHours" to "09:00 - 23:00",
                        "email" to "gameboxsiyahmaske@gmail.com",
                        "isOwnerAdmin" to true,
                        "active" to true,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    personel2Ref,
                    mapOf(
                        "shopId" to StaffModel.SHOP_ID,
                        "name" to "Personel 2",
                        "role" to "Fade & Sakal Uzmanı",
                        "workingHours" to "10:00 - 22:00",
                        "email" to "personel@raksberber.com",
                        "isOwnerAdmin" to false,
                        "active" to true,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureAdminStaffRecordIfMissing(defaultName: String, email: String): Result<Unit> {
        val path = "staff"
        return try {
            val uid = requireUserId()
            val cleanEmail = email.trim().lowercase()
            if (cleanEmail.isBlank()) return Result.success(Unit)
            val snap = db.collection(path)
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .get()
                .await()
            val existingStaff = snap.toObjects(StaffModel::class.java)
            val alreadyExists = existingStaff.any { it.email?.trim()?.lowercase() == cleanEmail }
            if (!alreadyExists) {
                val cleanName = defaultName.trim().ifEmpty { "Yönetici Usta" }.take(60)
                val safeSlug = cleanEmail.replace(Regex("[^a-z0-9]"), "_").take(36)
                val docId = "adm_$safeSlug"
                db.collection(path).document(docId)
                    .set(
                        mapOf(
                            "shopId" to StaffModel.SHOP_ID,
                            "name" to cleanName,
                            "role" to "Kurucu Usta · Yönetici",
                            "workingHours" to "09:00 - 23:00",
                            "email" to cleanEmail,
                            "isOwnerAdmin" to true,
                            "active" to true,
                            "createdByUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfileInfo(fullName: String, phone: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid"
        return try {
            val cleanName = fullName.trim().take(80)
            require(cleanName.length >= 3 && cleanName.split(Regex("\\s+")).size >= 2) {
                "Lütfen hem adınızı hem soyadınızı yazın (ör. Ahmet Yılmaz)."
            }
            val cleanPhone = phone.trim().take(30).ifEmpty { null }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "phone" to (cleanPhone ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "phone" to cleanPhone,
                    "preferredHairStyle" to "Fade",
                    "preferredBeardStyle" to "Ustura tıraşı",
                    "visitCount" to 0L,
                    "loyaltyPoints" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFavoriteStaff(staffId: String?): Result<Unit> {
        val path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (staffId.isNullOrBlank()) {
                updates["favoriteStaffId"] = FieldValue.delete()
            } else {
                updates["favoriteStaffId"] = staffId.trim().take(128)
            }
            userRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bookAppointmentTransactional(
        appointment: AppointmentModel,
        phone: String,
        redeemLoyaltyReward: Boolean = false
    ): Result<AppointmentModel> {
        var path = "appointments"
        return try {
            val uid = requireUserId()
            val trimmedName = appointment.customerName.trim()
            require(trimmedName.length in 3..80) { "Lütfen geçerli bir Ad Soyad yazın (en az 3 karakter)." }
            require(trimmedName.split(Regex("\\s+")).size >= 2) {
                "Lütfen hem adınızı hem soyadınızı yazın (ör. Ahmet Yılmaz)."
            }
            require(appointment.startEpochMillis > System.currentTimeMillis()) {
                "Geçmiş bir saat için randevu alınamaz."
            }

            val lockId = "${appointment.staffId}_${appointment.dateIso}_${appointment.timeSlot.replace(":", "")}"
            val lockRef = db.collection("slot_locks").document(lockId)
            val blockId = "blk_$lockId"
            val blockRef = db.collection("barber_blocks").document(blockId)
            val apptRef = db.collection("appointments").document()
            val userRef = db.collection("users").document(uid)
            val settingsRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
            path = apptRef.path

            var finalPointsAwarded = 0L
            var finalPointsSpent = 0L
            var finalRewardUsed = false
            var finalRewardTitle: String? = null

            db.runTransaction { tx ->
                // Firestore requires all reads to be executed before all writes
                val blockSnap = tx.get(blockRef)
                val lockSnap = tx.get(lockRef)
                val userSnap = tx.get(userRef)
                val settingsSnap = tx.get(settingsRef)

                if (blockSnap.exists()) {
                    throw IllegalStateException("Bu saat berber tarafından mola/kapalı olarak işaretlenmiş.")
                }

                val lockStatus = lockSnap.getString("status")
                if (lockSnap.exists() && lockStatus == AppointmentModel.STATUS_CONFIRMED) {
                    val existingName = lockSnap.getString("customerName") ?: "başka bir müşteri"
                    throw IllegalStateException("Bu saat az önce $existingName tarafından alındı.")
                }

                val loyaltyEnabled = if (settingsSnap.exists() && settingsSnap.contains("loyaltyEnabled")) {
                    settingsSnap.getBoolean("loyaltyEnabled") ?: true
                } else {
                    true
                }
                val pointsPerVisit = ((settingsSnap.get("loyaltyPointsPerVisit") as? Number)?.toLong() ?: 10L)
                    .coerceIn(1L, 1000L)
                val targetPoints = ((settingsSnap.get("loyaltyTargetPoints") as? Number)?.toLong() ?: 50L)
                    .coerceIn(1L, 10000L)
                val rewardTitle = settingsSnap.getString("loyaltyRewardTitle")?.trim()?.take(100)
                    ?.ifEmpty { "Sadakat Ödülü" } ?: "Ücretsiz Saç veya Cilt Bakımı"

                val currentPoints = ((userSnap.get("loyaltyPoints") as? Number)?.toLong() ?: 0L)
                    .coerceAtLeast(0L)

                val nextPoints: Long
                if (!loyaltyEnabled) {
                    finalPointsAwarded = 0L
                    finalPointsSpent = 0L
                    finalRewardUsed = false
                    finalRewardTitle = null
                    nextPoints = currentPoints
                } else if (redeemLoyaltyReward && currentPoints >= targetPoints) {
                    finalPointsAwarded = 0L
                    finalPointsSpent = targetPoints
                    finalRewardUsed = true
                    finalRewardTitle = rewardTitle
                    nextPoints = (currentPoints - targetPoints).coerceAtLeast(0L)
                } else {
                    finalPointsAwarded = pointsPerVisit
                    finalPointsSpent = 0L
                    finalRewardUsed = false
                    finalRewardTitle = null
                    nextPoints = (currentPoints + pointsPerVisit).coerceAtMost(1_000_000L)
                }

                val apptPayload = mapOf(
                    "shopId" to StaffModel.SHOP_ID,
                    "userId" to uid,
                    "customerName" to trimmedName,
                    "serviceId" to appointment.serviceId,
                    "serviceName" to appointment.serviceName,
                    "priceTl" to appointment.priceTl,
                    "durationMinutes" to appointment.durationMinutes,
                    "hairStyle" to appointment.hairStyle,
                    "beardStyle" to appointment.beardStyle,
                    "staffId" to appointment.staffId,
                    "staffName" to appointment.staffName,
                    "dateIso" to appointment.dateIso,
                    "timeSlot" to appointment.timeSlot,
                    "startEpochMillis" to appointment.startEpochMillis,
                    "note" to appointment.note?.trim()?.take(250)?.ifEmpty { null },
                    "loyaltyPointsAwarded" to finalPointsAwarded,
                    "loyaltyPointsSpent" to finalPointsSpent,
                    "loyaltyRewardUsed" to finalRewardUsed,
                    "loyaltyRewardTitle" to finalRewardTitle,
                    "bookingSource" to AppointmentModel.SOURCE_APP,
                    "createdByUid" to uid,
                    "status" to AppointmentModel.STATUS_CONFIRMED,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                tx.set(apptRef, apptPayload)

                if (lockSnap.exists()) {
                    tx.update(
                        lockRef,
                        mapOf(
                            "userId" to uid,
                            "appointmentId" to apptRef.id,
                            "customerName" to trimmedName,
                            "status" to AppointmentModel.STATUS_CONFIRMED,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        lockRef,
                        mapOf(
                            "shopId" to StaffModel.SHOP_ID,
                            "userId" to uid,
                            "appointmentId" to apptRef.id,
                            "customerName" to trimmedName,
                            "staffId" to appointment.staffId,
                            "dateIso" to appointment.dateIso,
                            "timeSlot" to appointment.timeSlot,
                            "status" to AppointmentModel.STATUS_CONFIRMED,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Update private user profile & increment visit count + loyalty points (if active)
                val cleanPhone = phone.trim().take(30).ifEmpty { null }
                if (userSnap.exists()) {
                    val userUpdate = mutableMapOf<String, Any>(
                        "fullName" to trimmedName,
                        "preferredHairStyle" to appointment.hairStyle,
                        "preferredBeardStyle" to if (appointment.beardStyle == "—") "Ustura tıraşı" else appointment.beardStyle,
                        "favoriteStaffId" to appointment.staffId,
                        "visitCount" to FieldValue.increment(1L),
                        "loyaltyPoints" to nextPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (cleanPhone != null) userUpdate["phone"] = cleanPhone
                    tx.update(userRef, userUpdate)
                } else {
                    val userCreate = mapOf(
                        "userId" to uid,
                        "fullName" to trimmedName,
                        "phone" to cleanPhone,
                        "preferredHairStyle" to appointment.hairStyle,
                        "preferredBeardStyle" to if (appointment.beardStyle == "—") "Ustura tıraşı" else appointment.beardStyle,
                        "favoriteStaffId" to appointment.staffId,
                        "visitCount" to 1L,
                        "loyaltyPoints" to nextPoints,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    tx.set(userRef, userCreate)
                }
            }.await()

            Result.success(
                appointment.copy(
                    id = apptRef.id,
                    userId = uid,
                    customerName = trimmedName,
                    loyaltyPointsAwarded = finalPointsAwarded,
                    loyaltyPointsSpent = finalPointsSpent,
                    loyaltyRewardUsed = finalRewardUsed,
                    loyaltyRewardTitle = finalRewardTitle
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelAppointmentTransactional(appointment: AppointmentModel): Result<Unit> {
        val path = "appointments/${appointment.id}"
        return try {
            val uid = requireUserId()
            require(appointment.id.isNotBlank()) { "Randevu kimliği bulunamadı." }
            val canCancelPermission = appointment.userId == uid || isCurrentUserAdmin()
            require(canCancelPermission) { "Sadece kendi randevunuzu iptal edebilirsiniz." }
            val remaining = appointment.startEpochMillis - System.currentTimeMillis()
            require(remaining >= 60 * 60 * 1000L) {
                "Randevuya 1 saatten az kaldığı için iptal edilemez."
            }

            val apptRef = db.collection("appointments").document(appointment.id)
            val lockId = "${appointment.staffId}_${appointment.dateIso}_${appointment.timeSlot.replace(":", "")}"
            val lockRef = db.collection("slot_locks").document(lockId)
            val isSelfBooking = appointment.userId == uid && appointment.bookingSource != AppointmentModel.SOURCE_MANUAL
            val userRef = db.collection("users").document(uid)
            val settingsRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)

            db.runTransaction { tx ->
                val apptSnap = tx.get(apptRef)
                val lockSnap = tx.get(lockRef)
                val userSnap = if (isSelfBooking) tx.get(userRef) else null
                val settingsSnap = if (isSelfBooking) tx.get(settingsRef) else null

                if (!apptSnap.exists()) throw IllegalStateException("Randevu bulunamadı.")
                if (apptSnap.getString("status") == AppointmentModel.STATUS_CANCELLED) {
                    throw IllegalStateException("Bu randevu zaten iptal edilmiş.")
                }

                tx.update(
                    apptRef,
                    mapOf(
                        "status" to AppointmentModel.STATUS_CANCELLED,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (lockSnap.exists() &&
                    lockSnap.getString("appointmentId") == appointment.id &&
                    lockSnap.getString("status") == AppointmentModel.STATUS_CONFIRMED
                ) {
                    tx.update(
                        lockRef,
                        mapOf(
                            "status" to AppointmentModel.STATUS_CANCELLED,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (isSelfBooking && userSnap != null && userSnap.exists()) {
                    val awarded = ((apptSnap.get("loyaltyPointsAwarded") as? Number)?.toLong() ?: 0L)
                        .coerceAtLeast(0L)
                    val rewardUsed = apptSnap.getBoolean("loyaltyRewardUsed") ?: false
                    val recordedSpent = ((apptSnap.get("loyaltyPointsSpent") as? Number)?.toLong() ?: 0L)
                        .coerceAtLeast(0L)
                    val refundPoints = when {
                        recordedSpent > 0L -> recordedSpent
                        rewardUsed -> ((settingsSnap?.get("loyaltyTargetPoints") as? Number)?.toLong() ?: 50L)
                            .coerceIn(1L, 10000L)
                        else -> 0L
                    }
                    val currentPoints = ((userSnap.get("loyaltyPoints") as? Number)?.toLong() ?: 0L)
                        .coerceAtLeast(0L)
                    val nextPoints = (currentPoints - awarded + refundPoints).coerceIn(0L, 1_000_000L)
                    val currentVisits = ((userSnap.get("visitCount") as? Number)?.toLong() ?: 0L)
                        .coerceAtLeast(0L)
                    val nextVisits = (currentVisits - 1L).coerceAtLeast(0L)

                    tx.update(
                        userRef,
                        mapOf(
                            "loyaltyPoints" to nextPoints,
                            "visitCount" to nextVisits,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            reminderDao.deleteByAppointmentId(appointment.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createManualAppointmentTransactional(
        appointment: AppointmentModel
    ): Result<AppointmentModel> {
        var path = "appointments"
        return try {
            val uid = requireUserId()
            val trimmedName = appointment.customerName.trim().take(80)
            require(trimmedName.length >= 3) {
                "Müşteri adı en az 3 karakter olmalıdır."
            }
            val cleanPhone = appointment.customerPhone?.trim()?.take(30)?.ifEmpty { null }
            val targetStatus = if (appointment.status == AppointmentModel.STATUS_COMPLETED) {
                AppointmentModel.STATUS_COMPLETED
            } else {
                AppointmentModel.STATUS_CONFIRMED
            }

            val lockId = "${appointment.staffId}_${appointment.dateIso}_${appointment.timeSlot.replace(":", "")}"
            val lockRef = db.collection("slot_locks").document(lockId)
            val blockId = "blk_$lockId"
            val blockRef = db.collection("barber_blocks").document(blockId)
            val apptRef = db.collection("appointments").document()
            path = apptRef.path

            db.runTransaction { tx ->
                val blockSnap = tx.get(blockRef)
                val lockSnap = tx.get(lockRef)

                if (targetStatus == AppointmentModel.STATUS_CONFIRMED && blockSnap.exists()) {
                    throw IllegalStateException("Bu saat izin/mola olarak kapatılmış.")
                }

                val lockStatus = lockSnap.getString("status")
                if (lockSnap.exists() && lockStatus == AppointmentModel.STATUS_CONFIRMED) {
                    val existingName = lockSnap.getString("customerName") ?: "başka bir müşteri"
                    throw IllegalStateException("Bu saatte $existingName adına aktif randevu zaten var.")
                }

                val apptPayload = mapOf(
                    "shopId" to StaffModel.SHOP_ID,
                    "userId" to uid,
                    "customerName" to trimmedName,
                    "customerPhone" to cleanPhone,
                    "serviceId" to appointment.serviceId,
                    "serviceName" to appointment.serviceName,
                    "priceTl" to appointment.priceTl,
                    "durationMinutes" to appointment.durationMinutes,
                    "hairStyle" to appointment.hairStyle,
                    "beardStyle" to appointment.beardStyle,
                    "staffId" to appointment.staffId,
                    "staffName" to appointment.staffName,
                    "dateIso" to appointment.dateIso,
                    "timeSlot" to appointment.timeSlot,
                    "startEpochMillis" to appointment.startEpochMillis,
                    "note" to appointment.note?.trim()?.take(250)?.ifEmpty { null },
                    "loyaltyPointsAwarded" to 0L,
                    "loyaltyPointsSpent" to 0L,
                    "loyaltyRewardUsed" to false,
                    "bookingSource" to AppointmentModel.SOURCE_MANUAL,
                    "createdByUid" to uid,
                    "status" to targetStatus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                tx.set(apptRef, apptPayload)

                if (targetStatus == AppointmentModel.STATUS_CONFIRMED) {
                    if (lockSnap.exists()) {
                        tx.update(
                            lockRef,
                            mapOf(
                                "userId" to uid,
                                "appointmentId" to apptRef.id,
                                "customerName" to trimmedName,
                                "status" to AppointmentModel.STATUS_CONFIRMED,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.set(
                            lockRef,
                            mapOf(
                                "shopId" to StaffModel.SHOP_ID,
                                "userId" to uid,
                                "appointmentId" to apptRef.id,
                                "customerName" to trimmedName,
                                "staffId" to appointment.staffId,
                                "dateIso" to appointment.dateIso,
                                "timeSlot" to appointment.timeSlot,
                                "status" to AppointmentModel.STATUS_CONFIRMED,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()

            Result.success(
                appointment.copy(
                    id = apptRef.id,
                    userId = uid,
                    customerName = trimmedName,
                    customerPhone = cleanPhone,
                    bookingSource = AppointmentModel.SOURCE_MANUAL,
                    createdByUid = uid,
                    status = targetStatus
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(
        appointment: AppointmentModel,
        newStatus: String
    ): Result<Unit> {
        val path = "appointments/${appointment.id}"
        return try {
            requireUserId()
            require(
                newStatus in listOf(
                    AppointmentModel.STATUS_CONFIRMED,
                    AppointmentModel.STATUS_COMPLETED,
                    AppointmentModel.STATUS_NO_SHOW,
                    AppointmentModel.STATUS_CANCELLED
                )
            ) { "Geçersiz randevu durumu." }

            val apptRef = db.collection("appointments").document(appointment.id)
            val lockId = "${appointment.staffId}_${appointment.dateIso}_${appointment.timeSlot.replace(":", "")}"
            val lockRef = db.collection("slot_locks").document(lockId)

            db.runTransaction { tx ->
                val apptSnap = tx.get(apptRef)
                val lockSnap = tx.get(lockRef)
                if (!apptSnap.exists()) throw IllegalStateException("Randevu bulunamadı.")

                tx.update(
                    apptRef,
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (lockSnap.exists() && lockSnap.getString("appointmentId") == appointment.id) {
                    val lockNextStatus = if (newStatus == AppointmentModel.STATUS_CANCELLED) {
                        AppointmentModel.STATUS_CANCELLED
                    } else {
                        newStatus
                    }
                    tx.update(
                        lockRef,
                        mapOf(
                            "status" to lockNextStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            if (newStatus == AppointmentModel.STATUS_CANCELLED) {
                reminderDao.deleteByAppointmentId(appointment.id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStaff(
        name: String,
        role: String,
        workingHours: String,
        photoUri: Uri?,
        email: String? = null,
        isOwnerAdmin: Boolean = false
    ): Result<Unit> {
        var path = "staff"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 60) {
                "Lütfen geçerli bir personel adı yazın."
            }
            val cleanRole = role.trim().ifEmpty { "Usta Berber" }.take(60)
            val cleanHours = workingHours.trim().ifEmpty { "09:00 - 23:00" }.take(40)
            val cleanEmail = email?.trim()?.lowercase()?.ifEmpty { null }?.take(100)
            val encodedPhoto = photoUri?.let { encodePhotoBase64(it) }

            val docId = "stf_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val docRef = db.collection("staff").document(docId)
            path = docRef.path

            val payload = mapOf(
                "shopId" to StaffModel.SHOP_ID,
                "name" to cleanName,
                "role" to cleanRole,
                "workingHours" to cleanHours,
                "photoBase64" to encodedPhoto,
                "email" to cleanEmail,
                "isOwnerAdmin" to isOwnerAdmin,
                "active" to true,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            if (isOwnerAdmin && !cleanEmail.isNullOrBlank()) {
                addAdminEmailInternal(uid, cleanEmail)
            }
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffPhoto(staff: StaffModel, photoUri: Uri): Result<Unit> {
        val path = "staff/${staff.id}"
        return try {
            requireUserId()
            val encoded = encodePhotoBase64(photoUri)
                ?: throw IllegalStateException("Fotoğraf işlenemedi.")
            db.collection("staff").document(staff.id)
                .update(
                    mapOf(
                        "photoBase64" to encoded,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffWorkingHours(staff: StaffModel, workingHours: String): Result<Unit> {
        val path = "staff/${staff.id}"
        return try {
            requireUserId()
            val cleanHours = workingHours.trim().ifEmpty { "09:00 - 23:00" }.take(40)
            db.collection("staff").document(staff.id)
                .update(
                    mapOf(
                        "workingHours" to cleanHours,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffDetails(
        staff: StaffModel,
        name: String,
        role: String,
        workingHours: String,
        email: String?,
        isOwnerAdmin: Boolean
    ): Result<Unit> {
        val path = "staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Personel adı boş olamaz." }
            val cleanRole = role.trim().ifEmpty { "Usta Berber" }.take(60)
            val cleanHours = workingHours.trim().ifEmpty { "09:00 - 23:00" }.take(40)
            val cleanEmail = email?.trim()?.lowercase()?.ifEmpty { null }?.take(100)
            val oldEmail = staff.email?.trim()?.lowercase()?.ifEmpty { null }

            if (isOwnerAdmin && !cleanEmail.isNullOrBlank()) {
                addAdminEmailInternal(uid, cleanEmail)
            } else if (!isOwnerAdmin) {
                val targetToRemove = cleanEmail ?: oldEmail
                if (!targetToRemove.isNullOrBlank()) {
                    removeAdminEmailInternalIfPresent(uid, targetToRemove)
                }
            }

            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "role" to cleanRole,
                "workingHours" to cleanHours,
                "email" to (cleanEmail ?: FieldValue.delete()),
                "isOwnerAdmin" to (isOwnerAdmin && !cleanEmail.isNullOrBlank()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("staff").document(staff.id).update(updates).await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStaffActive(staff: StaffModel, totalStaffCount: Int): Result<Unit> {
        val path = "staff/${staff.id}"
        return try {
            requireUserId()
            if (staff.active && totalStaffCount <= 1) {
                throw IllegalStateException("En az 1 personel kalmalı.")
            }
            db.collection("staff").document(staff.id)
                .update(
                    mapOf(
                        "active" to !staff.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeStaff(
        staff: StaffModel,
        totalStaffCount: Int,
        alsoRemoveAdminAccess: Boolean = false
    ): Result<Unit> {
        val path = "staff/${staff.id}"
        return try {
            val uid = requireUserId()
            if (totalStaffCount <= 1) {
                throw IllegalStateException("En az 1 personel kalmalı. Son personel çıkarılamaz.")
            }
            if (alsoRemoveAdminAccess && !staff.email.isNullOrBlank()) {
                removeAdminEmailInternalIfPresent(uid, staff.email.trim().lowercase())
            }
            db.collection("staff").document(staff.id).delete().await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun promoteStaffToAdmin(staff: StaffModel): Result<Unit> {
        val path = "staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val cleanEmail = staff.email?.trim()?.lowercase().orEmpty()
            require(cleanEmail.contains("@") && cleanEmail.length in 5..100) {
                "Yönetici yapmak için önce personelin Gmail adresini ekleyin."
            }
            addAdminEmailInternal(uid, cleanEmail)
            db.collection("staff").document(staff.id)
                .update(
                    mapOf(
                        "isOwnerAdmin" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun demoteAdminToStaff(
        email: String,
        fallbackName: String = "",
        staffRole: String = "Usta Berber",
        workingHours: String = "09:00 - 23:00"
    ): Result<Unit> {
        val path = "shop_settings/${StaffModel.SHOP_ID}"
        return try {
            val uid = requireUserId()
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.contains("@")) { "Geçersiz Gmail adresi." }

            val docRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
            val snap = docRef.get().await()
            val currentAdmins = resolveCurrentAdminList(snap)
            val remaining = currentAdmins.filter { it != cleanEmail }
            if (remaining.isEmpty()) {
                throw IllegalStateException("Sistemde en az 1 yönetici kalmalıdır. Önce başka bir yönetici ekleyin.")
            }

            // Ensure or update staff record BEFORE dropping admin role in case user demotes themselves
            val staffSnap = db.collection("staff")
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .get()
                .await()
            val matchingDocs = staffSnap.documents.filter {
                it.getString("email")?.trim()?.lowercase() == cleanEmail
            }
            if (matchingDocs.isNotEmpty()) {
                matchingDocs.forEach { doc ->
                    doc.reference.update(
                        mapOf(
                            "isOwnerAdmin" to false,
                            "active" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val derivedName = fallbackName.trim().ifEmpty {
                    cleanEmail.substringBefore("@")
                        .replace(".", " ")
                        .replace("_", " ")
                        .trim()
                        .split(Regex("\\s+"))
                        .joinToString(" ") { part ->
                            part.replaceFirstChar { ch -> ch.uppercase() }
                        }
                        .ifEmpty { "Personel Usta" }
                }.take(60)
                val safeSlug = cleanEmail.replace(Regex("[^a-z0-9]"), "_").take(36)
                val newStaffRef = db.collection("staff").document("stf_$safeSlug")
                newStaffRef.set(
                    mapOf(
                        "shopId" to StaffModel.SHOP_ID,
                        "name" to derivedName,
                        "role" to staffRole.trim().ifEmpty { "Usta Berber" }.take(60),
                        "workingHours" to workingHours.trim().ifEmpty { "09:00 - 23:00" }.take(40),
                        "email" to cleanEmail,
                        "isOwnerAdmin" to false,
                        "active" to true,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            saveAdminEmailsList(docRef, snap.exists(), uid, remaining)
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBarberBreakBlock(
        staff: StaffModel,
        dateIso: String,
        timeSlot: String,
        existingBlock: BarberBlockModel?,
        reason: String = "Mola / Kapalı"
    ): Result<Unit> {
        val blockId = "blk_${staff.id}_${dateIso}_${timeSlot.replace(":", "")}"
        val path = "barber_blocks/$blockId"
        return try {
            val uid = requireUserId()
            if (existingBlock != null) {
                db.collection("barber_blocks").document(existingBlock.id).delete().await()
            } else {
                db.collection("barber_blocks").document(blockId)
                    .set(
                        mapOf(
                            "shopId" to StaffModel.SHOP_ID,
                            "staffId" to staff.id,
                            "staffName" to staff.name,
                            "dateIso" to dateIso,
                            "timeSlot" to timeSlot,
                            "reason" to reason.take(60),
                            "isFullDay" to false,
                            "createdByUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun blockStaffFullDay(
        staff: StaffModel,
        dateIso: String,
        reason: String = "Tam Gün İzinli"
    ): Result<Unit> {
        val path = "barber_blocks"
        return try {
            val uid = requireUserId()
            val existingSnap = db.collection("barber_blocks")
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .whereEqualTo("staffId", staff.id)
                .whereEqualTo("dateIso", dateIso)
                .get()
                .await()
            val existingSlots = existingSnap.documents.mapNotNull { it.getString("timeSlot") }.toSet()
            val missingSlots = BarberCatalog.timeSlots.filter { it !in existingSlots }
            if (missingSlots.isNotEmpty()) {
                val batch = db.batch()
                for (slot in missingSlots) {
                    val blockId = "blk_${staff.id}_${dateIso}_${slot.replace(":", "")}"
                    val docRef = db.collection("barber_blocks").document(blockId)
                    batch.set(
                        docRef,
                        mapOf(
                            "shopId" to StaffModel.SHOP_ID,
                            "staffId" to staff.id,
                            "staffName" to staff.name,
                            "dateIso" to dateIso,
                            "timeSlot" to slot,
                            "reason" to reason.take(60),
                            "isFullDay" to true,
                            "createdByUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockStaffFullDay(
        staff: StaffModel,
        dateIso: String
    ): Result<Unit> {
        val path = "barber_blocks"
        return try {
            requireUserId()
            val query = db.collection("barber_blocks")
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .whereEqualTo("staffId", staff.id)
                .whereEqualTo("dateIso", dateIso)
                .get()
                .await()

            if (!query.isEmpty) {
                val batch = db.batch()
                for (doc in query.documents) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun resolveCurrentAdminList(snap: DocumentSnapshot): MutableList<String> {
        val fromDoc = (snap.get("adminEmails") as? List<*>)
            ?.mapNotNull { it?.toString()?.trim()?.lowercase() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.toMutableList()
        return if (!fromDoc.isNullOrEmpty()) {
            fromDoc
        } else {
            mutableListOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com")
        }
    }

    private suspend fun saveAdminEmailsList(
        docRef: com.google.firebase.firestore.DocumentReference,
        exists: Boolean,
        uid: String,
        adminList: List<String>
    ) {
        val safeList = adminList.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().take(20)
        require(safeList.isNotEmpty()) { "En az 1 yönetici Gmail hesabı kalmalıdır." }
        if (exists) {
            docRef.update(
                mapOf(
                    "adminEmails" to safeList,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "shopId" to StaffModel.SHOP_ID,
                    "announcement" to "Raks Berber'e Hoş Geldiniz",
                    "shopOpen" to true,
                    "shopAddress" to BarberCatalog.SHOP_ADDRESS,
                    "openTime" to "09:00",
                    "closeTime" to "23:00",
                    "workingDays" to "Her Gün",
                    "adminEmails" to safeList,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun addAdminEmailInternal(uid: String, cleanEmail: String) {
        val docRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
        val snap = docRef.get().await()
        val currentList = resolveCurrentAdminList(snap)
        if (!currentList.contains(cleanEmail)) {
            currentList.add(cleanEmail)
            saveAdminEmailsList(docRef, snap.exists(), uid, currentList)
        } else if (!snap.exists()) {
            saveAdminEmailsList(docRef, false, uid, currentList)
        }
    }

    private suspend fun removeAdminEmailInternalIfPresent(uid: String, cleanEmail: String) {
        val docRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
        val snap = docRef.get().await()
        val currentList = resolveCurrentAdminList(snap)
        if (currentList.contains(cleanEmail)) {
            val remaining = currentList.filter { it != cleanEmail }
            if (remaining.isEmpty()) {
                throw IllegalStateException("Sistemde en az 1 yönetici Gmail hesabı kalmalıdır.")
            }
            saveAdminEmailsList(docRef, snap.exists(), uid, remaining)
        }
    }

    suspend fun addAdminEmail(email: String): Result<Unit> {
        val path = "shop_settings/${StaffModel.SHOP_ID}"
        return try {
            val uid = requireUserId()
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.contains("@") && cleanEmail.length in 5..100) {
                "Lütfen geçerli bir Gmail adresi yazın."
            }
            addAdminEmailInternal(uid, cleanEmail)
            // If a staff profile already uses this email, mark isOwnerAdmin = true too
            val staffSnap = db.collection("staff")
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .get()
                .await()
            staffSnap.documents.filter {
                it.getString("email")?.trim()?.lowercase() == cleanEmail
            }.forEach { doc ->
                doc.reference.update(
                    mapOf(
                        "isOwnerAdmin" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdminEmail(email: String, alsoRemoveFromStaff: Boolean = false): Result<Unit> {
        val path = "shop_settings/${StaffModel.SHOP_ID}"
        return try {
            val uid = requireUserId()
            val cleanEmail = email.trim().lowercase()
            val docRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
            val snap = docRef.get().await()
            val currentList = resolveCurrentAdminList(snap)
            val remaining = currentList.filter { it != cleanEmail }
            if (remaining.isEmpty()) {
                throw IllegalStateException("Sistemde en az 1 yönetici Gmail hesabı kalmalıdır.")
            }

            // Update or remove matching staff records BEFORE dropping admin permissions
            val staffSnap = db.collection("staff")
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .get()
                .await()
            val matchingDocs = staffSnap.documents.filter {
                it.getString("email")?.trim()?.lowercase() == cleanEmail
            }
            if (alsoRemoveFromStaff && matchingDocs.isNotEmpty()) {
                if (staffSnap.documents.size <= matchingDocs.size) {
                    throw IllegalStateException("Salonda en az 1 berber kalmalı; önce başka bir berber ekleyin.")
                }
                matchingDocs.forEach { it.reference.delete().await() }
            } else {
                matchingDocs.forEach { doc ->
                    doc.reference.update(
                        mapOf(
                            "isOwnerAdmin" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            saveAdminEmailsList(docRef, snap.exists(), uid, remaining)
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveShopHoursAndAnnouncement(
        openTime: String,
        closeTime: String,
        workingDays: String = "Her Gün",
        shopAddress: String = BarberCatalog.SHOP_ADDRESS,
        announcement: String,
        shopOpen: Boolean
    ): Result<Unit> {
        val path = "shop_settings/${StaffModel.SHOP_ID}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
            val snap = docRef.get().await()
            val cleanOpen = openTime.trim().take(10).ifEmpty { "09:00" }
            val cleanClose = closeTime.trim().take(10).ifEmpty { "23:00" }
            val cleanDays = workingDays.trim().take(50).ifEmpty { "Her Gün" }
            val cleanAddress = shopAddress.trim().take(200).ifEmpty { BarberCatalog.SHOP_ADDRESS }
            val cleanAnnouncement = announcement.trim().take(200)

            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "openTime" to cleanOpen,
                        "closeTime" to cleanClose,
                        "workingDays" to cleanDays,
                        "shopAddress" to cleanAddress,
                        "announcement" to cleanAnnouncement,
                        "shopOpen" to shopOpen,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "shopId" to StaffModel.SHOP_ID,
                        "openTime" to cleanOpen,
                        "closeTime" to cleanClose,
                        "workingDays" to cleanDays,
                        "shopAddress" to cleanAddress,
                        "announcement" to cleanAnnouncement,
                        "shopOpen" to shopOpen,
                        "adminEmails" to listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com"),
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveShopSettings(announcement: String, shopOpen: Boolean): Result<Unit> {
        return saveShopHoursAndAnnouncement("09:00", "23:00", "Her Gün", BarberCatalog.SHOP_ADDRESS, announcement, shopOpen)
    }

    suspend fun saveDownloadLinks(
        downloadPageUrl: String,
        apkDownloadUrl: String,
        iosDownloadUrl: String,
        latestVersionCode: Long = 2L,
        latestVersionName: String = "1.1",
        updateNotes: String = ""
    ): Result<Unit> {
        val path = "shop_settings/${StaffModel.SHOP_ID}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
            val snap = docRef.get().await()
            val cleanPage = downloadPageUrl.trim().take(300)
            val cleanApk = if (apkDownloadUrl.trim().isEmpty()) "" else BarberCatalog.resolveDirectApkUrl(apkDownloadUrl).take(300)
            val cleanIos = iosDownloadUrl.trim().take(300)
            val cleanVersionCode = latestVersionCode.coerceIn(1L, 100000L)
            val cleanVersionName = latestVersionName.trim().take(20).ifEmpty { "1.1" }
            val cleanNotes = updateNotes.trim().take(300)

            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "downloadPageUrl" to cleanPage,
                        "apkDownloadUrl" to cleanApk,
                        "iosDownloadUrl" to cleanIos,
                        "latestVersionCode" to cleanVersionCode,
                        "latestVersionName" to cleanVersionName,
                        "updateNotes" to cleanNotes,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "shopId" to StaffModel.SHOP_ID,
                        "announcement" to "",
                        "shopOpen" to true,
                        "openTime" to "09:00",
                        "closeTime" to "23:00",
                        "workingDays" to "Her Gün",
                        "downloadPageUrl" to cleanPage,
                        "apkDownloadUrl" to cleanApk,
                        "iosDownloadUrl" to cleanIos,
                        "latestVersionCode" to cleanVersionCode,
                        "latestVersionName" to cleanVersionName,
                        "updateNotes" to cleanNotes,
                        "adminEmails" to listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com"),
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePriceVisibility(showPrices: Boolean): Result<Unit> {
        val path = "shop_settings/${StaffModel.SHOP_ID}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "showPrices" to showPrices,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "shopId" to StaffModel.SHOP_ID,
                        "announcement" to "",
                        "shopOpen" to true,
                        "openTime" to "09:00",
                        "closeTime" to "23:00",
                        "workingDays" to "Her Gün",
                        "showPrices" to showPrices,
                        "adminEmails" to listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com"),
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLoyaltySettings(
        enabled: Boolean,
        pointsPerVisit: Long,
        targetPoints: Long,
        rewardTitle: String,
        rewardNote: String
    ): Result<Unit> {
        val path = "shop_settings/${StaffModel.SHOP_ID}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("shop_settings").document(StaffModel.SHOP_ID)
            val snap = docRef.get().await()
            val cleanPerVisit = pointsPerVisit.coerceIn(1L, 1000L)
            val cleanTarget = targetPoints.coerceIn(1L, 10000L)
            val cleanTitle = rewardTitle.trim().take(100).ifEmpty { "Ücretsiz Saç veya Cilt Bakımı" }
            val cleanNote = rewardNote.trim().take(200)

            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "loyaltyEnabled" to enabled,
                        "loyaltyPointsPerVisit" to cleanPerVisit,
                        "loyaltyTargetPoints" to cleanTarget,
                        "loyaltyRewardTitle" to cleanTitle,
                        "loyaltyRewardNote" to cleanNote,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "shopId" to StaffModel.SHOP_ID,
                        "announcement" to "",
                        "shopOpen" to true,
                        "openTime" to "09:00",
                        "closeTime" to "23:00",
                        "workingDays" to "Her Gün",
                        "loyaltyEnabled" to enabled,
                        "loyaltyPointsPerVisit" to cleanPerVisit,
                        "loyaltyTargetPoints" to cleanTarget,
                        "loyaltyRewardTitle" to cleanTitle,
                        "loyaltyRewardNote" to cleanNote,
                        "adminEmails" to listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com"),
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addService(
        name: String,
        subtitle: String,
        durationMinutes: Int,
        priceTl: Int,
        sortOrder: Int
    ): Result<Unit> {
        var path = "services"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.length >= 2) { "Hizmet adı en az 2 karakter olmalıdır." }
            val cleanSubtitle = subtitle.trim().take(120)
            val cleanDuration = durationMinutes.coerceIn(5, 240).toLong()
            val cleanPrice = priceTl.coerceIn(0, 50000).toLong()
            val cleanOrder = sortOrder.coerceIn(0, 1000).toLong()

            val docId = "srv_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val docRef = db.collection("services").document(docId)
            path = docRef.path

            docRef.set(
                mapOf(
                    "shopId" to StaffModel.SHOP_ID,
                    "name" to cleanName,
                    "subtitle" to cleanSubtitle,
                    "durationMinutes" to cleanDuration,
                    "priceTl" to cleanPrice,
                    "active" to true,
                    "sortOrder" to cleanOrder,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateService(
        serviceId: String,
        name: String,
        subtitle: String,
        durationMinutes: Int,
        priceTl: Int,
        active: Boolean
    ): Result<Unit> {
        val path = "services/$serviceId"
        return try {
            requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.length >= 2) { "Hizmet adı en az 2 karakter olmalıdır." }
            val cleanSubtitle = subtitle.trim().take(120)
            val cleanDuration = durationMinutes.coerceIn(5, 240).toLong()
            val cleanPrice = priceTl.coerceIn(0, 50000).toLong()

            db.collection("services").document(serviceId).update(
                mapOf(
                    "name" to cleanName,
                    "subtitle" to cleanSubtitle,
                    "durationMinutes" to cleanDuration,
                    "priceTl" to cleanPrice,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: String, totalServicesCount: Int): Result<Unit> {
        val path = "services/$serviceId"
        return try {
            requireUserId()
            if (totalServicesCount <= 1) {
                throw IllegalStateException("En az 1 hizmet kalmalıdır.")
            }
            db.collection("services").document(serviceId).delete().await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeReviews(): Flow<List<ShopReviewModel>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection(path)
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ShopReviewModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitReview(
        authorName: String,
        rating: Int,
        comment: String,
        staffName: String?,
        serviceName: String?,
        redirectedToGoogle: Boolean
    ): Result<ShopReviewModel> {
        var path = "reviews"
        return try {
            val uid = requireUserId()
            val cleanAuthor = authorName.trim().ifEmpty { "Raks Misafiri" }.take(80)
            require(cleanAuthor.length >= 2) { "Lütfen adınızı yazın (en az 2 karakter)." }
            val cleanRating = rating.coerceIn(1, 5)
            val cleanComment = comment.trim().take(500)
            require(cleanComment.length >= 3) { "Lütfen en az 3 karakterlik bir yorum yazın." }
            val cleanStaff = staffName?.trim()?.take(60)?.ifEmpty { null }
            val cleanService = serviceName?.trim()?.take(80)?.ifEmpty { null }

            val docId = "rev_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val docRef = db.collection("reviews").document(docId)
            path = docRef.path

            val payload = mapOf(
                "shopId" to StaffModel.SHOP_ID,
                "userId" to uid,
                "authorName" to cleanAuthor,
                "rating" to cleanRating.toLong(),
                "comment" to cleanComment,
                "staffName" to cleanStaff,
                "serviceName" to cleanService,
                "redirectedToGoogle" to redirectedToGoogle,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            runCatching { syncPublicShopMirror() }
            Result.success(
                ShopReviewModel(
                    id = docId,
                    shopId = StaffModel.SHOP_ID,
                    userId = uid,
                    authorName = cleanAuthor,
                    rating = cleanRating.toLong(),
                    comment = cleanComment,
                    staffName = cleanStaff,
                    serviceName = cleanService,
                    redirectedToGoogle = redirectedToGoogle
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReview(review: ShopReviewModel, isAdminOverride: Boolean = false): Result<Unit> {
        val path = "reviews/${review.id}"
        return try {
            val uid = requireUserId()
            require(review.userId == uid || isAdminOverride || isCurrentUserAdmin()) {
                "Sadece kendi yorumunuzu silebilirsiniz."
            }
            db.collection("reviews").document(review.id).delete().await()
            runCatching { syncPublicShopMirror() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun encodePhotoBase64(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val original = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val maxDim = 256
            val scale = minOf(
                maxDim.toFloat() / original.width.coerceAtLeast(1),
                maxDim.toFloat() / original.height.coerceAtLeast(1),
                1f
            )
            val targetW = (original.width * scale).toInt().coerceAtLeast(1)
            val targetH = (original.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else {
                original
            }

            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 76, baos)
            if (scaled != original) scaled.recycle()
            original.recycle()

            val bytes = baos.toByteArray()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun syncPublicShopMirror() {
        val uid = auth.currentUser?.uid ?: return
        val settingsSnap = db.collection("shop_settings").document(StaffModel.SHOP_ID).get().await()
        val settings = if (settingsSnap.exists()) {
            settingsSnap.toObject(ShopSettingsModel::class.java)
        } else {
            null
        }
        if (!isCurrentUserAdmin(settings)) return

        val servicesSnap = db.collection("services")
            .whereEqualTo("shopId", StaffModel.SHOP_ID)
            .get()
            .await()
        val activeServices = servicesSnap.toObjects(ServiceModel::class.java)
            .filter { it.active }
            .sortedBy { it.sortOrder }
            .map { svc ->
                mapOf(
                    "id" to svc.id,
                    "name" to svc.name,
                    "subtitle" to svc.subtitle,
                    "durationMinutes" to svc.durationMinutes,
                    "priceTl" to svc.priceTl,
                    "sortOrder" to svc.sortOrder
                )
            }

        val staffSnap = db.collection("staff")
            .whereEqualTo("shopId", StaffModel.SHOP_ID)
            .get()
            .await()
        val activeStaff = staffSnap.toObjects(StaffModel::class.java)
            .filter { it.active }
            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            .take(12)
            .map { stf ->
                mapOf(
                    "id" to stf.id,
                    "name" to stf.name,
                    "role" to stf.role,
                    "workingHours" to stf.workingHours,
                    "photoBase64" to stf.photoBase64
                ).filterValues { it != null }
            }

        val reviewsSnap = db.collection("reviews")
            .whereEqualTo("shopId", StaffModel.SHOP_ID)
            .get()
            .await()
        val recentReviews = reviewsSnap.toObjects(ShopReviewModel::class.java)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(8)
            .map { rev ->
                mapOf(
                    "authorName" to rev.authorName,
                    "rating" to rev.rating,
                    "comment" to rev.comment,
                    "staffName" to rev.staffName,
                    "serviceName" to rev.serviceName
                ).filterValues { it != null }
            }

        val mirrorPayload = mapOf(
            "shopId" to StaffModel.SHOP_ID,
            "shopOpen" to (settings?.shopOpen ?: true),
            "showPrices" to (settings?.showPrices ?: true),
            "announcement" to (settings?.announcement ?: ""),
            "shopAddress" to (settings?.shopAddress ?: BarberCatalog.SHOP_ADDRESS),
            "openTime" to (settings?.openTime ?: "09:00"),
            "closeTime" to (settings?.closeTime ?: "23:00"),
            "workingDays" to (settings?.workingDays ?: "Her Gün"),
            "downloadPageUrl" to (settings?.downloadPageUrl ?: ""),
            "apkDownloadUrl" to (settings?.apkDownloadUrl ?: ""),
            "iosDownloadUrl" to (settings?.iosDownloadUrl ?: ""),
            "latestVersionCode" to (settings?.latestVersionCode ?: 2L),
            "latestVersionName" to (settings?.latestVersionName ?: "1.1"),
            "updateNotes" to (settings?.updateNotes ?: ""),
            "services" to activeServices,
            "staff" to activeStaff,
            "reviews" to recentReviews,
            "updatedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection("public_shop").document(StaffModel.SHOP_ID).set(mirrorPayload).await()
    }

    suspend fun deleteCurrentUserAccount(forceAfterReauth: Boolean = false): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Aktif oturum bulunamadı."))
            val uid = user.uid
            path = "users/$uid"

            val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
            if (!forceAfterReauth &&
                lastSignIn > 0L &&
                (System.currentTimeMillis() - lastSignIn) > 4 * 60_000L
            ) {
                return Result.failure(RecentLoginRequiredException())
            }

            // 1. Cancel active self-booked appointments owned by the user and clear local alarms
            val apptsSnap = db.collection("appointments")
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val userAppointments = apptsSnap.toObjects(AppointmentModel::class.java)
            for (appt in userAppointments) {
                if (appt.id.isNotBlank()) {
                    ReminderScheduler.cancelReminder(appContext, appt.id)
                    ReminderScheduler.cancelPostAppointmentReviewNotification(appContext, appt.id)
                    runCatching { reminderDao.deleteByAppointmentId(appt.id) }
                }
                if (appt.status == AppointmentModel.STATUS_CONFIRMED &&
                    appt.bookingSource != AppointmentModel.SOURCE_MANUAL &&
                    appt.id.isNotBlank()
                ) {
                    val apptRef = db.collection("appointments").document(appt.id)
                    val lockId = "${appt.staffId}_${appt.dateIso}_${appt.timeSlot.replace(":", "")}"
                    val lockRef = db.collection("slot_locks").document(lockId)
                    runCatching {
                        db.runTransaction { tx ->
                            val apptSnap = tx.get(apptRef)
                            val lockSnap = tx.get(lockRef)
                            if (apptSnap.exists() &&
                                apptSnap.getString("userId") == uid &&
                                apptSnap.getString("status") == AppointmentModel.STATUS_CONFIRMED
                            ) {
                                tx.update(
                                    apptRef,
                                    mapOf(
                                        "status" to AppointmentModel.STATUS_CANCELLED,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                            if (lockSnap.exists() &&
                                lockSnap.getString("userId") == uid &&
                                lockSnap.getString("appointmentId") == appt.id &&
                                lockSnap.getString("status") == AppointmentModel.STATUS_CONFIRMED
                            ) {
                                tx.update(
                                    lockRef,
                                    mapOf(
                                        "status" to AppointmentModel.STATUS_CANCELLED,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }.await()
                    }
                }
            }

            // 2. Delete user-authored reviews
            val reviewsSnap = db.collection("reviews")
                .whereEqualTo("shopId", StaffModel.SHOP_ID)
                .whereEqualTo("userId", uid)
                .get()
                .await()
            for (doc in reviewsSnap.documents) {
                runCatching { doc.reference.delete().await() }
            }

            // 3. Delete private user profile document
            db.collection("users").document(uid).delete().await()

            // 4. Permanently delete Firebase Auth account
            user.delete().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(RecentLoginRequiredException())
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
