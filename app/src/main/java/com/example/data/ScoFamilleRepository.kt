package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Calendar

class ScoFamilleRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Connexion Google requise avant toute écriture Firestore." }
        return uid
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> {
        if (uid.isBlank()) return emptyFlow()
        val path = "users/$uid"
        return db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                logFlowErrorIfSignedIn(uid, error, OperationType.GET, path)
                throw error
            }
    }

    fun observeFamilies(uid: String): Flow<List<Family>> {
        if (uid.isBlank()) return emptyFlow()
        val path = "families"
        return db.collection("families")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Family::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logFlowErrorIfSignedIn(uid, error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeTimetableSlots(familyId: String, uid: String): Flow<List<TimetableSlot>> {
        if (familyId.isBlank() || uid.isBlank()) return emptyFlow()
        val path = "timetable_slots"
        return db.collection("timetable_slots")
            .whereEqualTo("familyId", familyId)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TimetableSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<TimetableSlot> { it.dayOfWeek }.thenBy { it.startMinutes }.thenBy { it.endMinutes })
            }
            .catch { error ->
                logFlowErrorIfSignedIn(uid, error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeHomeworks(familyId: String, uid: String): Flow<List<HomeworkTask>> {
        if (familyId.isBlank() || uid.isBlank()) return emptyFlow()
        val path = "homeworks"
        return db.collection("homeworks")
            .whereEqualTo("familyId", familyId)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(HomeworkTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<HomeworkTask> { it.completed }.thenBy { it.dueDateMillis })
            }
            .catch { error ->
                logFlowErrorIfSignedIn(uid, error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeGrades(familyId: String, uid: String): Flow<List<GradeEntry>> {
        if (familyId.isBlank() || uid.isBlank()) return emptyFlow()
        val path = "grades"
        return db.collection("grades")
            .whereEqualTo("familyId", familyId)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(GradeEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.dateMillis }
            }
            .catch { error ->
                logFlowErrorIfSignedIn(uid, error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeWeeklyGoals(familyId: String, uid: String): Flow<List<WeeklyGoal>> {
        if (familyId.isBlank() || uid.isBlank()) return emptyFlow()
        val path = "weekly_goals"
        return db.collection("weekly_goals")
            .whereEqualTo("familyId", familyId)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WeeklyGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<WeeklyGoal> { it.completed }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .catch { error ->
                logFlowErrorIfSignedIn(uid, error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun ensureUserProfile(uid: String, displayName: String): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val signedUid = requireUserId()
            check(signedUid == uid) { "Session utilisateur modifiée." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().take(60).ifBlank { "Famille" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "activeRole" to ProfileRole.PARENT.name,
                    "remindersEnabled" to true,
                    "reminderHour" to 17L,
                    "reminderMinute" to 30L,
                    "deadlineAlertsEnabled" to true,
                    "advanceReminderHours" to 24L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleAndFamily(
        uid: String,
        role: ProfileRole,
        familyId: String?
    ): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val signedUid = requireUserId()
            check(signedUid == uid) { "Session utilisateur modifiée." }
            val updates = buildMap<String, Any> {
                put("activeRole", role.name)
                if (!familyId.isNullOrBlank()) {
                    put("activeFamilyId", familyId.take(128))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReminderSettings(
        uid: String,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        deadlineAlertsEnabled: Boolean,
        advanceReminderHours: Int
    ): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val signedUid = requireUserId()
            check(signedUid == uid) { "Session utilisateur modifiée." }
            db.collection("users").document(uid).update(
                mapOf(
                    "remindersEnabled" to enabled,
                    "reminderHour" to hour.coerceIn(0, 23).toLong(),
                    "reminderMinute" to minute.coerceIn(0, 59).toLong(),
                    "deadlineAlertsEnabled" to deadlineAlertsEnabled,
                    "advanceReminderHours" to advanceReminderHours.coerceIn(1, 72).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createFamily(
        familyName: String,
        studentName: String,
        initialRole: ProfileRole,
        displayName: String
    ): Result<String> {
        var docPath = "families"
        return try {
            val uid = requireUserId()
            val cleanFamilyName = familyName.trim().take(60)
            val cleanStudentName = studentName.trim().take(40)
            require(cleanFamilyName.isNotEmpty()) { "Le nom du foyer est requis." }
            require(cleanStudentName.isNotEmpty()) { "Le prénom de l'élève est requis." }

            val familyRef = db.collection("families").document()
            val familyId = familyRef.id
            docPath = familyRef.path

            val inviteCode = generateInviteCode()
            val inviteRef = db.collection("family_invites").document(inviteCode)

            val familyPayload = mapOf(
                "name" to cleanFamilyName,
                "studentName" to cleanStudentName,
                "childrenNames" to listOf(cleanStudentName),
                "customSubjects" to emptyList<String>(),
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "inviteCode" to inviteCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            familyRef.set(familyPayload).await()

            val invitePayload = mapOf(
                "familyId" to familyId,
                "familyName" to cleanFamilyName,
                "ownerId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            inviteRef.set(invitePayload).await()

            ensureUserProfile(uid, displayName)
            updateUserRoleAndFamily(uid, initialRole, familyId)

            Result.success(familyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinFamilyByCode(
        rawCode: String,
        role: ProfileRole,
        displayName: String
    ): Result<String> {
        val code = rawCode.trim().uppercase()
        var docPath = "family_invites/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[A-Z0-9]{6}$"))) {
                "Le code d'invitation doit contenir 6 caractères (lettres ou chiffres)."
            }

            val inviteSnap = db.collection("family_invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Code foyer introuvable : $code"))
            }
            val familyId = inviteSnap.getString("familyId")
                ?: return Result.failure(IllegalStateException("Invitation invalide."))

            docPath = "families/$familyId"
            db.collection("families").document(familyId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            ensureUserProfile(uid, displayName)
            updateUserRoleAndFamily(uid, role, familyId)

            Result.success(familyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addChildToFamily(
        family: Family,
        childName: String
    ): Result<Unit> {
        val docPath = "families/${family.id}"
        return try {
            requireUserId()
            require(family.id.isNotBlank()) { "Foyer introuvable." }
            val cleanChild = childName.trim().take(40)
            require(cleanChild.isNotEmpty()) { "Le prénom de l'enfant est requis." }
            val existing = family.allChildren
            require(existing.none { it.equals(cleanChild, ignoreCase = true) }) {
                "$cleanChild fait déjà partie du suivi."
            }
            require(existing.size < 8) {
                "Maximum 8 enfants par foyer."
            }
            val nextChildren = (existing + cleanChild).take(8)
            db.collection("families").document(family.id).update(
                mapOf(
                    "childrenNames" to nextChildren,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addSubjectToFamily(
        family: Family,
        subjectName: String
    ): Result<String> {
        val docPath = "families/${family.id}"
        return try {
            requireUserId()
            require(family.id.isNotBlank()) { "Foyer introuvable." }
            val cleanSubject = subjectName.trim().take(40)
            require(cleanSubject.isNotEmpty()) { "Le nom de la matière est requis." }
            val existingMatch = family.allSubjects.firstOrNull { it.equals(cleanSubject, ignoreCase = true) }
            if (existingMatch != null) {
                return Result.success(existingMatch)
            }
            require(family.customSubjects.size < 20) {
                "Maximum 20 matières personnalisées par foyer."
            }
            val nextCustom = (family.customSubjects.map { it.trim() }.filter { it.isNotEmpty() } + cleanSubject)
                .distinctBy { it.lowercase() }
                .take(20)
            db.collection("families").document(family.id).update(
                mapOf(
                    "customSubjects" to nextCustom,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(cleanSubject)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeCustomSubjectFromFamily(
        family: Family,
        subjectName: String
    ): Result<Unit> {
        val docPath = "families/${family.id}"
        return try {
            requireUserId()
            require(family.id.isNotBlank()) { "Foyer introuvable." }
            val nextCustom = family.customSubjects
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(subjectName.trim(), ignoreCase = true) }
            db.collection("families").document(family.id).update(
                mapOf(
                    "customSubjects" to nextCustom,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMemberUidsAcrossFamilyDocs(
        familyId: String,
        memberUids: List<String>
    ): Result<Unit> {
        if (familyId.isBlank() || memberUids.isEmpty()) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            val collections = listOf("homeworks", "grades", "weekly_goals", "timetable_slots")
            val batch = db.batch()
            var hasWrites = false

            for (col in collections) {
                val docs = db.collection(col)
                    .whereEqualTo("familyId", familyId)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                for (doc in docs.documents) {
                    @Suppress("UNCHECKED_CAST")
                    val currentMembers = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    if (currentMembers.toSet() != memberUids.toSet()) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "memberUids" to memberUids.take(10),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        hasWrites = true
                    }
                }
            }
            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "families/$familyId")
            Result.failure(e)
        }
    }

    suspend fun addHomework(
        family: Family,
        subject: String,
        title: String,
        notes: String?,
        dueDateMillis: Long,
        priority: HomeworkPriority,
        estimatedMinutes: Int
    ): Result<Unit> {
        var docPath = "homeworks"
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim().take(40)
            val cleanTitle = title.trim().take(120)
            val cleanNotes = notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            require(cleanSubject.isNotEmpty()) { "La matière est requise." }
            require(cleanTitle.isNotEmpty()) { "Le titre du devoir est requis." }
            val members = family.memberUids.ifEmpty { listOf(uid) }.take(10)

            val docRef = db.collection("homeworks").document()
            docPath = docRef.path
            val payload = mapOf(
                "familyId" to family.id,
                "memberUids" to members,
                "createdBy" to uid,
                "subject" to cleanSubject,
                "title" to cleanTitle,
                "notes" to cleanNotes,
                "dueDateMillis" to dueDateMillis.coerceAtLeast(1L),
                "priority" to priority.name,
                "completed" to false,
                "parentValidated" to false,
                "estimatedMinutes" to estimatedMinutes.coerceIn(5, 300).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHomeworkCompleted(homeworkId: String, completed: Boolean): Result<Unit> {
        val docPath = "homeworks/$homeworkId"
        return try {
            requireUserId()
            require(homeworkId.isNotBlank()) { "Identifiant du devoir invalide." }
            val updates = mutableMapOf<String, Any>(
                "completed" to completed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!completed) {
                updates["parentValidated"] = false
            }
            db.collection("homeworks").document(homeworkId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHomeworkParentValidated(homeworkId: String, validated: Boolean): Result<Unit> {
        val docPath = "homeworks/$homeworkId"
        return try {
            requireUserId()
            require(homeworkId.isNotBlank()) { "Identifiant du devoir invalide." }
            db.collection("homeworks").document(homeworkId).update(
                mapOf(
                    "parentValidated" to validated,
                    "completed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHomework(
        homeworkId: String,
        subject: String,
        title: String,
        notes: String?,
        dueDateMillis: Long,
        priority: HomeworkPriority,
        estimatedMinutes: Int
    ): Result<Unit> {
        val docPath = "homeworks/$homeworkId"
        return try {
            requireUserId()
            require(homeworkId.isNotBlank()) { "Identifiant du devoir invalide." }
            val cleanSubject = subject.trim().take(40)
            val cleanTitle = title.trim().take(120)
            val cleanNotes = notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            require(cleanSubject.isNotEmpty()) { "La matière est requise." }
            require(cleanTitle.isNotEmpty()) { "Le titre du devoir est requis." }

            val updates = mutableMapOf<String, Any>(
                "subject" to cleanSubject,
                "title" to cleanTitle,
                "dueDateMillis" to dueDateMillis.coerceAtLeast(1L),
                "priority" to priority.name,
                "estimatedMinutes" to estimatedMinutes.coerceIn(5, 300).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["notes"] = cleanNotes ?: FieldValue.delete()

            db.collection("homeworks").document(homeworkId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHomework(homeworkId: String): Result<Unit> {
        val docPath = "homeworks/$homeworkId"
        return try {
            requireUserId()
            require(homeworkId.isNotBlank())
            db.collection("homeworks").document(homeworkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTimetableSlot(
        family: Family,
        studentName: String,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        subject: String,
        room: String?,
        teacher: String?,
        note: String?
    ): Result<Unit> {
        var docPath = "timetable_slots"
        return try {
            val uid = requireUserId()
            val cleanStudent = studentName.trim().take(40).ifBlank { family.studentName.trim().take(40) }
            val cleanSubject = subject.trim().take(40)
            val cleanRoom = room?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
            val cleanTeacher = teacher?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
            val cleanNote = note?.trim()?.take(150)?.takeIf { it.isNotEmpty() }
            require(cleanSubject.isNotEmpty()) { "La matière est requise." }
            val safeDay = dayOfWeek.coerceIn(1, 6).toLong()
            val safeStart = startMinutes.coerceIn(360, 1320).toLong()
            val safeEnd = endMinutes.coerceIn((safeStart + 15).toInt(), 1380).toLong()
            val members = family.memberUids.ifEmpty { listOf(uid) }.take(10)

            val docRef = db.collection("timetable_slots").document()
            docPath = docRef.path
            val payload = mapOf(
                "familyId" to family.id,
                "memberUids" to members,
                "createdBy" to uid,
                "studentName" to cleanStudent.takeIf { it.isNotEmpty() },
                "dayOfWeek" to safeDay,
                "startMinutes" to safeStart,
                "endMinutes" to safeEnd,
                "subject" to cleanSubject,
                "room" to cleanRoom,
                "teacher" to cleanTeacher,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTimetableSlot(
        slotId: String,
        studentName: String,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        subject: String,
        room: String?,
        teacher: String?,
        note: String?
    ): Result<Unit> {
        val docPath = "timetable_slots/$slotId"
        return try {
            requireUserId()
            require(slotId.isNotBlank()) { "Identifiant du cours invalide." }
            val cleanStudent = studentName.trim().take(40)
            val cleanSubject = subject.trim().take(40)
            val cleanRoom = room?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
            val cleanTeacher = teacher?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
            val cleanNote = note?.trim()?.take(150)?.takeIf { it.isNotEmpty() }
            require(cleanSubject.isNotEmpty()) { "La matière est requise." }
            val safeDay = dayOfWeek.coerceIn(1, 6).toLong()
            val safeStart = startMinutes.coerceIn(360, 1320).toLong()
            val safeEnd = endMinutes.coerceIn((safeStart + 15).toInt(), 1380).toLong()

            val updates = mutableMapOf<String, Any>(
                "dayOfWeek" to safeDay,
                "startMinutes" to safeStart,
                "endMinutes" to safeEnd,
                "subject" to cleanSubject,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["studentName"] = cleanStudent.takeIf { it.isNotEmpty() } ?: FieldValue.delete()
            updates["room"] = cleanRoom ?: FieldValue.delete()
            updates["teacher"] = cleanTeacher ?: FieldValue.delete()
            updates["note"] = cleanNote ?: FieldValue.delete()

            db.collection("timetable_slots").document(slotId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTimetableSlot(slotId: String): Result<Unit> {
        val docPath = "timetable_slots/$slotId"
        return try {
            requireUserId()
            require(slotId.isNotBlank())
            db.collection("timetable_slots").document(slotId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addGrade(
        family: Family,
        studentName: String,
        subject: String,
        assessmentTitle: String,
        score: Double,
        maxScore: Double,
        coefficient: Double,
        dateMillis: Long,
        teacherComment: String?
    ): Result<Unit> {
        var docPath = "grades"
        return try {
            val uid = requireUserId()
            val cleanStudent = studentName.trim().take(40).ifBlank { family.studentName.trim().take(40) }
            val cleanSubject = subject.trim().take(40)
            val cleanTitle = assessmentTitle.trim().take(100)
            val cleanComment = teacherComment?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
            require(cleanSubject.isNotEmpty()) { "La matière est requise." }
            require(cleanTitle.isNotEmpty()) { "L'intitulé de l'évaluation est requis." }

            val safeMax = maxScore.coerceIn(1.0, 100.0)
            val safeScore = score.coerceIn(0.0, safeMax)
            val safeCoeff = coefficient.coerceIn(0.5, 10.0)
            val members = family.memberUids.ifEmpty { listOf(uid) }.take(10)

            val docRef = db.collection("grades").document()
            docPath = docRef.path
            val payload = mapOf(
                "familyId" to family.id,
                "memberUids" to members,
                "createdBy" to uid,
                "studentName" to cleanStudent.takeIf { it.isNotEmpty() },
                "subject" to cleanSubject,
                "assessmentTitle" to cleanTitle,
                "score" to safeScore,
                "maxScore" to safeMax,
                "coefficient" to safeCoeff,
                "dateMillis" to dateMillis.coerceAtLeast(1L),
                "teacherComment" to cleanComment,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGrade(gradeId: String): Result<Unit> {
        val docPath = "grades/$gradeId"
        return try {
            requireUserId()
            require(gradeId.isNotBlank())
            db.collection("grades").document(gradeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addWeeklyGoal(
        family: Family,
        title: String,
        subject: String,
        targetCount: Int,
        rewardNote: String?
    ): Result<Unit> {
        var docPath = "weekly_goals"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanSubject = subject.trim().take(40).ifEmpty { "Général" }
            val cleanReward = rewardNote?.trim()?.take(100)?.takeIf { it.isNotEmpty() }
            require(cleanTitle.isNotEmpty()) { "Le titre de l'objectif est requis." }
            val safeTarget = targetCount.coerceIn(1, 30).toLong()
            val members = family.memberUids.ifEmpty { listOf(uid) }.take(10)

            val docRef = db.collection("weekly_goals").document()
            docPath = docRef.path
            val payload = mapOf(
                "familyId" to family.id,
                "memberUids" to members,
                "createdBy" to uid,
                "title" to cleanTitle,
                "subject" to cleanSubject,
                "targetCount" to safeTarget,
                "currentCount" to 0L,
                "rewardNote" to cleanReward,
                "weekLabel" to currentWeekLabel(),
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWeeklyGoalProgress(goal: WeeklyGoal, delta: Int): Result<Unit> {
        val docPath = "weekly_goals/${goal.id}"
        return try {
            requireUserId()
            require(goal.id.isNotBlank())
            val nextCount = (goal.currentCount + delta).coerceIn(0L, goal.targetCount)
            val completed = nextCount >= goal.targetCount
            db.collection("weekly_goals").document(goal.id).update(
                mapOf(
                    "currentCount" to nextCount,
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWeeklyGoal(goalId: String): Result<Unit> {
        val docPath = "weekly_goals/$goalId"
        return try {
            requireUserId()
            require(goalId.isNotBlank())
            db.collection("weekly_goals").document(goalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logFlowErrorIfSignedIn(
        uid: String,
        error: Throwable,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return (1..6).map { chars[random.nextInt(chars.length)] }.joinToString("")
    }

    private fun currentWeekLabel(): String {
        val cal = Calendar.getInstance()
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return "Semaine $week"
    }
}
