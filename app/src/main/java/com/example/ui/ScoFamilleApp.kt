package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AppTab
import com.example.data.HomeworkTask
import com.example.data.ProfileRole
import com.example.data.ScoFamilleRepository
import com.example.data.TimetableSlot
import com.example.data.signOut
import com.example.reminders.ReminderScheduler
import com.example.ui.components.AddChildDialog
import com.example.ui.components.AddGradeDialog
import com.example.ui.components.AddHomeworkDialog
import com.example.ui.components.AddSubjectDialog
import com.example.ui.components.AddTimetableSlotDialog
import com.example.ui.components.AddWeeklyGoalDialog
import com.example.ui.components.CelebrationConfettiOverlay
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.ShimmerLoadingSkeleton
import com.example.ui.screens.FamilyOnboardingScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.GradesScreen
import com.example.ui.screens.HomeworksScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.RemindersAndFamilyScreen
import com.example.ui.screens.StudentWorkspaceScreen
import com.example.ui.screens.TimetableScreen
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoFamilleApp(
    currentUserId: String,
    currentUserName: String,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    initialTabName: String? = null,
    onConsumeInitialTab: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ScoFamilleViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ScoFamilleViewModel(
                    repository = ScoFamilleRepository(db),
                    currentUserId = currentUserId,
                    currentUserName = currentUserName
                )
            }
        }
    )

    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedSubjectFilter by viewModel.selectedSubjectFilter.collectAsStateWithLifecycle()
    val selectedChildFilter by viewModel.selectedChildFilter.collectAsStateWithLifecycle()
    val selectedHomeworkId by viewModel.selectedHomeworkId.collectAsStateWithLifecycle()
    val focusSecondsLeft by viewModel.focusSecondsLeft.collectAsStateWithLifecycle()
    val isFocusRunning by viewModel.isFocusRunning.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddHomeworkDialog by remember { mutableStateOf(false) }
    var editingHomework by remember { mutableStateOf<HomeworkTask?>(null) }
    var showAddGradeDialog by remember { mutableStateOf(false) }
    var addGradeInitialChild by remember { mutableStateOf<String?>(null) }
    var showAddChildDialog by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showAddTimetableDialog by remember { mutableStateOf(false) }
    var addTimetableInitialChild by remember { mutableStateOf<String?>(null) }
    var addTimetableInitialDay by remember { mutableIntStateOf(1) }
    var editingTimetableSlot by remember { mutableStateOf<TimetableSlot?>(null) }
    var localBannerMessage by remember { mutableStateOf<String?>(null) }
    var celebrationTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(initialTabName) {
        if (!initialTabName.isNullOrBlank()) {
            val targetTab = AppTab.entries.firstOrNull { it.name == initialTabName }
            if (targetTab != null) {
                viewModel.selectTab(targetTab)
            }
            onConsumeInitialTab()
        }
    }

    LaunchedEffect(actionMessage, localBannerMessage) {
        val msg = actionMessage ?: localBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
            localBannerMessage = null
        }
    }

    // Back from secondary tabs returns to Home tab
    BackHandler(enabled = selectedTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    when (val state = workspaceState) {
        UiState.Loading -> {
            ShimmerLoadingSkeleton(
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
            )
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Connexion impossible",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = { signOut(credentialManager, scope) },
                        modifier = Modifier.testTag("error_sign_out_button")
                    ) {
                        Text("Changer de compte")
                    }
                }
            }
        }

        is UiState.Success -> {
            val data = state.data
            val activeFamily = data.activeFamily
            if (activeFamily == null) {
                FamilyOnboardingScreen(
                    userDisplayName = currentUserName,
                    isBusy = isBusy,
                    errorMessage = actionMessage,
                    onCreateFamily = { famName, studentName, role ->
                        viewModel.createFamily(famName, studentName, role)
                    },
                    onJoinFamily = { code, role ->
                        viewModel.joinFamily(code, role)
                    },
                    onSignOut = { signOut(credentialManager, scope) }
                )
            } else {
                val activeRole = data.profile?.roleEnum ?: ProfileRole.PARENT

                // Keep daily automatic reminder & per-homework deadline notifications synced
                LaunchedEffect(
                    activeFamily.id,
                    data.profile?.remindersEnabled,
                    data.profile?.reminderHour,
                    data.profile?.reminderMinute
                ) {
                    val profile = data.profile
                    if (profile != null && profile.remindersEnabled) {
                        ReminderScheduler.scheduleDailyReminder(
                            context = context,
                            familyId = activeFamily.id,
                            studentName = activeFamily.studentName,
                            hour = profile.reminderHour.toInt(),
                            minute = profile.reminderMinute.toInt()
                        )
                    } else if (profile != null && !profile.remindersEnabled) {
                        ReminderScheduler.cancelDailyReminder(context)
                    }
                }

                LaunchedEffect(
                    activeFamily.id,
                    data.homeworks,
                    data.profile?.deadlineAlertsEnabled,
                    data.profile?.advanceReminderHours
                ) {
                    val profile = data.profile
                    if (profile != null) {
                        ReminderScheduler.scheduleHomeworkDeadlineReminders(
                            context = context,
                            familyId = activeFamily.id,
                            studentName = activeFamily.studentName,
                            homeworks = data.homeworks,
                            deadlineAlertsEnabled = profile.deadlineAlertsEnabled,
                            advanceHours = profile.advanceReminderHours.toInt()
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 600.dp
                    val pendingHomeworksCount = data.homeworks.count { !it.completed }
                    val activeGoalsCount = data.goals.count { !it.completed }

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        topBar = {
                            Column {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background
                                    ),
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(11.dp),
                                                shadowElevation = 2.dp,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.img_scofamille_logo),
                                                    contentDescription = "Logo ScoFamille",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = activeFamily.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    PulsingLiveDot(
                                                        color = MaterialTheme.colorScheme.tertiary
                                                    )
                                                    Text(
                                                        text = "Synchro • ${activeFamily.allChildren.joinToString(", ")}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    actions = {
                                        ProfileRoleSwitcherPill(
                                            activeRole = activeRole,
                                            onToggle = {
                                                val next = if (activeRole == ProfileRole.PARENT) {
                                                    ProfileRole.STUDENT
                                                } else {
                                                    ProfileRole.PARENT
                                                }
                                                viewModel.switchRole(next, activeFamily.id)
                                            }
                                        )
                                        IconButton(
                                            onClick = onToggleTheme,
                                            modifier = Modifier.testTag("top_theme_toggle_button")
                                        ) {
                                            AnimatedContent(
                                                targetState = isDarkTheme,
                                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                                                label = "theme_toggle_icon"
                                            ) { dark ->
                                                Icon(
                                                    imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                    contentDescription = if (dark) "Passer au thème clair" else "Passer au thème sombre"
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { signOut(credentialManager, scope) },
                                            modifier = Modifier.testTag("top_sign_out_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = "Se déconnecter"
                                            )
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        },
                        bottomBar = {
                            if (!isWideScreen) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 3.dp
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val badgeCount = when (tab) {
                                            AppTab.HOMEWORKS -> pendingHomeworksCount
                                            AppTab.GOALS -> activeGoalsCount
                                            else -> 0
                                        }
                                        NavigationBarItem(
                                            selected = selectedTab == tab,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                TabIconWithBadge(
                                                    icon = tabIcon(tab, activeRole),
                                                    contentDescription = tab.labelFr,
                                                    badgeCount = badgeCount
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (tab == AppTab.HOME && activeRole == ProfileRole.STUDENT) {
                                                        "Atelier"
                                                    } else {
                                                        tab.labelFr
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (isWideScreen) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Spacer(Modifier.size(12.dp))
                                    AppTab.entries.forEach { tab ->
                                        val badgeCount = when (tab) {
                                            AppTab.HOMEWORKS -> pendingHomeworksCount
                                            AppTab.GOALS -> activeGoalsCount
                                            else -> 0
                                        }
                                        NavigationRailItem(
                                            selected = selectedTab == tab,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                TabIconWithBadge(
                                                    icon = tabIcon(tab, activeRole),
                                                    contentDescription = tab.labelFr,
                                                    badgeCount = badgeCount
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (tab == AppTab.HOME && activeRole == ProfileRole.STUDENT) {
                                                        "Atelier"
                                                    } else {
                                                        tab.labelFr
                                                    }
                                                )
                                            },
                                            modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        val forward = targetState.ordinal >= initialState.ordinal
                                        val enterSlide = slideInHorizontally(animationSpec = tween(220)) { width ->
                                            if (forward) width / 10 else -width / 10
                                        } + fadeIn(animationSpec = tween(220))
                                        val exitSlide = slideOutHorizontally(animationSpec = tween(150)) { width ->
                                            if (forward) -width / 14 else width / 14
                                        } + fadeOut(animationSpec = tween(140))
                                        enterSlide togetherWith exitSlide
                                    },
                                    label = "main_tab_transition"
                                ) { currentTab ->
                                    when (currentTab) {
                                        AppTab.HOME -> {
                                            AnimatedContent(
                                                targetState = activeRole,
                                                transitionSpec = {
                                                    fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(150))
                                                },
                                                label = "role_home_transition"
                                            ) { role ->
                                                if (role == ProfileRole.PARENT) {
                                                    ParentDashboardScreen(
                                                        data = data,
                                                        isWideLayout = isWideScreen,
                                                        onOpenAddHomework = { showAddHomeworkDialog = true },
                                                        onOpenAddGrade = { showAddGradeDialog = true },
                                                        onOpenAddGoal = { showAddGoalDialog = true },
                                                        onValidateHomework = { hw ->
                                                            if (!hw.parentValidated) celebrationTrigger++
                                                            viewModel.toggleHomeworkParentValidated(hw)
                                                        },
                                                        onToggleHomework = { hw ->
                                                            if (!hw.completed) celebrationTrigger++
                                                            viewModel.toggleHomeworkCompleted(hw)
                                                        },
                                                        onStepGoal = { goal, delta ->
                                                            if (delta > 0 && goal.currentCount + delta >= goal.targetCount) {
                                                                celebrationTrigger++
                                                            }
                                                            viewModel.stepWeeklyGoal(goal, delta)
                                                        },
                                                        onNavigateTab = { tab -> viewModel.selectTab(tab) }
                                                    )
                                                } else {
                                                    StudentWorkspaceScreen(
                                                        data = data,
                                                        isWideLayout = isWideScreen,
                                                        selectedSubjectFilter = selectedSubjectFilter,
                                                        selectedHomeworkId = selectedHomeworkId,
                                                        focusSecondsLeft = focusSecondsLeft,
                                                        isFocusRunning = isFocusRunning,
                                                        onSelectSubjectFilter = { viewModel.selectSubjectFilter(it) },
                                                        onSelectHomework = { viewModel.selectHomework(it) },
                                                        onToggleHomework = { hw ->
                                                            if (!hw.completed) celebrationTrigger++
                                                            viewModel.toggleHomeworkCompleted(hw)
                                                        },
                                                        onToggleFocusTimer = { viewModel.toggleFocusTimer(it) },
                                                        onResetFocusTimer = { viewModel.resetFocusTimer(it) },
                                                        onStepGoal = { goal, delta ->
                                                            if (delta > 0 && goal.currentCount + delta >= goal.targetCount) {
                                                                celebrationTrigger++
                                                            }
                                                            viewModel.stepWeeklyGoal(goal, delta)
                                                        },
                                                        onOpenAddHomework = { showAddHomeworkDialog = true },
                                                        onOpenAddGrade = { showAddGradeDialog = true },
                                                        onOpenAddSubject = { showAddSubjectDialog = true },
                                                        onOpenTimetable = { viewModel.selectTab(AppTab.TIMETABLE) }
                                                    )
                                                }
                                            }
                                        }

                                        AppTab.HOMEWORKS -> {
                                            HomeworksScreen(
                                                homeworks = data.homeworks,
                                                availableSubjects = activeFamily.allSubjects,
                                                role = activeRole,
                                                selectedSubjectFilter = selectedSubjectFilter,
                                                deadlineAlertsEnabled = data.profile?.deadlineAlertsEnabled ?: true,
                                                advanceReminderHours = (data.profile?.advanceReminderHours ?: 24L).toInt(),
                                                onSelectSubjectFilter = { viewModel.selectSubjectFilter(it) },
                                                onToggleComplete = { hw ->
                                                    if (!hw.completed) celebrationTrigger++
                                                    viewModel.toggleHomeworkCompleted(hw)
                                                },
                                                onValidateParent = { hw ->
                                                    if (!hw.parentValidated) celebrationTrigger++
                                                    viewModel.toggleHomeworkParentValidated(hw)
                                                },
                                                onEditHomework = { editingHomework = it },
                                                onDeleteHomework = { viewModel.deleteHomework(it) },
                                                onOpenAddHomework = { showAddHomeworkDialog = true },
                                                onOpenAddSubject = { showAddSubjectDialog = true },
                                                onOpenRemindersTab = { viewModel.selectTab(AppTab.REMINDERS) }
                                            )
                                        }

                                        AppTab.TIMETABLE -> {
                                            TimetableScreen(
                                                family = activeFamily,
                                                slots = data.timetableSlots,
                                                homeworks = data.homeworks,
                                                selectedChild = selectedChildFilter ?: activeFamily.studentName,
                                                isWideLayout = isWideScreen,
                                                onSelectChild = { viewModel.selectChildFilter(it) },
                                                onOpenAddChild = { showAddChildDialog = true },
                                                onOpenAddSlot = { child, day ->
                                                    addTimetableInitialChild = child
                                                    addTimetableInitialDay = day
                                                    showAddTimetableDialog = true
                                                },
                                                onEditSlot = { slot -> editingTimetableSlot = slot },
                                                onDeleteSlot = { slotId -> viewModel.deleteTimetableSlot(slotId) }
                                            )
                                        }

                                        AppTab.GRADES -> {
                                            GradesScreen(
                                                family = activeFamily,
                                                grades = data.grades,
                                                selectedChild = selectedChildFilter ?: activeFamily.studentName,
                                                onSelectChild = { viewModel.selectChildFilter(it) },
                                                onOpenAddChild = { showAddChildDialog = true },
                                                onOpenAddGrade = { child ->
                                                    addGradeInitialChild = child
                                                    showAddGradeDialog = true
                                                },
                                                onDeleteGrade = { viewModel.deleteGrade(it) }
                                            )
                                        }

                                        AppTab.GOALS -> {
                                            GoalsScreen(
                                                goals = data.goals,
                                                onOpenAddGoal = { showAddGoalDialog = true },
                                                onStepGoal = { goal, delta ->
                                                    if (delta > 0 && goal.currentCount + delta >= goal.targetCount) {
                                                        celebrationTrigger++
                                                    }
                                                    viewModel.stepWeeklyGoal(goal, delta)
                                                },
                                                onDeleteGoal = { viewModel.deleteWeeklyGoal(it) }
                                            )
                                        }

                                        AppTab.REMINDERS -> {
                                            RemindersAndFamilyScreen(
                                                family = activeFamily,
                                                profile = data.profile,
                                                homeworks = data.homeworks,
                                                goals = data.goals,
                                                onUpdateReminderSettings = { en, h, m, deadlineAlerts, advanceHrs ->
                                                    viewModel.updateReminderSettings(en, h, m, deadlineAlerts, advanceHrs)
                                                },
                                                onOpenAddSubject = { showAddSubjectDialog = true },
                                                onRemoveCustomSubject = { viewModel.removeCustomSubjectFromFamily(activeFamily, it) },
                                                onShowMessage = { localBannerMessage = it }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CelebrationConfettiOverlay(triggerKey = celebrationTrigger)
                }

                if (showAddHomeworkDialog || editingHomework != null) {
                    val target = editingHomework
                    AddHomeworkDialog(
                        availableSubjects = activeFamily.allSubjects,
                        initialHomework = target,
                        onAddCustomSubject = { viewModel.addSubjectToFamily(activeFamily, it) },
                        onDismiss = {
                            showAddHomeworkDialog = false
                            editingHomework = null
                        },
                        onConfirm = { subject, title, notes, dueMillis, priority, mins ->
                            showAddHomeworkDialog = false
                            editingHomework = null
                            if (target == null) {
                                viewModel.addHomework(activeFamily, subject, title, notes, dueMillis, priority, mins)
                            } else {
                                viewModel.updateHomework(target.id, subject, title, notes, dueMillis, priority, mins)
                            }
                        }
                    )
                }

                if (showAddGradeDialog) {
                    val defaultChild = addGradeInitialChild
                        ?: selectedChildFilter
                        ?: activeFamily.studentName
                    AddGradeDialog(
                        availableSubjects = activeFamily.allSubjects,
                        children = activeFamily.allChildren,
                        initialChild = defaultChild,
                        onAddCustomSubject = { viewModel.addSubjectToFamily(activeFamily, it) },
                        onDismiss = {
                            showAddGradeDialog = false
                            addGradeInitialChild = null
                        },
                        onConfirm = { studentName, subject, title, score, maxScore, coeff, comment ->
                            showAddGradeDialog = false
                            addGradeInitialChild = null
                            viewModel.addGrade(
                                family = activeFamily,
                                studentName = studentName,
                                subject = subject,
                                assessmentTitle = title,
                                score = score,
                                maxScore = maxScore,
                                coefficient = coeff,
                                dateMillis = System.currentTimeMillis(),
                                teacherComment = comment
                            )
                        }
                    )
                }

                if (showAddSubjectDialog) {
                    AddSubjectDialog(
                        existingSubjects = activeFamily.allSubjects,
                        onDismiss = { showAddSubjectDialog = false },
                        onConfirm = { subjectName ->
                            showAddSubjectDialog = false
                            viewModel.addSubjectToFamily(activeFamily, subjectName)
                        }
                    )
                }

                if (showAddChildDialog) {
                    AddChildDialog(
                        onDismiss = { showAddChildDialog = false },
                        onConfirm = { childName ->
                            showAddChildDialog = false
                            viewModel.addChildToFamily(activeFamily, childName)
                        }
                    )
                }

                if (showAddGoalDialog) {
                    AddWeeklyGoalDialog(
                        availableSubjects = activeFamily.allSubjects,
                        onDismiss = { showAddGoalDialog = false },
                        onConfirm = { title, subject, targetCount, reward ->
                            showAddGoalDialog = false
                            viewModel.addWeeklyGoal(activeFamily, title, subject, targetCount, reward)
                        }
                    )
                }

                if (showAddTimetableDialog || editingTimetableSlot != null) {
                    val targetSlot = editingTimetableSlot
                    val defaultChild = addTimetableInitialChild
                        ?: selectedChildFilter
                        ?: activeFamily.studentName
                    AddTimetableSlotDialog(
                        availableSubjects = activeFamily.allSubjects,
                        children = activeFamily.allChildren,
                        initialChild = defaultChild,
                        initialDayOfWeek = addTimetableInitialDay,
                        initialSlot = targetSlot,
                        onAddCustomSubject = { viewModel.addSubjectToFamily(activeFamily, it) },
                        onDismiss = {
                            showAddTimetableDialog = false
                            editingTimetableSlot = null
                            addTimetableInitialChild = null
                        },
                        onConfirm = { studentName, dayOfWeek, startMin, endMin, subject, room, teacher, note ->
                            showAddTimetableDialog = false
                            editingTimetableSlot = null
                            addTimetableInitialChild = null
                            if (targetSlot == null) {
                                viewModel.addTimetableSlot(
                                    family = activeFamily,
                                    studentName = studentName,
                                    dayOfWeek = dayOfWeek,
                                    startMinutes = startMin,
                                    endMinutes = endMin,
                                    subject = subject,
                                    room = room,
                                    teacher = teacher,
                                    note = note
                                )
                            } else {
                                viewModel.updateTimetableSlot(
                                    slotId = targetSlot.id,
                                    studentName = studentName,
                                    dayOfWeek = dayOfWeek,
                                    startMinutes = startMin,
                                    endMinutes = endMin,
                                    subject = subject,
                                    room = room,
                                    teacher = teacher,
                                    note = note
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileRoleSwitcherPill(
    activeRole: ProfileRole,
    onToggle: () -> Unit
) {
    val isParent = activeRole == ProfileRole.PARENT
    val containerColor by animateColorAsState(
        targetValue = if (isParent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        animationSpec = tween(220),
        label = "role_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isParent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        animationSpec = tween(220),
        label = "role_pill_border"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isParent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        animationSpec = tween(220),
        label = "role_pill_icon"
    )

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .padding(end = 4.dp)
            .testTag("profile_role_switcher")
    ) {
        AnimatedContent(
            targetState = activeRole,
            transitionSpec = {
                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
            },
            label = "role_pill_content"
        ) { role ->
            val parentMode = role == ProfileRole.PARENT
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (parentMode) Icons.Rounded.Smartphone else Icons.Rounded.LaptopMac,
                    contentDescription = "Changer de profil",
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = role.labelFr,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int
) {
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Text(if (badgeCount > 9) "9+" else badgeCount.toString())
                }
            }
        }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription
        )
    }
}

private fun tabIcon(tab: AppTab, role: ProfileRole): ImageVector = when (tab) {
    AppTab.HOME -> if (role == ProfileRole.PARENT) Icons.Rounded.Dashboard else Icons.Rounded.LaptopMac
    AppTab.HOMEWORKS -> Icons.AutoMirrored.Rounded.Assignment
    AppTab.TIMETABLE -> Icons.Rounded.CalendarMonth
    AppTab.GRADES -> Icons.Rounded.Grade
    AppTab.GOALS -> Icons.Rounded.Flag
    AppTab.REMINDERS -> Icons.Rounded.NotificationsActive
}
