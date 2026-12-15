package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.DEFAULT_SCHOOL_SUBJECTS
import com.example.data.Family
import com.example.data.GradeEntry
import com.example.data.HomeworkPriority
import com.example.data.HomeworkTask
import com.example.data.ProfileRole
import com.example.data.ScoFamilleRepository
import com.example.data.SubjectSummary
import com.example.data.TimetableSlot
import com.example.data.UserProfile
import com.example.data.WeeklyGoal
import com.example.data.computeWeightedAverageOutOf20
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class FamilyWorkspaceData(
    val profile: UserProfile?,
    val families: List<Family>,
    val activeFamily: Family?,
    val homeworks: List<HomeworkTask>,
    val grades: List<GradeEntry>,
    val goals: List<WeeklyGoal>,
    val timetableSlots: List<TimetableSlot>,
    val subjectSummaries: List<SubjectSummary>,
    val overallAverageOutOf20: Double?
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScoFamilleViewModel(
    private val repository: ScoFamilleRepository,
    private val currentUserId: String,
    private val currentUserName: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedSubjectFilter = MutableStateFlow<String?>(null)
    val selectedSubjectFilter: StateFlow<String?> = _selectedSubjectFilter.asStateFlow()

    private val _selectedChildFilter = MutableStateFlow<String?>(null)
    val selectedChildFilter: StateFlow<String?> = _selectedChildFilter.asStateFlow()

    private val _selectedHomeworkId = MutableStateFlow<String?>(null)
    val selectedHomeworkId: StateFlow<String?> = _selectedHomeworkId.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Student PC/Tablet workspace Focus Timer (Pomodoro 25 min)
    private val _focusSecondsLeft = MutableStateFlow(25 * 60)
    val focusSecondsLeft: StateFlow<Int> = _focusSecondsLeft.asStateFlow()

    private val _isFocusRunning = MutableStateFlow(false)
    val isFocusRunning: StateFlow<Boolean> = _isFocusRunning.asStateFlow()

    private val _focusedHomeworkId = MutableStateFlow<String?>(null)
    val focusedHomeworkId: StateFlow<String?> = _focusedHomeworkId.asStateFlow()

    private var lastSyncedMemberKey: String? = null

    val workspaceState: StateFlow<UiState<FamilyWorkspaceData>> =
        combine(
            repository.observeUserProfile(currentUserId),
            repository.observeFamilies(currentUserId)
        ) { profile, families ->
            val activeFamily = families.firstOrNull { it.id == profile?.activeFamilyId }
                ?: families.firstOrNull()
            profile to Pair(families, activeFamily)
        }
            .flatMapLatest { (profile, famPair) ->
                val (families, activeFamily) = famPair
                if (activeFamily == null) {
                    flowOf(
                        FamilyWorkspaceData(
                            profile = profile,
                            families = families,
                            activeFamily = null,
                            homeworks = emptyList(),
                            grades = emptyList(),
                            goals = emptyList(),
                            timetableSlots = emptyList(),
                            subjectSummaries = emptyList(),
                            overallAverageOutOf20 = null
                        )
                    )
                } else {
                    syncFamilyMembersIfNeeded(activeFamily)
                    combine(
                        repository.observeHomeworks(activeFamily.id, currentUserId),
                        repository.observeGrades(activeFamily.id, currentUserId),
                        repository.observeWeeklyGoals(activeFamily.id, currentUserId),
                        repository.observeTimetableSlots(activeFamily.id, currentUserId)
                    ) { homeworks, grades, goals, timetableSlots ->
                        val summaries = computeSubjectSummaries(activeFamily.allSubjects, homeworks, grades)
                        val overallAvg = computeWeightedAverage(grades)
                        FamilyWorkspaceData(
                            profile = profile,
                            families = families,
                            activeFamily = activeFamily,
                            homeworks = homeworks,
                            grades = grades,
                            goals = goals,
                            timetableSlots = timetableSlots,
                            subjectSummaries = summaries,
                            overallAverageOutOf20 = overallAvg
                        )
                    }
                }
            }
            .asUiState("Impossible de synchroniser le foyer familial")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, currentUserName)
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (_isFocusRunning.value) {
                    val left = _focusSecondsLeft.value
                    if (left > 0) {
                        _focusSecondsLeft.value = left - 1
                    } else {
                        _isFocusRunning.value = false
                        _actionMessage.value = "Session Focus terminée ! Bravo !"
                    }
                }
            }
        }
    }

    private fun syncFamilyMembersIfNeeded(family: Family) {
        val key = "${family.id}:${family.memberUids.sorted().joinToString(",")}"
        if (family.memberUids.size > 1 && lastSyncedMemberKey != key) {
            lastSyncedMemberKey = key
            viewModelScope.launch {
                repository.syncMemberUidsAcrossFamilyDocs(family.id, family.memberUids)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectSubjectFilter(subject: String?) {
        _selectedSubjectFilter.value = if (_selectedSubjectFilter.value == subject) null else subject
    }

    fun selectChildFilter(childName: String?) {
        _selectedChildFilter.value = childName
    }

    fun selectHomework(homeworkId: String?) {
        _selectedHomeworkId.value = homeworkId
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun toggleFocusTimer(homeworkId: String? = null) {
        if (homeworkId != null && _focusedHomeworkId.value != homeworkId) {
            _focusedHomeworkId.value = homeworkId
        }
        _isFocusRunning.value = !_isFocusRunning.value
    }

    fun resetFocusTimer(minutes: Int = 25) {
        _isFocusRunning.value = false
        _focusSecondsLeft.value = minutes.coerceIn(5, 90) * 60
    }

    fun switchRole(role: ProfileRole, activeFamilyId: String?) {
        viewModelScope.launch {
            repository.updateUserRoleAndFamily(currentUserId, role, activeFamilyId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors du changement de profil." }
        }
    }

    fun switchFamily(familyId: String, currentRole: ProfileRole) {
        viewModelScope.launch {
            repository.updateUserRoleAndFamily(currentUserId, currentRole, familyId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors du changement de foyer." }
        }
    }

    fun createFamily(familyName: String, studentName: String, initialRole: ProfileRole) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createFamily(familyName, studentName, initialRole, currentUserName)
                .onSuccess { _actionMessage.value = "Foyer créé et synchronisé !" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Impossible de créer le foyer." }
            _isBusy.value = false
        }
    }

    fun joinFamily(code: String, initialRole: ProfileRole) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinFamilyByCode(code, initialRole, currentUserName)
                .onSuccess { _actionMessage.value = "Foyer rejoint ! Synchronisation active." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Code foyer invalide ou introuvable." }
            _isBusy.value = false
        }
    }

    fun addChildToFamily(family: Family, childName: String) {
        viewModelScope.launch {
            repository.addChildToFamily(family, childName)
                .onSuccess {
                    _selectedChildFilter.value = childName.trim().take(40)
                    _actionMessage.value = "${childName.trim()} ajouté(e) au suivi scolaire !"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Impossible d'ajouter cet enfant." }
        }
    }

    fun addSubjectToFamily(family: Family, subjectName: String) {
        viewModelScope.launch {
            repository.addSubjectToFamily(family, subjectName)
                .onSuccess { added -> _actionMessage.value = "Matière « $added » ajoutée au foyer !" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Impossible d'ajouter cette matière." }
        }
    }

    fun removeCustomSubjectFromFamily(family: Family, subjectName: String) {
        viewModelScope.launch {
            repository.removeCustomSubjectFromFamily(family, subjectName)
                .onSuccess { _actionMessage.value = "Matière « $subjectName » retirée." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Impossible de supprimer cette matière." }
        }
    }

    fun updateReminderSettings(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        deadlineAlertsEnabled: Boolean,
        advanceReminderHours: Int
    ) {
        viewModelScope.launch {
            repository.updateReminderSettings(
                uid = currentUserId,
                enabled = enabled,
                hour = hour,
                minute = minute,
                deadlineAlertsEnabled = deadlineAlertsEnabled,
                advanceReminderHours = advanceReminderHours
            )
                .onSuccess {
                    _actionMessage.value = if (enabled || deadlineAlertsEnabled) {
                        "Rappels mis à jour (%02d:%02d • alerte %dh avant)".format(hour, minute, advanceReminderHours)
                    } else {
                        "Rappels automatiques désactivés"
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Impossible de sauvegarder les rappels." }
        }
    }

    fun addHomework(
        family: Family,
        subject: String,
        title: String,
        notes: String?,
        dueDateMillis: Long,
        priority: HomeworkPriority,
        estimatedMinutes: Int
    ) {
        viewModelScope.launch {
            repository.addHomework(family, subject, title, notes, dueDateMillis, priority, estimatedMinutes)
                .onSuccess { _actionMessage.value = "Devoir ajouté et synchronisé" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de l'ajout du devoir." }
        }
    }

    fun toggleHomeworkCompleted(homework: HomeworkTask) {
        viewModelScope.launch {
            val nextDone = !homework.completed
            repository.toggleHomeworkCompleted(homework.id, nextDone)
                .onSuccess {
                    _actionMessage.value = if (nextDone) {
                        "Devoir marqué comme fait ✓"
                    } else {
                        "Devoir remis dans la liste à faire"
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur de mise à jour." }
        }
    }

    fun updateHomework(
        homeworkId: String,
        subject: String,
        title: String,
        notes: String?,
        dueDateMillis: Long,
        priority: HomeworkPriority,
        estimatedMinutes: Int
    ) {
        viewModelScope.launch {
            repository.updateHomework(
                homeworkId = homeworkId,
                subject = subject,
                title = title,
                notes = notes,
                dueDateMillis = dueDateMillis,
                priority = priority,
                estimatedMinutes = estimatedMinutes
            )
                .onSuccess { _actionMessage.value = "Devoir mis à jour !" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de la modification." }
        }
    }

    fun toggleHomeworkParentValidated(homework: HomeworkTask) {
        viewModelScope.launch {
            repository.toggleHomeworkParentValidated(homework.id, !homework.parentValidated)
                .onSuccess {
                    if (!homework.parentValidated) {
                        _actionMessage.value = "Devoir validé par le parent !"
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur de validation." }
        }
    }

    fun deleteHomework(homeworkId: String) {
        viewModelScope.launch {
            repository.deleteHomework(homeworkId)
                .onSuccess { _actionMessage.value = "Devoir supprimé" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de la suppression." }
        }
    }

    fun addGrade(
        family: Family,
        studentName: String,
        subject: String,
        assessmentTitle: String,
        score: Double,
        maxScore: Double,
        coefficient: Double,
        dateMillis: Long,
        teacherComment: String?
    ) {
        viewModelScope.launch {
            repository.addGrade(
                family = family,
                studentName = studentName,
                subject = subject,
                assessmentTitle = assessmentTitle,
                score = score,
                maxScore = maxScore,
                coefficient = coefficient,
                dateMillis = dateMillis,
                teacherComment = teacherComment
            )
                .onSuccess { _actionMessage.value = "Note enregistrée pour ${studentName.trim()} !" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de l'enregistrement." }
        }
    }

    fun deleteGrade(gradeId: String) {
        viewModelScope.launch {
            repository.deleteGrade(gradeId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de la suppression." }
        }
    }

    fun addWeeklyGoal(
        family: Family,
        title: String,
        subject: String,
        targetCount: Int,
        rewardNote: String?
    ) {
        viewModelScope.launch {
            repository.addWeeklyGoal(family, title, subject, targetCount, rewardNote)
                .onSuccess { _actionMessage.value = "Objectif de la semaine ajouté !" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de la création." }
        }
    }

    fun stepWeeklyGoal(goal: WeeklyGoal, delta: Int) {
        viewModelScope.launch {
            repository.updateWeeklyGoalProgress(goal, delta)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur de mise à jour." }
        }
    }

    fun deleteWeeklyGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteWeeklyGoal(goalId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de la suppression." }
        }
    }

    fun addTimetableSlot(
        family: Family,
        studentName: String,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        subject: String,
        room: String?,
        teacher: String?,
        note: String?
    ) {
        viewModelScope.launch {
            repository.addTimetableSlot(
                family = family,
                studentName = studentName,
                dayOfWeek = dayOfWeek,
                startMinutes = startMinutes,
                endMinutes = endMinutes,
                subject = subject,
                room = room,
                teacher = teacher,
                note = note
            )
                .onSuccess { _actionMessage.value = "Cours ajouté à l'emploi du temps !" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de l'ajout du cours." }
        }
    }

    fun updateTimetableSlot(
        slotId: String,
        studentName: String,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        subject: String,
        room: String?,
        teacher: String?,
        note: String?
    ) {
        viewModelScope.launch {
            repository.updateTimetableSlot(
                slotId = slotId,
                studentName = studentName,
                dayOfWeek = dayOfWeek,
                startMinutes = startMinutes,
                endMinutes = endMinutes,
                subject = subject,
                room = room,
                teacher = teacher,
                note = note
            )
                .onSuccess { _actionMessage.value = "Emploi du temps mis à jour !" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de la modification." }
        }
    }

    fun deleteTimetableSlot(slotId: String) {
        viewModelScope.launch {
            repository.deleteTimetableSlot(slotId)
                .onSuccess { _actionMessage.value = "Cours retiré de l'emploi du temps" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Erreur lors de la suppression." }
        }
    }

    private fun computeSubjectSummaries(
        knownSubjects: List<String>,
        homeworks: List<HomeworkTask>,
        grades: List<GradeEntry>
    ): List<SubjectSummary> {
        val allSubjects = (knownSubjects + homeworks.map { it.subject } + grades.map { it.subject })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        return allSubjects.mapNotNull { subject ->
            val subGrades = grades.filter { it.subject.equals(subject, ignoreCase = true) }
            val subPending = homeworks.count { it.subject.equals(subject, ignoreCase = true) && !it.completed }
            if (subGrades.isEmpty() && subPending == 0) {
                null
            } else {
                SubjectSummary(
                    subject = subject,
                    averageOutOf20 = computeWeightedAverage(subGrades),
                    gradeCount = subGrades.size,
                    pendingHomeworks = subPending
                )
            }
        }
    }

    private fun computeWeightedAverage(grades: List<GradeEntry>): Double? =
        computeWeightedAverageOutOf20(grades)

    private fun <T> Flow<T>.asUiState(fallbackError: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }

    private companion object {
        const val TAG = "ScoFamilleVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
