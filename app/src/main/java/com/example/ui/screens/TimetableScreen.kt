package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Family
import com.example.data.HomeworkTask
import com.example.data.SchoolDay
import com.example.data.TimetableSlot
import com.example.ui.components.AnimatedRoundedProgressBar
import com.example.ui.components.ChildAvatarBadge
import com.example.ui.components.DateFormatters
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.subjectAccentColor
import kotlinx.coroutines.delay

@Composable
fun TimetableScreen(
    family: Family,
    slots: List<TimetableSlot>,
    homeworks: List<HomeworkTask>,
    selectedChild: String,
    isWideLayout: Boolean,
    onSelectChild: (String) -> Unit,
    onOpenAddChild: () -> Unit,
    onOpenAddSlot: (forChild: String, dayOfWeek: Int) -> Unit,
    onEditSlot: (TimetableSlot) -> Unit,
    onDeleteSlot: (String) -> Unit
) {
    val children = remember(family) { family.allChildren }
    val activeChild = remember(children, selectedChild) {
        children.firstOrNull { it.equals(selectedChild, ignoreCase = true) }
            ?: children.firstOrNull()
            ?: family.studentName
    }

    var currentDayAndMinutes by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            currentDayAndMinutes++
            delay(60_000L)
        }
    }
    val (todaySchoolDay, nowMinutes) = remember(currentDayAndMinutes) {
        DateFormatters.currentSchoolDayAndMinutes()
    }

    var selectedDayNumber by remember {
        mutableIntStateOf(if (todaySchoolDay in 1..6) todaySchoolDay else 1)
    }
    var viewMode by remember(isWideLayout) {
        mutableIntStateOf(if (isWideLayout) 1 else 0) // 0 = Jour, 1 = Semaine
    }

    val childSlots = remember(slots, activeChild, family.studentName) {
        slots.filter { it.belongsToChild(activeChild, family.studentName) }
            .sortedWith(compareBy<TimetableSlot> { it.dayOfWeek }.thenBy { it.startMinutes })
    }

    val daySlots = remember(childSlots, selectedDayNumber) {
        childSlots.filter { it.dayOfWeek.toInt() == selectedDayNumber }
    }

    val pendingHomeworkBySubject = remember(homeworks) {
        homeworks.filter { !it.completed }
            .groupBy { it.subject.trim().lowercase() }
            .mapValues { it.value.size }
    }

    val totalWeekMinutes = remember(childSlots) { childSlots.sumOf { it.durationMinutes } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Add Course CTA
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Emploi du temps", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (childSlots.isEmpty()) {
                            "Planifiez les cours de $activeChild"
                        } else {
                            "${childSlots.size} cours/sem. • ${DateFormatters.formatSlotDuration(totalWeekMinutes)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onOpenAddSlot(activeChild, selectedDayNumber) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("timetable_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Cours")
                }
            }
        }

        // Per-child selector chips + Add child
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                children.forEachIndexed { index, child ->
                    val isSelected = child.equals(activeChild, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectChild(child) },
                        leadingIcon = {
                            ChildAvatarBadge(
                                name = child,
                                size = 22.dp,
                                selected = isSelected
                            )
                        },
                        label = { Text(child) },
                        modifier = Modifier.testTag("timetable_child_chip_$index")
                    )
                }
                if (children.size < 8) {
                    AssistChip(
                        onClick = onOpenAddChild,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = "Ajouter un enfant",
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text("Enfant") },
                        modifier = Modifier.testTag("timetable_add_child_button")
                    )
                }
            }
        }

        // View Mode Switcher: Jour / Semaine
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = viewMode == 0,
                    onClick = { viewMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("timetable_mode_day")
                ) {
                    Text("Vue jour")
                }
                SegmentedButton(
                    selected = viewMode == 1,
                    onClick = { viewMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.CalendarViewWeek, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("timetable_mode_week")
                ) {
                    Text("Semaine")
                }
            }
        }

        if (viewMode == 0) {
            // Day Selector Strip (Lun -> Sam)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SchoolDay.entries.forEach { day ->
                        val count = childSlots.count { it.dayOfWeek.toInt() == day.dayNumber }
                        val isToday = day.dayNumber == todaySchoolDay
                        val isSelected = selectedDayNumber == day.dayNumber
                        DayPillButton(
                            day = day,
                            courseCount = count,
                            isToday = isToday,
                            selected = isSelected,
                            onClick = { selectedDayNumber = day.dayNumber },
                            modifier = Modifier.testTag("timetable_day_${day.dayNumber}")
                        )
                    }
                }
            }

            // Live Class Status / Day Summary Card
            item {
                val activeSlot = if (selectedDayNumber == todaySchoolDay) {
                    daySlots.firstOrNull { nowMinutes in it.startMinutes.toInt() until it.endMinutes.toInt() }
                } else null
                val nextSlot = if (selectedDayNumber == todaySchoolDay && activeSlot == null) {
                    daySlots.firstOrNull { it.startMinutes.toInt() > nowMinutes }
                } else null

                StaggeredEntrance(delayMillis = 40) {
                    TimetableDayHeroCard(
                        day = SchoolDay.fromDayNumber(selectedDayNumber),
                        isToday = selectedDayNumber == todaySchoolDay,
                        daySlots = daySlots,
                        activeSlot = activeSlot,
                        nextSlot = nextSlot,
                        nowMinutes = nowMinutes
                    )
                }
            }

            if (daySlots.isEmpty()) {
                item {
                    EmptyTimetableDayCard(
                        day = SchoolDay.fromDayNumber(selectedDayNumber),
                        childName = activeChild,
                        onAdd = { onOpenAddSlot(activeChild, selectedDayNumber) }
                    )
                }
            } else {
                items(daySlots, key = { it.id }) { slot ->
                    val isLive = selectedDayNumber == todaySchoolDay &&
                        nowMinutes in slot.startMinutes.toInt() until slot.endMinutes.toInt()
                    val pendingForSubject = pendingHomeworkBySubject[slot.subject.trim().lowercase()] ?: 0
                    TimetableTimelineRow(
                        slot = slot,
                        isLive = isLive,
                        pendingHomeworksCount = pendingForSubject,
                        onEdit = { onEditSlot(slot) },
                        onDelete = { onDeleteSlot(slot.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        } else {
            // Weekly Grid View (6 days side-by-side)
            item {
                AnimatedContent(
                    targetState = activeChild,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                    label = "weekly_grid_child"
                ) { _ ->
                    WeeklyTimetableGrid(
                        slots = childSlots,
                        todaySchoolDay = todaySchoolDay,
                        isWideLayout = isWideLayout,
                        onAddOnDay = { dayNumber -> onOpenAddSlot(activeChild, dayNumber) },
                        onInspectDay = { dayNumber ->
                            selectedDayNumber = dayNumber
                            viewMode = 0
                        },
                        onEditSlot = onEditSlot
                    )
                }
            }
        }
    }
}

@Composable
private fun DayPillButton(
    day: SchoolDay,
    courseCount: Int,
    isToday: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surface
        },
        label = "day_pill_bg"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onPrimary
            isToday -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "day_pill_fg"
    )

    Surface(
        onClick = onClick,
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isToday) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.tertiary)
                    )
                }
                Text(
                    text = day.shortFr,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            }
            Text(
                text = if (courseCount == 0) "—" else "$courseCount c.",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimetableDayHeroCard(
    day: SchoolDay,
    isToday: Boolean,
    daySlots: List<TimetableSlot>,
    activeSlot: TimetableSlot?,
    nextSlot: TimetableSlot?,
    nowMinutes: Int
) {
    val totalMinutes = daySlots.sumOf { it.durationMinutes }
    val firstStart = daySlots.firstOrNull()?.startMinutes?.toInt()
    val lastEnd = daySlots.lastOrNull()?.endMinutes?.toInt()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (activeSlot != null) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.48f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            }
        ),
        border = BorderStroke(
            1.dp,
            if (activeSlot != null) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            }
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    if (activeSlot != null) {
                        PulsingLiveDot(color = MaterialTheme.colorScheme.tertiary)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = buildString {
                            append(day.fullFr)
                            if (isToday) append(" • Aujourd'hui")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (daySlots.isNotEmpty()) {
                    Text(
                        text = "${daySlots.size} cours • ${DateFormatters.formatSlotDuration(totalMinutes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when {
                activeSlot != null -> {
                    val elapsed = (nowMinutes - activeSlot.startMinutes.toInt()).coerceAtLeast(0)
                    val ratio = (elapsed.toFloat() / activeSlot.durationMinutes.toFloat()).coerceIn(0f, 1f)
                    Text(
                        text = "En cours : ${activeSlot.subject}${activeSlot.room?.let { " • Salle $it" } ?: ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    AnimatedRoundedProgressBar(
                        targetProgress = ratio,
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.surface,
                        height = 7.dp
                    )
                }

                nextSlot != null -> {
                    Text(
                        text = "Prochain cours : ${nextSlot.subject} à ${DateFormatters.formatMinutesOfDay(nextSlot.startMinutes.toInt())}${nextSlot.room?.let { " • Salle $it" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                firstStart != null && lastEnd != null -> {
                    Text(
                        text = "Journée de ${DateFormatters.formatMinutesOfDay(firstStart)} à ${DateFormatters.formatMinutesOfDay(lastEnd)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                else -> {
                    Text(
                        text = "Aucun cours planifié pour ${day.fullFr.lowercase()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TimetableTimelineRow(
    slot: TimetableSlot,
    isLive: Boolean,
    pendingHomeworksCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = subjectAccentColor(slot.subject)
    val startStr = DateFormatters.formatMinutesOfDay(slot.startMinutes.toInt())
    val endStr = DateFormatters.formatMinutesOfDay(slot.endMinutes.toInt())
    val durationStr = DateFormatters.formatSlotDuration(slot.durationMinutes)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Left Time Column
        Column(
            modifier = Modifier
                .width(56.dp)
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = startStr,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isLive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = endStr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = durationStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }

        // Main Course Card
        Surface(
            color = if (isLive) accent.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(
                width = if (isLive) 1.5.dp else 1.dp,
                color = if (isLive) accent else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .weight(1f)
                .animateContentSize()
                .testTag("timetable_slot_card_${slot.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, top = 10.dp, end = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
                Spacer(Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = slot.subject,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isLive) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "En cours",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (!slot.room.isNullOrBlank() || !slot.teacher.isNullOrBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!slot.room.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = slot.room,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!slot.teacher.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = slot.teacher,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (!slot.note.isNullOrBlank()) {
                        Text(
                            text = slot.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (pendingHomeworksCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Assignment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$pendingHomeworksCount devoir${if (pendingHomeworksCount > 1) "s" else ""} à préparer",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("edit_timetable_${slot.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Modifier le cours",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_timetable_${slot.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Supprimer le cours",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyTimetableGrid(
    slots: List<TimetableSlot>,
    todaySchoolDay: Int,
    isWideLayout: Boolean,
    onAddOnDay: (Int) -> Unit,
    onInspectDay: (Int) -> Unit,
    onEditSlot: (TimetableSlot) -> Unit
) {
    val rowModifier = if (isWideLayout) {
        Modifier.fillMaxWidth()
    } else {
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    }

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        SchoolDay.entries.forEach { day ->
            val daySlots = slots.filter { it.dayOfWeek.toInt() == day.dayNumber }
            val isToday = day.dayNumber == todaySchoolDay
            val colModifier = if (isWideLayout) {
                Modifier.weight(1f)
            } else {
                Modifier.width(154.dp)
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(
                    width = if (isToday) 1.5.dp else 1.dp,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = colModifier
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onInspectDay(day.dayNumber) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = day.fullFr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${daySlots.size} cours",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onAddOnDay(day.dayNumber) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Ajouter un cours le ${day.fullFr}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (daySlots.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Libre",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        daySlots.forEach { slot ->
                            val accent = subjectAccentColor(slot.subject)
                            Surface(
                                onClick = { onEditSlot(slot) },
                                color = accent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun EmptyTimetableDayCard(
    day: SchoolDay,
    childName: String,
    onAdd: () -> Unit
) {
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
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = "Aucun cours le ${day.fullFr.lowercase()}",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Ajoutez l'emploi du temps de $childName pour retrouver horaires, salles et devoirs associés en temps réel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onAdd) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ajouter un cours")
            }
        }
    }
}
