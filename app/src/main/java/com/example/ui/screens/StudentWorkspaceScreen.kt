package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HomeworkPriority
import com.example.data.HomeworkTask
import com.example.data.SchoolDay
import com.example.data.TimetableSlot
import com.example.data.WeeklyGoal
import com.example.ui.FamilyWorkspaceData
import com.example.ui.components.AnimatedRoundedProgressBar
import com.example.ui.components.DateFormatters
import com.example.ui.theme.subjectAccentColor

@Composable
fun StudentWorkspaceScreen(
    data: FamilyWorkspaceData,
    isWideLayout: Boolean,
    selectedSubjectFilter: String?,
    selectedHomeworkId: String?,
    focusSecondsLeft: Int,
    isFocusRunning: Boolean,
    onSelectSubjectFilter: (String?) -> Unit,
    onSelectHomework: (String?) -> Unit,
    onToggleHomework: (HomeworkTask) -> Unit,
    onToggleFocusTimer: (String?) -> Unit,
    onResetFocusTimer: (Int) -> Unit,
    onStepGoal: (WeeklyGoal, Int) -> Unit,
    onOpenAddHomework: () -> Unit,
    onOpenAddGrade: () -> Unit,
    onOpenAddSubject: () -> Unit,
    onOpenTimetable: () -> Unit
) {
    val family = data.activeFamily ?: return
    val filteredHomeworks = data.homeworks.filter { hw ->
        selectedSubjectFilter == null || hw.subject.equals(selectedSubjectFilter, ignoreCase = true)
    }
    val activeTask = filteredHomeworks.firstOrNull { it.id == selectedHomeworkId }
        ?: filteredHomeworks.firstOrNull { !it.completed }
        ?: filteredHomeworks.firstOrNull()

    if (isWideLayout) {
        // Desktop / Tablet Split Workspace
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left Pane: Tasks & Subject Filter
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StudentWorkspaceHeader(
                    studentName = family.studentName,
                    pendingCount = data.homeworks.count { !it.completed },
                    onOpenAddHomework = onOpenAddHomework,
                    onOpenAddGrade = onOpenAddGrade
                )
                SubjectFilterRow(
                    subjects = family.allSubjects,
                    selectedSubject = selectedSubjectFilter,
                    onSelectSubject = onSelectSubjectFilter,
                    onOpenAddSubject = onOpenAddSubject
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (filteredHomeworks.isEmpty()) {
                        item {
                            EmptyStudentHomeworkCard(onOpenAddHomework = onOpenAddHomework)
                        }
                    } else {
                        items(filteredHomeworks, key = { it.id }) { hw ->
                            StudentHomeworkItem(
                                homework = hw,
                                selected = activeTask?.id == hw.id,
                                onSelect = { onSelectHomework(hw.id) },
                                onToggleComplete = { onToggleHomework(hw) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }

            // Right Pane: Study Focus Panel + Selected Homework Detail + Weekly Goals
            LazyColumn(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    FocusTimerWorkspaceCard(
                        activeTask = activeTask,
                        focusSecondsLeft = focusSecondsLeft,
                        isFocusRunning = isFocusRunning,
                        onToggleTimer = { onToggleFocusTimer(activeTask?.id) },
                        onResetTimer = { mins -> onResetFocusTimer(mins) },
                        onMarkDone = { activeTask?.let(onToggleHomework) }
                    )
                }
                item {
                    StudentTodayTimetableCard(
                        slots = data.timetableSlots,
                        studentName = family.studentName,
                        onOpenTimetable = onOpenTimetable
                    )
                }
                item {
                    StudentWeeklyGoalsSection(
                        goals = data.goals,
                        onStepGoal = onStepGoal
                    )
                }
            }
        }
    } else {
        // Mobile Student Workspace
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                StudentWorkspaceHeader(
                    studentName = family.studentName,
                    pendingCount = data.homeworks.count { !it.completed },
                    onOpenAddHomework = onOpenAddHomework,
                    onOpenAddGrade = onOpenAddGrade
                )
            }
            item {
                FocusTimerWorkspaceCard(
                    activeTask = activeTask,
                    focusSecondsLeft = focusSecondsLeft,
                    isFocusRunning = isFocusRunning,
                    onToggleTimer = { onToggleFocusTimer(activeTask?.id) },
                    onResetTimer = { mins -> onResetFocusTimer(mins) },
                    onMarkDone = { activeTask?.let(onToggleHomework) }
                )
            }
            item {
                SubjectFilterRow(
                    subjects = family.allSubjects,
                    selectedSubject = selectedSubjectFilter,
                    onSelectSubject = onSelectSubjectFilter,
                    onOpenAddSubject = onOpenAddSubject
                )
            }
            if (filteredHomeworks.isEmpty()) {
                item { EmptyStudentHomeworkCard(onOpenAddHomework = onOpenAddHomework) }
            } else {
                items(filteredHomeworks, key = { it.id }) { hw ->
                    StudentHomeworkItem(
                        homework = hw,
                        selected = activeTask?.id == hw.id,
                        onSelect = { onSelectHomework(hw.id) },
                        onToggleComplete = { onToggleHomework(hw) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
            item {
                StudentTodayTimetableCard(
                    slots = data.timetableSlots,
                    studentName = family.studentName,
                    onOpenTimetable = onOpenTimetable
                )
            }
            item {
                StudentWeeklyGoalsSection(
                    goals = data.goals,
                    onStepGoal = onStepGoal
                )
            }
        }
    }
}

@Composable
private fun StudentWorkspaceHeader(
    studentName: String,
    pendingCount: Int,
    onOpenAddHomework: () -> Unit,
    onOpenAddGrade: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Espace de $studentName",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = if (pendingCount == 0) {
                    "Tous les devoirs sont faits !"
                } else {
                    "$pendingCount devoir${if (pendingCount > 1) "s" else ""} au programme"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = onOpenAddGrade,
                modifier = Modifier.height(44.dp)
            ) {
                Text("+ Note")
            }
            Button(
                onClick = onOpenAddHomework,
                modifier = Modifier
                    .height(44.dp)
                    .testTag("student_add_homework_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Devoir")
            }
        }
    }
}

@Composable
private fun SubjectFilterRow(
    subjects: List<String>,
    selectedSubject: String?,
    onSelectSubject: (String?) -> Unit,
    onOpenAddSubject: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = selectedSubject == null,
            onClick = { onSelectSubject(null) },
            label = { Text("Toutes") }
        )
        subjects.forEach { subject ->
            FilterChip(
                selected = selectedSubject.equals(subject, ignoreCase = true),
                onClick = { onSelectSubject(subject) },
                label = { Text(subject) }
            )
        }
        AssistChip(
            onClick = onOpenAddSubject,
            leadingIcon = {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text("Matière") }
        )
    }
}

@Composable
private fun StudentHomeworkItem(
    homework: HomeworkTask,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggleComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = subjectAccentColor(homework.subject)
    val (dueLabel, isLate) = DateFormatters.formatDueBadge(homework.dueDateMillis)
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200),
        label = "student_hw_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(200),
        label = "student_hw_border"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (homework.completed) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "student_check_scale"
    )

    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor
        ),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("student_toggle_hw_${homework.id}")
            ) {
                Icon(
                    imageVector = if (homework.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (homework.completed) "Marquer à faire" else "Marquer terminé",
                    tint = if (homework.completed) MaterialTheme.colorScheme.tertiary else accent,
                    modifier = Modifier
                        .size(26.dp)
                        .scale(checkScale)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = homework.subject,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    if (homework.priorityEnum == HomeworkPriority.HIGH && !homework.completed) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Urgent",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (homework.parentValidated) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Validé parent",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = homework.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (homework.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (homework.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dueLabel • ~${homework.estimatedMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLate && !homework.completed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FocusTimerWorkspaceCard(
    activeTask: HomeworkTask?,
    focusSecondsLeft: Int,
    isFocusRunning: Boolean,
    onToggleTimer: () -> Unit,
    onResetTimer: (Int) -> Unit,
    onMarkDone: () -> Unit
) {
    val totalSeconds = ((activeTask?.estimatedMinutes?.toInt() ?: 25).coerceIn(5, 60)) * 60
    val rawProgress = (focusSecondsLeft.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = 220f),
        label = "focus_arc_progress"
    )
    val ringColor by animateColorAsState(
        targetValue = if (isFocusRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
        animationSpec = tween(250),
        label = "focus_ring_color"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val infiniteTransition = rememberInfiniteTransition(label = "focus_pulse")
    val pulseRadiusFactor by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "focus_pulse_scale"
    )

    val focusCardBg by animateColorAsState(
        targetValue = if (isFocusRunning) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(280),
        label = "focus_card_bg"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = focusCardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFocusRunning) 4.dp else 1.dp),
        border = if (isFocusRunning) BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)) else null,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = ringColor
                    )
                    Text(
                        text = if (isFocusRunning) "Atelier Focus • En cours" else "Atelier Focus",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (activeTask?.completed == true) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Devoir terminé ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(102.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (isFocusRunning) {
                            drawCircle(
                                color = ringColor.copy(alpha = 0.14f),
                                radius = (size.minDimension / 2f) * pulseRadiusFactor
                            )
                        }
                        val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(ringColor.copy(alpha = 0.72f), ringColor)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = stroke
                        )
                    }
                    Text(
                        text = DateFormatters.formatCountdown(focusSecondsLeft),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold
                    )
                }

                AnimatedContent(
                    targetState = activeTask?.id ?: "free",
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    },
                    modifier = Modifier.weight(1f),
                    label = "focus_active_task"
                ) { _ ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeTask?.title ?: "Sélectionnez un devoir pour travailler dessus",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeTask != null && !activeTask.notes.isNullOrBlank()) {
                            Text(
                                text = activeTask.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = activeTask?.subject ?: "Session libre 25 min",
                            style = MaterialTheme.typography.labelMedium,
                            color = ringColor
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !isFocusRunning,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 25, 45).forEach { mins ->
                        FilterChip(
                            selected = focusSecondsLeft == mins * 60,
                            onClick = { onResetTimer(mins) },
                            label = { Text("$mins min") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleTimer,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("focus_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isFocusRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isFocusRunning) "Pause" else "Démarrer")
                }

                OutlinedButton(
                    onClick = { onResetTimer(activeTask?.estimatedMinutes?.toInt() ?: 25) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("focus_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Réinitialiser")
                }

                if (activeTask != null && !activeTask.completed) {
                    FilledTonalButton(
                        onClick = onMarkDone,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Terminer ✓")
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentWeeklyGoalsSection(
    goals: List<WeeklyGoal>,
    onStepGoal: (WeeklyGoal, Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Objectifs de la semaine",
                style = MaterialTheme.typography.titleMedium
            )
            if (goals.isEmpty()) {
                Text(
                    text = "Aucun objectif défini pour cette semaine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                goals.forEach { goal ->
                    val ratio = if (goal.targetCount > 0) {
                        (goal.currentCount.toFloat() / goal.targetCount.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = goal.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${goal.currentCount}/${goal.targetCount} • ${goal.subject}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!goal.completed) {
                                FilledTonalButton(
                                    onClick = { onStepGoal(goal, 1) },
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text("+1 séance")
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Atteint ✓",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        AnimatedRoundedProgressBar(
                            targetProgress = ratio,
                            color = if (goal.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            height = 6.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStudentHomeworkCard(onOpenAddHomework: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = "Aucun devoir dans cette matière",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Ajoutez un devoir pour planifier votre session d'étude et le synchroniser avec vos parents.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onOpenAddHomework) {
                Text("Ajouter un devoir")
            }
        }
    }
}

@Composable
private fun StudentTodayTimetableCard(
    slots: List<TimetableSlot>,
    studentName: String,
    onOpenTimetable: () -> Unit
) {
    val (todayDay, _) = DateFormatters.currentSchoolDayAndMinutes()
    val targetDay = if (todayDay in 1..6) todayDay else 1
    val daySlots = slots
        .filter { it.belongsToChild(studentName, studentName) && it.dayOfWeek.toInt() == targetDay }
        .sortedBy { it.startMinutes }

    Card(
        onClick = onOpenTimetable,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_timetable_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Emploi du temps • ${SchoolDay.fromDayNumber(targetDay).fullFr}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "Ouvrir",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (daySlots.isEmpty()) {
                Text(
                    text = "Aucun cours renseigné pour cette journée. Touchez pour consulter ou compléter la semaine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    daySlots.forEach { slot ->
                        val accent = subjectAccentColor(slot.subject)
                        Surface(
                            color = accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${DateFormatters.formatMinutesOfDay(slot.startMinutes.toInt())} - ${DateFormatters.formatMinutesOfDay(slot.endMinutes.toInt())}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = slot.subject,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!slot.room.isNullOrBlank()) {
                                    Text(
                                        text = slot.room,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
