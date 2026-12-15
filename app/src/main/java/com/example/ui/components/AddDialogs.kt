package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_SCHOOL_SUBJECTS
import com.example.data.HomeworkPriority
import com.example.data.HomeworkTask
import com.example.data.SchoolDay
import com.example.data.TimetableSlot

private val SUGGESTED_EXTRA_SUBJECTS = listOf(
    "Physique-Chimie",
    "SVT",
    "Espagnol",
    "Allemand",
    "Philosophie",
    "Technologie",
    "Informatique",
    "Musique",
    "EPS"
)

@Composable
fun AddHomeworkDialog(
    availableSubjects: List<String>,
    initialHomework: HomeworkTask? = null,
    onAddCustomSubject: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (
        subject: String,
        title: String,
        notes: String?,
        dueDateMillis: Long,
        priority: HomeworkPriority,
        estimatedMinutes: Int
    ) -> Unit
) {
    var localAddedSubjects by remember { mutableStateOf<List<String>>(emptyList()) }
    val allSubjects = remember(availableSubjects, localAddedSubjects, initialHomework) {
        (availableSubjects + localAddedSubjects + listOfNotNull(initialHomework?.subject))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .ifEmpty { DEFAULT_SCHOOL_SUBJECTS }
    }

    var subject by remember(initialHomework) {
        mutableStateOf(initialHomework?.subject?.ifBlank { null } ?: allSubjects.first())
    }
    var showInlineAddSubject by remember { mutableStateOf(false) }
    var newSubjectDraft by remember { mutableStateOf("") }

    var title by remember(initialHomework) { mutableStateOf(initialHomework?.title ?: "") }
    var notes by remember(initialHomework) { mutableStateOf(initialHomework?.notes ?: "") }
    var dayOffset by remember(initialHomework) { mutableIntStateOf(if (initialHomework == null) 1 else -1) }
    var dueHour by remember(initialHomework) { mutableIntStateOf(18) }
    var priority by remember(initialHomework) {
        mutableStateOf(initialHomework?.priorityEnum ?: HomeworkPriority.NORMAL)
    }
    var estimatedMinutes by remember(initialHomework) {
        mutableIntStateOf((initialHomework?.estimatedMinutes?.toInt() ?: 25))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Assignment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (initialHomework == null) "Nouveau devoir" else "Modifier le devoir",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Matière", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    allSubjects.forEach { item ->
                        FilterChip(
                            selected = subject.equals(item, ignoreCase = true),
                            onClick = { subject = item },
                            label = { Text(item) }
                        )
                    }
                    AssistChip(
                        onClick = { showInlineAddSubject = !showInlineAddSubject },
                        leadingIcon = {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Matière") },
                        modifier = Modifier.testTag("dialog_inline_add_subject_chip")
                    )
                }

                AnimatedVisibility(
                    visible = showInlineAddSubject,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSubjectDraft,
                            onValueChange = { if (it.length <= 40) newSubjectDraft = it },
                            label = { Text("Nouvelle matière") },
                            placeholder = { Text("Ex : Espagnol") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dialog_inline_subject_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                val clean = newSubjectDraft.trim()
                                if (clean.isNotEmpty()) {
                                    onAddCustomSubject(clean)
                                    localAddedSubjects = localAddedSubjects + clean
                                    subject = clean
                                    newSubjectDraft = ""
                                    showInlineAddSubject = false
                                }
                            },
                            enabled = newSubjectDraft.trim().isNotEmpty(),
                            modifier = Modifier.testTag("dialog_inline_subject_confirm")
                        ) {
                            Text("OK")
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Intitulé du devoir") },
                    placeholder = { Text("Ex : Exercices 4 à 7 p. 52") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("homework_title_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 500) notes = it },
                    label = { Text("Précisions (optionnel)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Échéance & Heure limite", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (initialHomework != null) {
                        FilterChip(
                            selected = dayOffset == -1,
                            onClick = { dayOffset = -1 },
                            label = { Text("Actuelle") }
                        )
                    }
                    listOf(0 to "Aujourd'hui", 1 to "Demain", 2 to "Dans 2 j.", 7 to "Semaine pro.").forEach { (offset, label) ->
                        FilterChip(
                            selected = dayOffset == offset,
                            onClick = { dayOffset = offset },
                            label = { Text(label) }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = dayOffset >= 0,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(17, 18, 19, 20).forEach { h ->
                            FilterChip(
                                selected = dueHour == h,
                                onClick = { dueHour = h },
                                label = { Text("${h}h00") }
                            )
                        }
                    }
                }

                Text("Priorité & Durée", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeworkPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.labelFr) }
                        )
                    }
                    listOf(15, 25, 45).forEach { mins ->
                        FilterChip(
                            selected = estimatedMinutes == mins,
                            onClick = { estimatedMinutes = mins },
                            label = { Text("$mins min") }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Un rappel automatique sera programmé avant la date limite.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetDueMillis = if (dayOffset == -1 && initialHomework != null) {
                        initialHomework.dueDateMillis
                    } else {
                        DateFormatters.dayOffsetMillis(dayOffset.coerceAtLeast(0), dueHour)
                    }
                    onConfirm(
                        subject,
                        title.trim(),
                        notes.trim().takeIf { it.isNotEmpty() },
                        targetDueMillis,
                        priority,
                        estimatedMinutes
                    )
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_homework")
            ) {
                Text(if (initialHomework == null) "Ajouter" else "Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun AddTimetableSlotDialog(
    availableSubjects: List<String>,
    children: List<String>,
    initialChild: String,
    initialDayOfWeek: Int = 1,
    initialSlot: TimetableSlot? = null,
    onAddCustomSubject: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (
        studentName: String,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        subject: String,
        room: String?,
        teacher: String?,
        note: String?
    ) -> Unit
) {
    val cleanChildren = remember(children) { children.ifEmpty { listOf("Élève") } }
    var selectedChild by remember(initialSlot, initialChild, cleanChildren) {
        val candidate = initialSlot?.studentName?.takeIf { it.isNotBlank() } ?: initialChild
        mutableStateOf(cleanChildren.firstOrNull { it.equals(candidate, ignoreCase = true) } ?: cleanChildren.first())
    }

    var localAddedSubjects by remember { mutableStateOf<List<String>>(emptyList()) }
    val allSubjects = remember(availableSubjects, localAddedSubjects, initialSlot) {
        (availableSubjects + localAddedSubjects + listOfNotNull(initialSlot?.subject))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .ifEmpty { DEFAULT_SCHOOL_SUBJECTS }
    }

    var subject by remember(initialSlot) {
        mutableStateOf(initialSlot?.subject?.ifBlank { null } ?: allSubjects.first())
    }
    var showInlineAddSubject by remember { mutableStateOf(false) }
    var newSubjectDraft by remember { mutableStateOf("") }

    var dayOfWeek by remember(initialSlot, initialDayOfWeek) {
        mutableIntStateOf((initialSlot?.dayOfWeek?.toInt() ?: initialDayOfWeek).coerceIn(1, 6))
    }
    var startMinutes by remember(initialSlot) {
        mutableIntStateOf((initialSlot?.startMinutes?.toInt() ?: 8 * 60 + 30).coerceIn(360, 1320))
    }
    var endMinutes by remember(initialSlot) {
        val baseStart = (initialSlot?.startMinutes?.toInt() ?: 8 * 60 + 30).coerceIn(360, 1320)
        mutableIntStateOf((initialSlot?.endMinutes?.toInt() ?: (baseStart + 60)).coerceIn(baseStart + 15, 1380))
    }
    var room by remember(initialSlot) { mutableStateOf(initialSlot?.room ?: "") }
    var teacher by remember(initialSlot) { mutableStateOf(initialSlot?.teacher ?: "") }
    var note by remember(initialSlot) { mutableStateOf(initialSlot?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (initialSlot == null) "Nouveau cours" else "Modifier le cours",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (cleanChildren.size > 1) {
                    Text("Élève", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cleanChildren.forEach { child ->
                            FilterChip(
                                selected = selectedChild.equals(child, ignoreCase = true),
                                onClick = { selectedChild = child },
                                label = { Text(child) }
                            )
                        }
                    }
                }

                Text("Jour de la semaine", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SchoolDay.entries.forEach { day ->
                        FilterChip(
                            selected = dayOfWeek == day.dayNumber,
                            onClick = { dayOfWeek = day.dayNumber },
                            label = { Text(day.shortFr) }
                        )
                    }
                }

                Text("Matière", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    allSubjects.forEach { item ->
                        FilterChip(
                            selected = subject.equals(item, ignoreCase = true),
                            onClick = { subject = item },
                            label = { Text(item) }
                        )
                    }
                    AssistChip(
                        onClick = { showInlineAddSubject = !showInlineAddSubject },
                        leadingIcon = {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Matière") }
                    )
                }

                AnimatedVisibility(
                    visible = showInlineAddSubject,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSubjectDraft,
                            onValueChange = { if (it.length <= 40) newSubjectDraft = it },
                            label = { Text("Nouvelle matière") },
                            placeholder = { Text("Ex : SVT, Musique") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                val clean = newSubjectDraft.trim()
                                if (clean.isNotEmpty()) {
                                    onAddCustomSubject(clean)
                                    localAddedSubjects = localAddedSubjects + clean
                                    subject = clean
                                    newSubjectDraft = ""
                                    showInlineAddSubject = false
                                }
                            },
                            enabled = newSubjectDraft.trim().isNotEmpty()
                        ) {
                            Text("OK")
                        }
                    }
                }

                Text("Horaire du cours", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        8 * 60,
                        8 * 60 + 30,
                        9 * 60 + 30,
                        10 * 60 + 30,
                        13 * 60 + 30,
                        14 * 60 + 30,
                        15 * 60 + 30
                    ).forEach { presetStart ->
                        FilterChip(
                            selected = startMinutes == presetStart,
                            onClick = {
                                val prevDur = (endMinutes - startMinutes).coerceAtLeast(45)
                                startMinutes = presetStart
                                endMinutes = (presetStart + prevDur).coerceIn(presetStart + 15, 1380)
                            },
                            label = { Text(DateFormatters.formatMinutesOfDay(presetStart)) }
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Début", style = MaterialTheme.typography.labelMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val nextStart = (startMinutes - 15).coerceAtLeast(360)
                                        val dur = (endMinutes - startMinutes).coerceAtLeast(15)
                                        startMinutes = nextStart
                                        endMinutes = (nextStart + dur).coerceIn(nextStart + 15, 1380)
                                    },
                                    enabled = startMinutes > 360
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Reculer le début de 15 min")
                                }
                                Text(
                                    text = DateFormatters.formatMinutesOfDay(startMinutes),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = {
                                        val nextStart = (startMinutes + 15).coerceAtMost(1320)
                                        val dur = (endMinutes - startMinutes).coerceAtLeast(15)
                                        startMinutes = nextStart
                                        endMinutes = (nextStart + dur).coerceIn(nextStart + 15, 1380)
                                    },
                                    enabled = startMinutes < 1320
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Avancer le début de 15 min")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Fin (${DateFormatters.formatSlotDuration(endMinutes - startMinutes)})", style = MaterialTheme.typography.labelMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        endMinutes = (endMinutes - 15).coerceAtLeast(startMinutes + 15)
                                    },
                                    enabled = endMinutes > startMinutes + 15
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Réduire de 15 min")
                                }
                                Text(
                                    text = DateFormatters.formatMinutesOfDay(endMinutes),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = {
                                        endMinutes = (endMinutes + 15).coerceAtMost(1380)
                                    },
                                    enabled = endMinutes < 1380
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Allonger de 15 min")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(45 to "45 min", 55 to "55 min", 60 to "1h", 90 to "1h30", 120 to "2h").forEach { (dur, label) ->
                                val isDurSelected = (endMinutes - startMinutes) == dur
                                FilterChip(
                                    selected = isDurSelected,
                                    onClick = {
                                        endMinutes = (startMinutes + dur).coerceIn(startMinutes + 15, 1380)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { if (it.length <= 40) room = it },
                        label = { Text("Salle") },
                        placeholder = { Text("Ex : B12") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timetable_dialog_room_input")
                    )
                    OutlinedTextField(
                        value = teacher,
                        onValueChange = { if (it.length <= 60) teacher = it },
                        label = { Text("Professeur") },
                        placeholder = { Text("Ex : Mme Martin") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("timetable_dialog_teacher_input")
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 150) note = it },
                    label = { Text("Matériel / note (optionnel)") },
                    placeholder = { Text("Ex : Tenue de sport, calculatrice...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("timetable_dialog_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        selectedChild,
                        dayOfWeek,
                        startMinutes,
                        endMinutes,
                        subject,
                        room.trim().takeIf { it.isNotEmpty() },
                        teacher.trim().takeIf { it.isNotEmpty() },
                        note.trim().takeIf { it.isNotEmpty() }
                    )
                },
                enabled = subject.trim().isNotEmpty() && endMinutes > startMinutes,
                modifier = Modifier.testTag("confirm_add_timetable_slot")
            ) {
                Text(if (initialSlot == null) "Ajouter" else "Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun AddGradeDialog(
    availableSubjects: List<String>,
    children: List<String>,
    initialChild: String,
    onAddCustomSubject: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (
        studentName: String,
        subject: String,
        assessmentTitle: String,
        score: Double,
        maxScore: Double,
        coefficient: Double,
        teacherComment: String?
    ) -> Unit
) {
    val cleanChildren = remember(children, initialChild) {
        (children + initialChild).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    var localAddedSubjects by remember { mutableStateOf<List<String>>(emptyList()) }
    val allSubjects = remember(availableSubjects, localAddedSubjects) {
        (availableSubjects + localAddedSubjects)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .ifEmpty { DEFAULT_SCHOOL_SUBJECTS }
    }

    var selectedChild by remember(initialChild) {
        mutableStateOf(initialChild.ifBlank { cleanChildren.firstOrNull().orEmpty() })
    }
    var subject by remember { mutableStateOf(allSubjects.first()) }
    var showInlineAddSubject by remember { mutableStateOf(false) }
    var newSubjectDraft by remember { mutableStateOf("") }

    var assessmentTitle by remember { mutableStateOf("") }
    var scoreText by remember { mutableStateOf("") }
    var maxScore by remember { mutableStateOf(20.0) }
    var coefficient by remember { mutableStateOf(1.0) }
    var comment by remember { mutableStateOf("") }

    val parsedScore = scoreText.replace(',', '.').toDoubleOrNull()
    val isScoreValid = parsedScore != null && parsedScore >= 0.0 && parsedScore <= maxScore

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Grade,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Ajouter une note", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (cleanChildren.isNotEmpty()) {
                    Text("Enfant", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cleanChildren.forEach { child ->
                            FilterChip(
                                selected = selectedChild.equals(child, ignoreCase = true),
                                onClick = { selectedChild = child },
                                label = { Text(child) }
                            )
                        }
                    }
                }

                Text("Matière", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    allSubjects.forEach { item ->
                        FilterChip(
                            selected = subject.equals(item, ignoreCase = true),
                            onClick = { subject = item },
                            label = { Text(item) }
                        )
                    }
                    AssistChip(
                        onClick = { showInlineAddSubject = !showInlineAddSubject },
                        leadingIcon = {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Matière") }
                    )
                }

                AnimatedVisibility(
                    visible = showInlineAddSubject,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSubjectDraft,
                            onValueChange = { if (it.length <= 40) newSubjectDraft = it },
                            label = { Text("Nouvelle matière") },
                            placeholder = { Text("Ex : SVT") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                val clean = newSubjectDraft.trim()
                                if (clean.isNotEmpty()) {
                                    onAddCustomSubject(clean)
                                    localAddedSubjects = localAddedSubjects + clean
                                    subject = clean
                                    newSubjectDraft = ""
                                    showInlineAddSubject = false
                                }
                            },
                            enabled = newSubjectDraft.trim().isNotEmpty()
                        ) {
                            Text("OK")
                        }
                    }
                }

                OutlinedTextField(
                    value = assessmentTitle,
                    onValueChange = { if (it.length <= 100) assessmentTitle = it },
                    label = { Text("Évaluation / Contrôle") },
                    placeholder = { Text("Ex : Contrôle Fractions") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grade_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it.take(6) },
                        label = { Text("Note obtenue") },
                        placeholder = { Text("16.5") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grade_score_input")
                    )
                    OutlinedTextField(
                        value = if (maxScore == 20.0) "20" else "10",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Barème") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = maxScore == 20.0,
                        onClick = { maxScore = 20.0 },
                        label = { Text("Sur 20") }
                    )
                    FilterChip(
                        selected = maxScore == 10.0,
                        onClick = { maxScore = 10.0 },
                        label = { Text("Sur 10") }
                    )
                    listOf(0.5, 1.0, 2.0, 3.0).forEach { coeff ->
                        FilterChip(
                            selected = coefficient == coeff,
                            onClick = { coefficient = coeff },
                            label = { Text("Coeff $coeff") }
                        )
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 300) comment = it },
                    label = { Text("Appréciation (optionnel)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedScore != null) {
                        onConfirm(
                            selectedChild.ifBlank { cleanChildren.firstOrNull().orEmpty() },
                            subject,
                            assessmentTitle.trim(),
                            parsedScore,
                            maxScore,
                            coefficient,
                            comment.trim().takeIf { it.isNotEmpty() }
                        )
                    }
                },
                enabled = assessmentTitle.trim().isNotEmpty() && isScoreValid,
                modifier = Modifier.testTag("confirm_add_grade")
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun AddSubjectDialog(
    existingSubjects: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (subjectName: String) -> Unit
) {
    var subjectName by remember { mutableStateOf("") }
    val suggestions = remember(existingSubjects) {
        SUGGESTED_EXTRA_SUBJECTS.filter { s ->
            existingSubjects.none { it.equals(s, ignoreCase = true) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Ajouter une matière", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Ajoutez une matière scolaire partagée pour les devoirs, les notes et les objectifs du foyer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (suggestions.isNotEmpty()) {
                    Text("Suggestions rapides", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { item ->
                            FilterChip(
                                selected = subjectName.equals(item, ignoreCase = true),
                                onClick = { subjectName = item },
                                label = { Text(item) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = subjectName,
                    onValueChange = { if (it.length <= 40) subjectName = it },
                    label = { Text("Nom de la matière") },
                    placeholder = { Text("Ex : Physique-Chimie, SVT...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_subject_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(subjectName.trim()) },
                enabled = subjectName.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_subject")
            ) {
                Text("Ajouter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun AddChildDialog(
    onDismiss: () -> Unit,
    onConfirm: (childName: String) -> Unit
) {
    var childName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.PersonAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Ajouter un enfant", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Suivez séparément les notes et la progression de chaque enfant du foyer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = childName,
                    onValueChange = { if (it.length <= 40) childName = it },
                    label = { Text("Prénom de l'enfant") },
                    placeholder = { Text("Ex : Emma") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_child_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(childName.trim()) },
                enabled = childName.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_child")
            ) {
                Text("Ajouter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun AddWeeklyGoalDialog(
    availableSubjects: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, subject: String, targetCount: Int, rewardNote: String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Général") }
    var targetCount by remember { mutableIntStateOf(3) }
    var rewardNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Flag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Objectif de la semaine", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Objectif") },
                    placeholder = { Text("Ex : Lire 20 min chaque soir") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_title_input")
                )

                Text("Matière associée", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("Général") + availableSubjects).distinct().forEach { item ->
                        FilterChip(
                            selected = subject == item,
                            onClick = { subject = item },
                            label = { Text(item) }
                        )
                    }
                }

                Text("Nombre de séances cette semaine : $targetCount", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3, 5, 7).forEach { count ->
                        FilterChip(
                            selected = targetCount == count,
                            onClick = { targetCount = count },
                            label = { Text("${count}×") }
                        )
                    }
                }

                OutlinedTextField(
                    value = rewardNote,
                    onValueChange = { if (it.length <= 100) rewardNote = it },
                    label = { Text("Mot d'encouragement / récompense (optionnel)") },
                    placeholder = { Text("Ex : Soirée cinéma vendredi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        title.trim(),
                        subject,
                        targetCount,
                        rewardNote.trim().takeIf { it.isNotEmpty() }
                    )
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_goal")
            ) {
                Text("Créer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
