package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HomeworkPriority
import com.example.data.HomeworkTask
import com.example.data.ProfileRole
import com.example.reminders.ReminderWorker
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.AnimatedRoundedProgressBar
import com.example.ui.components.DateFormatters
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.subjectAccentColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeworksScreen(
    homeworks: List<HomeworkTask>,
    availableSubjects: List<String>,
    role: ProfileRole,
    selectedSubjectFilter: String?,
    deadlineAlertsEnabled: Boolean,
    advanceReminderHours: Int,
    onSelectSubjectFilter: (String?) -> Unit,
    onToggleComplete: (HomeworkTask) -> Unit,
    onValidateParent: (HomeworkTask) -> Unit,
    onEditHomework: (HomeworkTask) -> Unit,
    onDeleteHomework: (String) -> Unit,
    onOpenAddHomework: () -> Unit,
    onOpenAddSubject: () -> Unit,
    onOpenRemindersTab: () -> Unit
) {
    val context = LocalContext.current
    var hasNotifPermission by remember {
        mutableStateOf(ReminderWorker.hasNotificationPermission(context))
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    var statusFilter by remember { mutableIntStateOf(0) } // 0 = À faire, 1 = Terminés, 2 = Tous
    var searchQuery by remember { mutableStateOf("") }

    val totalCount = homeworks.size
    val pendingList = homeworks.filter { !it.completed }
    val completedList = homeworks.filter { it.completed }
    val remainingMinutes = pendingList.sumOf { it.estimatedMinutes }
    val urgentCount = pendingList.count {
        it.priorityEnum == HomeworkPriority.HIGH || DateFormatters.formatDueBadge(it.dueDateMillis).second
    }
    val rawRatio = if (totalCount > 0) completedList.size.toFloat() / totalCount.toFloat() else 0f

    val visibleHomeworks = homeworks.filter { hw ->
        val subjectMatch = selectedSubjectFilter == null || hw.subject.equals(selectedSubjectFilter, ignoreCase = true)
        val statusMatch = when (statusFilter) {
            0 -> !hw.completed
            1 -> hw.completed
            else -> true
        }
        val q = searchQuery.trim()
        val searchMatch = q.isEmpty() ||
            hw.title.contains(q, ignoreCase = true) ||
            hw.subject.contains(q, ignoreCase = true) ||
            (hw.notes?.contains(q, ignoreCase = true) == true)
        subjectMatch && statusMatch && searchMatch
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Add CTA
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Suivi des devoirs", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (pendingList.isEmpty() && totalCount > 0) {
                            "Tous les devoirs sont terminés !"
                        } else {
                            "${pendingList.size} à faire • ${completedList.size} fait(s)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onOpenAddHomework,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("homeworks_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ajouter")
                }
            }
        }

        // Progress & Remaining Time Tracking Card
        if (totalCount > 0) {
            item {
                StaggeredEntrance(delayMillis = 40) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedCircularProgressRing(
                                targetProgress = rawRatio,
                                centerText = "${(rawRatio * 100).toInt()}%",
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                size = 56.dp,
                                strokeWidth = 6.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${completedList.size} / $totalCount terminés",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "~$remainingMinutes min",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                AnimatedRoundedProgressBar(
                                    targetProgress = rawRatio,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    height = 8.dp
                                )

                                if (urgentCount > 0) {
                                    Text(
                                        text = "$urgentCount devoir${if (urgentCount > 1) "s" else ""} prioritaire${if (urgentCount > 1) "s" else ""} ou en retard",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Automatic Homework Reminders Status Strip
        item {
            val alertsReady = deadlineAlertsEnabled && hasNotifPermission
            Surface(
                onClick = {
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onOpenRemindersTab()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = if (alertsReady) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                },
                border = BorderStroke(
                    1.dp,
                    if (alertsReady) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("homeworks_reminder_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (alertsReady) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (alertsReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                !hasNotifPermission -> "Notifications désactivées"
                                deadlineAlertsEnabled -> "Rappels devoirs actifs (${advanceReminderHours}h avant échéance)"
                                else -> "Alertes d'échéance en pause"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (!hasNotifPermission) {
                                "Touchez pour autoriser les notifications automatiques"
                            } else {
                                "Touchez pour régler l'heure et tester les rappels"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Search Input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(60) },
                placeholder = { Text("Rechercher un devoir ou une matière...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Effacer la recherche")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("homeworks_search_input")
            )
        }

        // Status Filter Chips with Live Counters
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == 0,
                    onClick = { statusFilter = 0 },
                    label = { Text("À faire (${pendingList.size})") },
                    modifier = Modifier.testTag("filter_status_pending")
                )
                FilterChip(
                    selected = statusFilter == 1,
                    onClick = { statusFilter = 1 },
                    label = { Text("Terminés (${completedList.size})") },
                    modifier = Modifier.testTag("filter_status_completed")
                )
                FilterChip(
                    selected = statusFilter == 2,
                    onClick = { statusFilter = 2 },
                    label = { Text("Tous ($totalCount)") },
                    modifier = Modifier.testTag("filter_status_all")
                )
            }
        }

        // Subject Filter Chips + Add Custom Subject Chip
        item {
            val allSubjectChips = remember(availableSubjects, homeworks) {
                (availableSubjects + homeworks.map { it.subject })
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinctBy { it.lowercase() }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedSubjectFilter == null,
                    onClick = { onSelectSubjectFilter(null) },
                    label = { Text("Toutes matières") }
                )
                allSubjectChips.forEach { subject ->
                    FilterChip(
                        selected = selectedSubjectFilter.equals(subject, ignoreCase = true),
                        onClick = { onSelectSubjectFilter(subject) },
                        label = { Text(subject) }
                    )
                }
                AssistChip(
                    onClick = onOpenAddSubject,
                    leadingIcon = {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Matière") },
                    modifier = Modifier.testTag("homeworks_add_subject_chip")
                )
            }
        }

        if (visibleHomeworks.isEmpty()) {
            item {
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
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = if (statusFilter == 0 && totalCount > 0) {
                                "Bravo, aucun devoir restant !"
                            } else {
                                "Aucun devoir affiché"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Ajoutez un devoir ou ajustez vos filtres pour suivre les tâches scolaires.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onOpenAddHomework) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Créer un devoir")
                        }
                    }
                }
            }
        } else {
            items(visibleHomeworks, key = { it.id }) { hw ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.StartToEnd) {
                            onToggleComplete(hw)
                        }
                        false
                    }
                )
                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = true,
                    enableDismissFromEndToStart = false,
                    modifier = Modifier.animateItem(),
                    backgroundContent = {
                        val isTriggered = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
                        val bgColor by animateColorAsState(
                            targetValue = when {
                                isTriggered && !hw.completed -> MaterialTheme.colorScheme.tertiaryContainer
                                isTriggered && hw.completed -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            label = "swipe_bg_color"
                        )
                        Surface(
                            color = bgColor,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (hw.completed) Icons.Rounded.Refresh else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (hw.completed) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                )
                                Text(
                                    text = if (hw.completed) "Rouvrir le devoir" else "Marquer comme fait",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hw.completed) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                )
                            }
                        }
                    }
                ) {
                    HomeworkTrackingCard(
                        homework = hw,
                        role = role,
                        onToggleComplete = { onToggleComplete(hw) },
                        onValidateParent = { onValidateParent(hw) },
                        onEdit = { onEditHomework(hw) },
                        onDelete = { onDeleteHomework(hw.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeworkTrackingCard(
    homework: HomeworkTask,
    role: ProfileRole,
    onToggleComplete: () -> Unit,
    onValidateParent: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = subjectAccentColor(homework.subject)
    val (dueLabel, isLate) = DateFormatters.formatDueBadge(homework.dueDateMillis)
    val cardContainer by animateColorAsState(
        targetValue = if (homework.completed) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "homework_card_container"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (homework.completed) {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.outline
        },
        label = "homework_card_border"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (homework.completed) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "homework_check_scale"
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = cardContainer,
        border = BorderStroke(width = 1.dp, color = cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("homework_card_${homework.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, top = 12.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Subject vertical color bar
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp, start = 6.dp)
                        .width(4.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )

                // Large 48dp touch-target completion toggle
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toggle_homework_done_${homework.id}")
                ) {
                    Icon(
                        imageVector = if (homework.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (homework.completed) "Marquer comme à faire" else "Marquer comme fait",
                        tint = if (homework.completed) MaterialTheme.colorScheme.tertiary else accent,
                        modifier = Modifier
                            .size(26.dp)
                            .scale(checkScale)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = homework.subject,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        Surface(
                            color = if (homework.priorityEnum == HomeworkPriority.HIGH && !homework.completed) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = homework.priorityEnum.labelFr,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (homework.priorityEnum == HomeworkPriority.HIGH && !homework.completed) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (homework.parentValidated) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Validé",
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

                    if (!homework.notes.isNullOrBlank()) {
                        Text(
                            text = homework.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "$dueLabel • ~${homework.estimatedMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLate && !homework.completed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Action footer row: explicit Mark Done / Undo + Parent Validate + Edit + Delete
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onToggleComplete,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (homework.completed) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            contentColor = if (homework.completed) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("mark_done_button_${homework.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (homework.completed) "Rouvrir" else "Marquer fait",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    if (role == ProfileRole.PARENT && homework.completed && !homework.parentValidated) {
                        FilledTonalButton(
                            onClick = onValidateParent,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Valider", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_homework_${homework.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Modifier le devoir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_homework_${homework.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Supprimer le devoir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
