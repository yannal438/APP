package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

val DEFAULT_SCHOOL_SUBJECTS = listOf(
    "Mathématiques",
    "Français",
    "Histoire-Géo",
    "Anglais",
    "Sciences",
    "Autre"
)

enum class ProfileRole(val labelFr: String, val subtitleFr: String) {
    PARENT("Parent", "Tableau de bord simplifié"),
    STUDENT("Élève", "Espace de travail & devoirs");

    companion object {
        fun fromRaw(raw: String?): ProfileRole =
            entries.firstOrNull { it.name == raw } ?: PARENT
    }
}

enum class HomeworkPriority(val labelFr: String) {
    HIGH("Urgent"),
    NORMAL("Normal"),
    LOW("À l'avance");

    companion object {
        fun fromRaw(raw: String?): HomeworkPriority =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class AppTab(val labelFr: String) {
    HOME("Accueil"),
    HOMEWORKS("Devoirs"),
    TIMETABLE("Emploi"),
    GRADES("Notes"),
    GOALS("Objectifs"),
    REMINDERS("Rappels")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val activeRole: String = ProfileRole.PARENT.name,
    val activeFamilyId: String? = null,
    val remindersEnabled: Boolean = true,
    val reminderHour: Long = 17L,
    val reminderMinute: Long = 30L,
    val deadlineAlertsEnabled: Boolean = true,
    val advanceReminderHours: Long = 24L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: ProfileRole
        get() = ProfileRole.fromRaw(activeRole)
}

@Keep
@IgnoreExtraProperties
data class Family(
    @DocumentId val id: String = "",
    val name: String = "",
    val studentName: String = "",
    val childrenNames: List<String> = emptyList(),
    val customSubjects: List<String> = emptyList(),
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val inviteCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val allChildren: List<String>
        get() = (listOf(studentName) + childrenNames)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

    val allSubjects: List<String>
        get() = (DEFAULT_SCHOOL_SUBJECTS + customSubjects)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
}

@Keep
@IgnoreExtraProperties
data class FamilyInvite(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val familyName: String = "",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeworkTask(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdBy: String = "",
    val subject: String = "",
    val title: String = "",
    val notes: String? = null,
    val dueDateMillis: Long = 0L,
    val priority: String = HomeworkPriority.NORMAL.name,
    val completed: Boolean = false,
    val parentValidated: Boolean = false,
    val estimatedMinutes: Long = 20L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val priorityEnum: HomeworkPriority
        get() = HomeworkPriority.fromRaw(priority)
}

@Keep
@IgnoreExtraProperties
data class GradeEntry(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdBy: String = "",
    val studentName: String? = null,
    val subject: String = "",
    val assessmentTitle: String = "",
    val score: Double = 0.0,
    val maxScore: Double = 20.0,
    val coefficient: Double = 1.0,
    val dateMillis: Long = 0L,
    val teacherComment: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val normalizedOutOf20: Double
        get() = if (maxScore > 0.0) (score / maxScore) * 20.0 else 0.0

    fun resolvedChildName(defaultStudentName: String): String =
        studentName?.trim()?.takeIf { it.isNotEmpty() } ?: defaultStudentName.trim()

    fun belongsToChild(childName: String, defaultStudentName: String): Boolean =
        resolvedChildName(defaultStudentName).equals(childName.trim(), ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class WeeklyGoal(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdBy: String = "",
    val title: String = "",
    val subject: String = "",
    val targetCount: Long = 3L,
    val currentCount: Long = 0L,
    val rewardNote: String? = null,
    val weekLabel: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimetableSlot(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val memberUids: List<String> = emptyList(),
    val createdBy: String = "",
    val studentName: String? = null,
    val dayOfWeek: Long = 1L,
    val startMinutes: Long = 8L * 60L,
    val endMinutes: Long = 9L * 60L,
    val subject: String = "",
    val room: String? = null,
    val teacher: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val durationMinutes: Int
        get() = (endMinutes - startMinutes).toInt().coerceAtLeast(15)

    fun resolvedChildName(defaultStudentName: String): String =
        studentName?.trim()?.takeIf { it.isNotEmpty() } ?: defaultStudentName.trim()

    fun belongsToChild(childName: String, defaultStudentName: String): Boolean =
        resolvedChildName(defaultStudentName).equals(childName.trim(), ignoreCase = true)
}

enum class SchoolDay(val dayNumber: Int, val shortFr: String, val fullFr: String) {
    MONDAY(1, "Lun", "Lundi"),
    TUESDAY(2, "Mar", "Mardi"),
    WEDNESDAY(3, "Mer", "Mercredi"),
    THURSDAY(4, "Jeu", "Jeudi"),
    FRIDAY(5, "Ven", "Vendredi"),
    SATURDAY(6, "Sam", "Samedi");

    companion object {
        fun fromDayNumber(day: Int): SchoolDay =
            entries.firstOrNull { it.dayNumber == day } ?: MONDAY
    }
}

data class SubjectSummary(
    val subject: String,
    val averageOutOf20: Double?,
    val gradeCount: Int,
    val pendingHomeworks: Int
)

fun computeWeightedAverageOutOf20(grades: List<GradeEntry>): Double? {
    if (grades.isEmpty()) return null
    val totalWeight = grades.sumOf { it.coefficient.coerceAtLeast(0.5) }
    if (totalWeight <= 0.0) return null
    val weightedSum = grades.sumOf { it.normalizedOutOf20 * it.coefficient.coerceAtLeast(0.5) }
    return weightedSum / totalWeight
}

