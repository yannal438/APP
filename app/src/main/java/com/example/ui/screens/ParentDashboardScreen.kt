package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppTab
import com.example.data.HomeworkTask
import com.example.data.SchoolDay
import com.example.data.TimetableSlot
import com.example.data.WeeklyGoal
import com.example.ui.FamilyWorkspaceData
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.AnimatedRoundedProgressBar
import com.example.ui.components.ChildAvatarBadge
import com.example.ui.components.DateFormatters
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.subjectAccentColor

@Composable
fun ParentDashboardScreen(
    data: FamilyWorkspaceData,
    isWideLayout: Boolean,
    onOpenAddHomework: () -> Unit,
    onOpenAddGrade: () -> Unit,
    onOpenAddGoal: () -> Unit,
    onValidateHomework: (HomeworkTask) -> Unit,
    onToggleHomework: (HomeworkTask) -> Unit,
    onStepGoal: (WeeklyGoal, Int) -> Unit,
    onNavigateTab: (AppTab) -> Unit
) {
    val family = data.activeFamily ?: return
    val pendingHomeworks = data.homeworks.filter { !it.completed }
    val awaitingValidation = data.homeworks.filter { it.completed && !it.parentValidated }
    val totalHomeworks = data.homeworks.size
    val completedCount = data.homeworks.count { it.completed }
    val completionRatio = if (totalHomeworks > 0) completedCount.toFloat() / totalHomeworks else 0f
    val remindersActive = data.profile?.remindersEnabled ?: true

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Parent Summary Card
        item {
            StaggeredEntrance(delayMillis = 0) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ChildAvatarBadge(
                                            name = family.studentName,
                                            size = 22.dp,
                                            selected = true
                                        )
                                        Text(
                                            text = "Espace Parent • ${family.studentName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                                Text(
                                    text = if (pendingHomeworks.isEmpty()) {
                                        "Tout est à jour pour ${family.studentName}"
                                    } else {
                                        "${pendingHomeworks.size} devoir${if (pendingHomeworks.size > 1) "s" else ""} en cours"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Synchronisé avec l'espace élève (${family.memberUids.size} appareil${if (family.memberUids.size > 1) "s" else ""} / foyer ${family.inviteCode})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (totalHomeworks > 0) {
                                    AnimatedRoundedProgressBar(
                                        targetProgress = completionRatio,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        height = 8.dp
                                    )
                                    Text(
                                        text = "$completedCount / $totalHomeworks devoirs terminés cette semaine",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (totalHomeworks > 0) {
                                AnimatedCircularProgressRing(
                                    targetProgress = completionRatio,
                                    centerText = "${(completionRatio * 100).toInt()}%",
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    size = 66.dp,
                                    strokeWidth = 7.dp
                                )
                            }

                            if (isWideLayout) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_hero_workspace),
                                    contentDescription = "Illustration suivi scolaire",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 160.dp, height = 106.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // KPI Row (3 crisp cards)
        item {
            StaggeredEntrance(delayMillis = 70) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ParentKpiCard(
                        title = "Moyenne",
                        value = DateFormatters.formatAverage(data.overallAverageOutOf20),
                        icon = Icons.Rounded.Grade,
                        accentColor = MaterialTheme.colorScheme.primary,
                        badgeColor = MaterialTheme.colorScheme.primaryContainer,
                        onClick = { onNavigateTab(AppTab.GRADES) },
                        modifier = Modifier.weight(1f)
                    )
                    ParentKpiCard(
                        title = "Objectifs",
                        value = "${data.goals.count { it.completed }}/${data.goals.size}",
                        icon = Icons.Rounded.Flag,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                        onClick = { onNavigateTab(AppTab.GOALS) },
                        modifier = Modifier.weight(1f)
                    )
                    ParentKpiCard(
                        title = "Rappels",
                        value = if (remindersActive) {
                            "%02d:%02d".format(data.profile?.reminderHour ?: 17, data.profile?.reminderMinute ?: 30)
                        } else {
                            "Inactif"
                        },
                        icon = Icons.Rounded.NotificationsActive,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = { onNavigateTab(AppTab.REMINDERS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Add Actions
        item {
            StaggeredEntrance(delayMillis = 120) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Button(
                            onClick = onOpenAddHomework,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("parent_add_homework_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Donner un devoir")
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onOpenAddGrade,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("parent_add_grade_button")
                        ) {
                            Icon(Icons.Rounded.Grade, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ajouter une note")
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onOpenAddGoal,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("parent_add_goal_button")
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Nouvel objectif")
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = { onNavigateTab(AppTab.TIMETABLE) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("parent_open_timetable_button")
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Emploi du temps")
                        }
                    }
                }
            }
        }

        // Today's Timetable Preview Strip
        item {
            val (todayDay, _) = DateFormatters.currentSchoolDayAndMinutes()
            val targetDay = if (todayDay in 1..6) todayDay else 1
            val dayName = SchoolDay.fromDayNumber(targetDay).fullFr
            val todaySlots = data.timetableSlots
                .filter { it.dayOfWeek.toInt() == targetDay }
                .sortedBy { it.startMinutes }

            ParentTodayTimetablePreview(
                dayLabel = if (todayDay in 1..6) "Cours d'aujourd'hui ($dayName)" else "Cours de $dayName",
                slots = todaySlots,
                onOpenTimetable = { onNavigateTab(AppTab.TIMETABLE) }
            )
        }

        // Completed by student awaiting parent validation
        if (awaitingValidation.isNotEmpty()) {
            item {
                Text(
                    text = "Terminés par ${family.studentName} • À valider",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(awaitingValidation, key = { "val_${it.id}" }) { hw ->
                ParentValidationCard(
                    homework = hw,
                    onValidate = { onValidateHomework(hw) },
                    onReopen = { onToggleHomework(hw) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        // Next Pending Homeworks
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Prochains devoirs",
                    style = MaterialTheme.typography.titleMedium
                )
                FilledTonalButton(
                    onClick = { onNavigateTab(AppTab.HOMEWORKS) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Tout voir", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (pendingHomeworks.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AssignmentTurnedIn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Aucun devoir en attente. Ajoutez-en un ou consultez l'historique.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(pendingHomeworks.take(4), key = { "pend_${it.id}" }) { hw ->
                val (dueLabel, isLate) = DateFormatters.formatDueBadge(hw.dueDateMillis)
                val accent = subjectAccentColor(hw.subject)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hw.subject,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                            Text(
                                text = hw.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$dueLabel • ~${hw.estimatedMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onValidateHomework(hw) },
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Marquer validé", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Fait", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Subject Averages Quick Strip
        if (data.subjectSummaries.isNotEmpty()) {
            item {
                Text(
                    text = "Suivi rapide par matière",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(data.subjectSummaries, key = { it.subject }) { summary ->
                        val accent = subjectAccentColor(summary.subject)
                        val subjectRatio = ((summary.averageOutOf20 ?: 0.0) / 20.0).toFloat().coerceIn(0f, 1f)
                        Surface(
                            onClick = { onNavigateTab(AppTab.GRADES) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.widthIn(min = 152.dp, max = 185.dp)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .background(accent)
                                )
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = summary.subject,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = DateFormatters.formatAverage(summary.averageOutOf20),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    AnimatedRoundedProgressBar(
                                        targetProgress = subjectRatio,
                                        color = accent,
                                        height = 5.dp
                                    )
                                    Text(
                                        text = "${summary.pendingHomeworks} devoir(s) • ${summary.gradeCount} note(s)",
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

        // Weekly Goals Quick Snapshot
        if (data.goals.isNotEmpty()) {
            item {
                Text(
                    text = "Objectifs de la semaine",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(data.goals.take(3), key = { "pgoal_${it.id}" }) { goal ->
                val ratio = if (goal.targetCount > 0) {
                    (goal.currentCount.toFloat() / goal.targetCount.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = goal.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = (if (goal.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                                        .copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${(ratio * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (goal.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            AnimatedRoundedProgressBar(
                                targetProgress = ratio,
                                color = if (goal.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                height = 6.dp
                            )
                            Text(
                                text = "${goal.currentCount}/${goal.targetCount} séances" + (goal.rewardNote?.let { " • $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!goal.completed) {
                            FilledTonalButton(
                                onClick = { onStepGoal(goal, 1) },
                                modifier = Modifier.height(42.dp)
                            ) {
                                Text("+1")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentKpiCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    badgeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = badgeColor,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ParentValidationCard(
    homework: HomeworkTask,
    onValidate: () -> Unit,
    onReopen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = homework.subject,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = homework.title,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Marqué terminé par l'élève",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onValidate,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("validate_hw_${homework.id}")
            ) {
                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Valider")
            }
        }
    }
}

@Composable
private fun ParentTodayTimetablePreview(
    dayLabel: String,
    slots: List<TimetableSlot>,
    onOpenTimetable: () -> Unit
) {
    Card(
        onClick = onOpenTimetable,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("parent_timetable_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (slots.isEmpty()) "Configurer" else "Voir tout",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (slots.isEmpty()) {
                Text(
                    text = "Aucun cours renseigné pour cette journée. Touchez pour ajouter l'emploi du temps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(slots, key = { it.id }) { slot ->
                        val accent = subjectAccentColor(slot.subject)
                        Surface(
                            color = accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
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
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
