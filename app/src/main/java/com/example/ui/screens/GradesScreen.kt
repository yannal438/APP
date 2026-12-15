package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_SCHOOL_SUBJECTS
import com.example.data.Family
import com.example.data.GradeEntry
import com.example.data.computeWeightedAverageOutOf20
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.AnimatedRoundedProgressBar
import com.example.ui.components.ChildAvatarBadge
import com.example.ui.components.DateFormatters
import com.example.ui.theme.subjectAccentColor
import java.util.Locale
import kotlin.math.hypot

private data class ChildSubjectAverage(
    val subject: String,
    val averageOutOf20: Double,
    val gradeCount: Int,
    val latestOutOf20: Double
)

@Composable
fun GradesScreen(
    family: Family,
    grades: List<GradeEntry>,
    selectedChild: String,
    onSelectChild: (String) -> Unit,
    onOpenAddChild: () -> Unit,
    onOpenAddGrade: (forChild: String) -> Unit,
    onDeleteGrade: (String) -> Unit
) {
    val children = remember(family) { family.allChildren }
    val activeChild = remember(children, selectedChild) {
        children.firstOrNull { it.equals(selectedChild, ignoreCase = true) }
            ?: children.firstOrNull()
            ?: family.studentName
    }

    var selectedSubject by remember { mutableStateOf<String?>(null) }

    val childGrades = remember(grades, activeChild, family.studentName) {
        grades.filter { it.belongsToChild(activeChild, family.studentName) }
    }

    val childSubjects = remember(childGrades) {
        val present = childGrades.map { it.subject.trim() }.filter { it.isNotEmpty() }.distinct()
        val orderedKnown = DEFAULT_SCHOOL_SUBJECTS.filter { known ->
            present.any { it.equals(known, ignoreCase = true) }
        }
        val extra = present.filter { p -> orderedKnown.none { it.equals(p, ignoreCase = true) } }
        orderedKnown + extra
    }

    LaunchedEffect(activeChild, childSubjects) {
        if (selectedSubject != null && childSubjects.none { it.equals(selectedSubject, ignoreCase = true) }) {
            selectedSubject = null
        }
    }

    val filteredGradesDesc = remember(childGrades, selectedSubject) {
        if (selectedSubject == null) {
            childGrades
        } else {
            childGrades.filter { it.subject.equals(selectedSubject, ignoreCase = true) }
        }
    }

    val progressionGradesAsc = remember(filteredGradesDesc) {
        filteredGradesDesc.sortedWith(
            compareBy<GradeEntry> { it.dateMillis }
                .thenBy { it.createdAt?.seconds ?: 0L }
                .thenBy { it.id }
        )
    }

    val childOverallAverage = remember(childGrades) { computeWeightedAverageOutOf20(childGrades) }
    val filteredAverage = remember(filteredGradesDesc) { computeWeightedAverageOutOf20(filteredGradesDesc) }
    val progressionDelta = remember(progressionGradesAsc) { computeProgressionDelta(progressionGradesAsc) }

    val subjectAverages = remember(childGrades, childSubjects) {
        childSubjects.mapNotNull { subject ->
            val subGrades = childGrades.filter { it.subject.equals(subject, ignoreCase = true) }
            val avg = computeWeightedAverageOutOf20(subGrades) ?: return@mapNotNull null
            val latest = subGrades.maxByOrNull { it.dateMillis }?.normalizedOutOf20 ?: avg
            ChildSubjectAverage(
                subject = subject,
                averageOutOf20 = avg,
                gradeCount = subGrades.size,
                latestOutOf20 = latest
            )
        }.sortedByDescending { it.averageOutOf20 }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Primary CTA
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notes & Progression", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Suivi individuel par enfant et par matière",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onOpenAddGrade(activeChild) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("grades_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Note")
                }
            }
        }

        // Per-child selector chips + Add child button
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
                        modifier = Modifier.testTag("grade_child_chip_$index")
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
                        modifier = Modifier.testTag("add_child_button")
                    )
                }
            }
        }

        // Hero KPI Card for the selected child
        item {
            AnimatedContent(
                targetState = activeChild,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 12 })
                        .togetherWith(fadeOut(tween(150)))
                },
                label = "child_hero_transition"
            ) { child ->
                val isCurrent = child.equals(activeChild, ignoreCase = true)
                ChildHeroAverageCard(
                    childName = child,
                    overallAverage = if (isCurrent) childOverallAverage else computeWeightedAverageOutOf20(
                        grades.filter { it.belongsToChild(child, family.studentName) }
                    ),
                    totalGrades = if (isCurrent) childGrades.size else grades.count {
                        it.belongsToChild(child, family.studentName)
                    },
                    subjectCount = subjectAverages.size,
                    progressionDelta = progressionDelta
                )
            }
        }

        // Subject filter chips (when child has grades)
        if (childSubjects.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedSubject == null,
                        onClick = { selectedSubject = null },
                        label = { Text("Toutes (${childGrades.size})") },
                        modifier = Modifier.testTag("grade_subject_chip_all")
                    )
                    childSubjects.forEach { subject ->
                        val isSelected = selectedSubject.equals(subject, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedSubject = if (isSelected) null else subject
                            },
                            label = { Text(subject) }
                        )
                    }
                }
            }
        }

        // Chronological Progression Line/Area Chart Card
        item {
            GradeProgressionChartCard(
                childName = activeChild,
                subjectLabel = selectedSubject ?: "Toutes matières",
                accentColor = selectedSubject?.let { subjectAccentColor(it) } ?: MaterialTheme.colorScheme.primary,
                gradesAsc = progressionGradesAsc,
                weightedAverage = filteredAverage,
                progressionDelta = progressionDelta
            )
        }

        // Subject Weighted Averages Bar Chart Card
        if (subjectAverages.isNotEmpty()) {
            item {
                SubjectAveragesBarCard(
                    childName = activeChild,
                    summaries = subjectAverages,
                    selectedSubject = selectedSubject,
                    onToggleSubject = { subject ->
                        selectedSubject = if (selectedSubject.equals(subject, ignoreCase = true)) {
                            null
                        } else {
                            subject
                        }
                    }
                )
            }
        }

        // Multi-child comparison card when family tracks > 1 child
        if (children.size > 1) {
            item {
                MultiChildComparisonCard(
                    children = children,
                    defaultStudentName = family.studentName,
                    allGrades = grades,
                    activeChild = activeChild,
                    onSelectChild = onSelectChild
                )
            }
        }

        item {
            val sectionTitle = if (selectedSubject == null) {
                "Évaluations de $activeChild (${filteredGradesDesc.size})"
            } else {
                "$selectedSubject • $activeChild (${filteredGradesDesc.size})"
            }
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (filteredGradesDesc.isEmpty()) {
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
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = "Aucune note pour $activeChild",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Ajoutez les notes de contrôle pour afficher les courbes de progression et la moyenne par matière.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredGradesDesc, key = { it.id }) { grade ->
                GradeEvaluationCard(
                    grade = grade,
                    defaultStudentName = family.studentName,
                    onDelete = { onDeleteGrade(grade.id) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun ChildHeroAverageCard(
    childName: String,
    overallAverage: Double?,
    totalGrades: Int,
    subjectCount: Int,
    progressionDelta: Double?
) {
    val ringColor = when {
        overallAverage == null -> MaterialTheme.colorScheme.primary
        overallAverage >= 14.0 -> MaterialTheme.colorScheme.tertiary
        overallAverage >= 10.0 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }
    val avgRatio = ((overallAverage ?: 0.0) / 20.0).toFloat().coerceIn(0f, 1f)
    val shortAvg = if (overallAverage != null) {
        String.format(Locale.FRENCH, "%.1f", overallAverage)
    } else {
        "—"
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedCircularProgressRing(
                targetProgress = avgRatio,
                centerText = shortAvg,
                accentColor = ringColor,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                size = 68.dp,
                strokeWidth = 7.dp,
                textStyle = MaterialTheme.typography.titleMedium
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Bulletin de $childName",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = DateFormatters.formatAverage(overallAverage),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (totalGrades == 0) {
                        "Aucune évaluation enregistrée"
                    } else {
                        "$totalGrades note(s) • $subjectCount matière(s)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (progressionDelta != null) {
                TrendPill(delta = progressionDelta)
            }
        }
    }
}

@Composable
private fun TrendPill(delta: Double) {
    val isUp = delta >= 0.3
    val isDown = delta <= -0.3
    val containerColor = when {
        isUp -> MaterialTheme.colorScheme.tertiaryContainer
        isDown -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        isUp -> MaterialTheme.colorScheme.tertiary
        isDown -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when {
        isUp -> Icons.AutoMirrored.Rounded.TrendingUp
        isDown -> Icons.AutoMirrored.Rounded.TrendingDown
        else -> Icons.AutoMirrored.Rounded.TrendingFlat
    }
    val text = when {
        isUp -> String.format(Locale.FRENCH, "+%.1f pt", delta)
        isDown -> String.format(Locale.FRENCH, "%.1f pt", delta)
        else -> "Stable"
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Tendance de progression",
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun GradeProgressionChartCard(
    childName: String,
    subjectLabel: String,
    accentColor: Color,
    gradesAsc: List<GradeEntry>,
    weightedAverage: Double?,
    progressionDelta: Double?
) {
    val textMeasurer = rememberTextMeasurer()
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val midLineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
    val avgLineColor = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surface

    val chartReveal = remember { Animatable(0f) }
    var selectedPointIndex by remember(childName, subjectLabel, gradesAsc.size, gradesAsc.lastOrNull()?.id) {
        mutableStateOf<Int?>(null)
    }
    LaunchedEffect(childName, subjectLabel, gradesAsc.size, gradesAsc.lastOrNull()?.id) {
        chartReveal.snapTo(0f)
        chartReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("grades_progression_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                        contentDescription = null,
                        tint = accentColor
                    )
                    Column {
                        Text(
                            text = "Progression de $childName (/20)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = subjectLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = accentColor
                        )
                    }
                }
                if (progressionDelta != null && gradesAsc.size >= 2) {
                    TrendPill(delta = progressionDelta)
                }
            }

            if (gradesAsc.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Enregistrez des notes pour tracer la courbe de progression.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val revealFraction = chartReveal.value
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                        .pointerInput(gradesAsc) {
                            detectTapGestures { tapOffset ->
                                if (gradesAsc.isEmpty()) return@detectTapGestures
                                val leftPad = 30.dp.toPx()
                                val rightPad = 14.dp.toPx()
                                val topPad = 14.dp.toPx()
                                val bottomPad = 18.dp.toPx()
                                val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                                var closestIdx: Int? = null
                                var closestDist = 36.dp.toPx()
                                gradesAsc.forEachIndexed { index, grade ->
                                    val x = if (gradesAsc.size == 1) {
                                        leftPad + chartWidth / 2f
                                    } else {
                                        leftPad + chartWidth * (index.toFloat() / (gradesAsc.size - 1).toFloat())
                                    }
                                    val ratio = (grade.normalizedOutOf20 / 20.0).toFloat().coerceIn(0f, 1f)
                                    val y = topPad + chartHeight * (1f - ratio)
                                    val dist = hypot(tapOffset.x - x, tapOffset.y - y)
                                    if (dist < closestDist) {
                                        closestDist = dist
                                        closestIdx = index
                                    }
                                }
                                selectedPointIndex = if (closestIdx == selectedPointIndex) null else closestIdx
                            }
                        }
                ) {
                    val leftPad = 30.dp.toPx()
                    val rightPad = 14.dp.toPx()
                    val topPad = 14.dp.toPx()
                    val bottomPad = 18.dp.toPx()

                    val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal reference lines (0, 5, 10, 15, 20)
                    listOf(20, 15, 10, 5, 0).forEach { mark ->
                        val y = topPad + chartHeight * (1f - mark / 20f)
                        val isMid = mark == 10
                        drawLine(
                            color = if (isMid) midLineColor else gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + chartWidth, y),
                            strokeWidth = if (isMid) 1.5.dp.toPx() else 1.dp.toPx(),
                            pathEffect = if (isMid) PathEffect.dashPathEffect(floatArrayOf(8f, 8f)) else null
                        )
                        val measured = textMeasurer.measure(mark.toString(), style = axisLabelStyle)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = leftPad - measured.size.width - 6.dp.toPx(),
                                y = y - measured.size.height / 2f
                            )
                        )
                    }

                    // Dashed weighted average reference line
                    if (weightedAverage != null) {
                        val avgRatio = (weightedAverage / 20.0).toFloat().coerceIn(0f, 1f)
                        val avgY = topPad + chartHeight * (1f - avgRatio)
                        drawLine(
                            color = avgLineColor,
                            start = Offset(leftPad, avgY),
                            end = Offset(leftPad + chartWidth, avgY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    }

                    val points = gradesAsc.mapIndexed { index, grade ->
                        val x = if (gradesAsc.size == 1) {
                            leftPad + chartWidth / 2f
                        } else {
                            leftPad + chartWidth * (index.toFloat() / (gradesAsc.size - 1).toFloat())
                        }
                        val ratio = (grade.normalizedOutOf20 / 20.0).toFloat().coerceIn(0f, 1f)
                        val y = topPad + chartHeight * (1f - ratio)
                        Offset(x, y)
                    }

                    if (points.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                val prev = points[i - 1]
                                val curr = points[i]
                                val midX = (prev.x + curr.x) / 2f
                                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(points.last().x, topPad + chartHeight)
                            lineTo(points.first().x, topPad + chartHeight)
                            close()
                        }

                        clipRect(
                            left = leftPad,
                            top = 0f,
                            right = leftPad + chartWidth * revealFraction,
                            bottom = size.height
                        ) {
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.28f),
                                        accentColor.copy(alpha = 0.02f)
                                    ),
                                    startY = topPad,
                                    endY = topPad + chartHeight
                                )
                            )

                            drawPath(
                                path = linePath,
                                color = accentColor,
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    // Plot points progressively + latest grade callout badge
                    points.forEachIndexed { index, center ->
                        val pointThreshold = if (points.size <= 1) 0.2f else index.toFloat() / (points.size - 1).toFloat()
                        val pointProgress = ((revealFraction - pointThreshold * 0.85f) / 0.15f).coerceIn(0f, 1f)
                        if (pointProgress > 0f) {
                            val pointColor = if (subjectLabel == "Toutes matières") {
                                subjectAccentColor(gradesAsc[index].subject)
                            } else {
                                accentColor
                            }
                            val isInspected = selectedPointIndex == index
                            if (isInspected) {
                                drawCircle(
                                    color = pointColor.copy(alpha = 0.22f),
                                    radius = 12.dp.toPx(),
                                    center = center
                                )
                            }
                            drawCircle(
                                color = pointColor,
                                radius = (if (isInspected) 7.5.dp else 6.dp).toPx() * pointProgress,
                                center = center
                            )
                            drawCircle(
                                color = surfaceColor,
                                radius = (if (isInspected) 3.5.dp else 3.dp).toPx() * pointProgress,
                                center = center
                            )
                            val showCallout = (isInspected || (selectedPointIndex == null && index == points.lastIndex)) &&
                                pointProgress > 0.7f
                            if (showCallout) {
                                val targetGrade = gradesAsc[index]
                                val label = String.format(Locale.FRENCH, "%.1f", targetGrade.normalizedOutOf20)
                                val measured = textMeasurer.measure(
                                    text = label,
                                    style = axisLabelStyle.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = pointColor
                                    )
                                )
                                val padH = 5.dp.toPx()
                                val padV = 2.dp.toPx()
                                val pillW = measured.size.width + padH * 2
                                val pillH = measured.size.height + padV * 2
                                val pillX = (center.x - pillW / 2f)
                                    .coerceIn(leftPad, leftPad + chartWidth - pillW)
                                val pillY = (center.y - pillH - 9.dp.toPx()).coerceAtLeast(2.dp.toPx())
                                drawRoundRect(
                                    color = pointColor.copy(alpha = if (isInspected) 0.22f else 0.14f),
                                    topLeft = Offset(pillX, pillY),
                                    size = Size(pillW, pillH),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(pillX + padH, pillY + padV)
                                )
                            }
                        }
                    }
                }

                // Inspected data point callout strip
                val inspectedGrade = selectedPointIndex?.let { gradesAsc.getOrNull(it) }
                AnimatedVisibility(
                    visible = inspectedGrade != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    inspectedGrade?.let { g ->
                        val pointAccent = subjectAccentColor(g.subject)
                        Surface(
                            color = pointAccent.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, pointAccent.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${g.subject} • ${g.assessmentTitle}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = pointAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${DateFormatters.formatGrade(g.score, g.maxScore)} • ${DateFormatters.formatShortDate(g.dateMillis)} • Coeff ${g.coefficient}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { selectedPointIndex = null },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Fermer le détail du point",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Timeline & summary caption
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val firstDate = DateFormatters.formatShortDate(gradesAsc.first().dateMillis)
                    val lastDate = DateFormatters.formatShortDate(gradesAsc.last().dateMillis)
                    Text(
                        text = if (gradesAsc.size == 1) {
                            "$firstDate • Ajoutez une 2e note pour tracer l'évolution"
                        } else {
                            "Du $firstDate au $lastDate"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (weightedAverage != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                color = avgLineColor,
                                shape = CircleShape,
                                modifier = Modifier.size(8.dp)
                            ) {}
                            Text(
                                text = "Moy. ${DateFormatters.formatAverage(weightedAverage)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = avgLineColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectAveragesBarCard(
    childName: String,
    summaries: List<ChildSubjectAverage>,
    selectedSubject: String?,
    onToggleSubject: (String) -> Unit
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val midTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("grades_subject_bars_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Moyennes de $childName (/20)",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Touchez pour filtrer",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            summaries.forEach { item ->
                val isSelected = selectedSubject.equals(item.subject, ignoreCase = true)
                val barColor = subjectAccentColor(item.subject)
                val ratio = (item.averageOutOf20 / 20.0).toFloat().coerceIn(0f, 1f)
                val rowBg by animateColorAsState(
                    targetValue = if (isSelected) barColor.copy(alpha = 0.10f) else Color.Transparent,
                    label = "subject_bar_bg"
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = rowBg,
                    border = if (isSelected) BorderStroke(1.dp, barColor.copy(alpha = 0.5f)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleSubject(item.subject) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = item.subject,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "(${item.gradeCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = DateFormatters.formatAverage(item.averageOutOf20),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        }

                        AnimatedRoundedProgressBar(
                            targetProgress = ratio,
                            color = barColor,
                            trackColor = trackColor,
                            height = 12.dp,
                            showMidTick = true,
                            tickColor = midTickColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiChildComparisonCard(
    children: List<String>,
    defaultStudentName: String,
    allGrades: List<GradeEntry>,
    activeChild: String,
    onSelectChild: (String) -> Unit
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("grades_multi_child_comparison_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Comparatif des enfants",
                style = MaterialTheme.typography.titleMedium
            )
            children.forEach { child ->
                val gradesForChild = allGrades.filter { it.belongsToChild(child, defaultStudentName) }
                val avg = computeWeightedAverageOutOf20(gradesForChild)
                val ratio = ((avg ?: 0.0) / 20.0).toFloat().coerceIn(0f, 1f)
                val isSelected = child.equals(activeChild, ignoreCase = true)
                val rowBg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent,
                    label = "multi_child_row_bg"
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = rowBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectChild(child) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                ChildAvatarBadge(
                                    name = child,
                                    size = 24.dp,
                                    selected = isSelected
                                )
                                Text(
                                    text = "$child (${gradesForChild.size} notes)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                            Text(
                                text = DateFormatters.formatAverage(avg),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (avg != null) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedRoundedProgressBar(
                            targetProgress = if (avg != null) ratio else 0f,
                            color = primaryColor,
                            trackColor = trackColor,
                            height = 8.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeEvaluationCard(
    grade: GradeEntry,
    defaultStudentName: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = subjectAccentColor(grade.subject)
    val childLabel = grade.resolvedChildName(defaultStudentName)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = DateFormatters.formatGrade(grade.score, grade.maxScore),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${grade.subject} • $childLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                Text(
                    text = grade.assessmentTitle,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${DateFormatters.formatShortDate(grade.dateMillis)} • Coeff ${grade.coefficient}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!grade.teacherComment.isNullOrBlank()) {
                    Text(
                        text = "« ${grade.teacherComment} »",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Supprimer la note",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun computeProgressionDelta(gradesAsc: List<GradeEntry>): Double? {
    if (gradesAsc.size < 2) return null
    return if (gradesAsc.size <= 3) {
        gradesAsc.last().normalizedOutOf20 - gradesAsc.first().normalizedOutOf20
    } else {
        val mid = gradesAsc.size / 2
        val earlierAvg = computeWeightedAverageOutOf20(gradesAsc.take(mid)) ?: return null
        val recentAvg = computeWeightedAverageOutOf20(gradesAsc.drop(mid)) ?: return null
        recentAvg - earlierAvg
    }
}
