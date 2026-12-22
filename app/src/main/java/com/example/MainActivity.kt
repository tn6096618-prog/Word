package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiRepository
import com.example.data.AppOverlay
import com.example.data.AppTab
import com.example.data.VoiceManager
import com.example.data.WordJourneyRepository
import com.example.data.configureAppCheck
import com.example.ui.auth.WelcomeAuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AiTeacherScreen
import com.example.ui.screens.CharacterShopScreen
import com.example.ui.screens.DetectiveModeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JourneyMapScreen
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RadioModeScreen
import com.example.ui.screens.SmartRevisionScreen
import com.example.ui.screens.StageDetailScreen
import com.example.ui.screens.StoryModeScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.UploadReviewScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.screens.VoiceSettingsScreen
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WordJourneyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Required first: configure Firebase App Check with launch intent before any UI or ViewModel creation
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WordJourneyTheme {
                    WordJourneyRoot()
                }
            }
        }
    }
}

@Composable
private fun WordJourneyRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        WelcomeAuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            WordJourneyAuthenticatedApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun WordJourneyAuthenticatedApp(currentUserId: String) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val voiceManager = remember { VoiceManager(appContext) }
    DisposableEffect(Unit) {
        onDispose { voiceManager.release() }
    }

    val vm: WordJourneyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                WordJourneyViewModel(
                    appContext = appContext,
                    repository = WordJourneyRepository(appContext),
                    aiRepository = AiRepository(),
                    voiceManager = voiceManager
                )
            }
        }
    )

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val overlay by vm.overlay.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val vocab by vm.vocab.collectAsStateWithLifecycle()
    val uploads by vm.uploads.collectAsStateWithLifecycle()
    val stages by vm.stages.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val teacherMessages by vm.teacherMessages.collectAsStateWithLifecycle()
    val teacherStreaming by vm.teacherStreamingText.collectAsStateWithLifecycle()
    val teacherBusy by vm.teacherBusy.collectAsStateWithLifecycle()
    val proactiveChallenge by vm.proactiveChallenge.collectAsStateWithLifecycle()
    val chestClaims by vm.chestClaims.collectAsStateWithLifecycle()
    val myTickets by vm.myTickets.collectAsStateWithLifecycle()
    val publishedCurricula by vm.publishedCurricula.collectAsStateWithLifecycle()
    val adminTickets by vm.adminTickets.collectAsStateWithLifecycle()
    val adminCurricula by vm.adminCurricula.collectAsStateWithLifecycle()
    val draftWords by vm.draftWords.collectAsStateWithLifecycle()
    val activeUploadName by vm.activeUploadName.collectAsStateWithLifecycle()
    val uploadBusy by vm.uploadBusy.collectAsStateWithLifecycle()
    val uploadStatusText by vm.uploadStatusText.collectAsStateWithLifecycle()
    val canRetryUpload by vm.canRetryUpload.collectAsStateWithLifecycle()
    val storyState by vm.storyState.collectAsStateWithLifecycle()
    val detectiveState by vm.detectiveState.collectAsStateWithLifecycle()
    val radioState by vm.radioState.collectAsStateWithLifecycle()
    val writingEvalState by vm.writingEvalState.collectAsStateWithLifecycle()
    val availableVoices by vm.availableVoices.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val errorNotice by vm.errorNotice.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(notice, errorNotice) {
        val msg = errorNotice ?: notice
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearNotices()
        }
    }

    val revisionDueCount = remember(vocab) { vm.revisionDueWords().size }
    val masteredCount = remember(vocab) { vocab.count { it.masteryLevel == "MASTERED" } }
    val completedStagesCount = remember(stages) { stages.count { it.assessmentPassed } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (errorNotice != null) ErrorContainer else CharcoalElevated,
                        contentColor = TextPrimary
                    )
                }
            },
            bottomBar = {
                if (overlay is AppOverlay.None && !useRail) {
                    NavigationBar(
                        containerColor = CharcoalElevated,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelAr
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GoldPrimary,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = GoldSoftContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                if (overlay is AppOverlay.None && useRail) {
                    NavigationRail(
                        containerColor = CharcoalElevated,
                        modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.labelAr) },
                                label = { Text(tab.labelAr) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GoldPrimary,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = GoldSoftContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val ov = overlay) {
                        AppOverlay.None -> {
                            when (selectedTab) {
                                AppTab.HOME -> HomeScreen(
                                    profile = profile,
                                    vocab = vocab,
                                    stages = stages,
                                    chestClaims = chestClaims,
                                    revisionDueCount = revisionDueCount,
                                    onContinueStage = { s -> vm.openOverlay(AppOverlay.StageDetail(s)) },
                                    onNavigateTab = { vm.selectTab(it) },
                                    onOpenOverlay = { vm.openOverlay(it) },
                                    onLaunchStory = { vm.launchStoryMode(it) },
                                    onLaunchDetective = { vm.launchDetectiveMode(it) },
                                    onLaunchRadio = { vm.launchRadioMode(it) },
                                    onClaimChest = { vm.claimChest(it) },
                                    onStartOptionalPack = { vm.openOptionalStarterPackReview() }
                                )

                                AppTab.JOURNEY -> JourneyMapScreen(
                                    stages = stages,
                                    vocab = vocab,
                                    onOpenStage = { vm.openOverlay(AppOverlay.StageDetail(it)) },
                                    onGoToUpload = { vm.selectTab(AppTab.VOCAB) },
                                    onStartOptionalPack = { vm.openOptionalStarterPackReview() }
                                )

                                AppTab.TEACHER -> AiTeacherScreen(
                                    messages = teacherMessages,
                                    streamingText = teacherStreaming,
                                    busy = teacherBusy,
                                    proactiveChallenge = proactiveChallenge,
                                    currentStageLabel = vm.currentStage()?.titleAr ?: "بداية الرحلة",
                                    weakWordsCount = revisionDueCount,
                                    onSendMessage = { vm.sendTeacherMessage(it) },
                                    onRequestChallenge = { vm.requestProactiveChallenge() },
                                    onSpeak = { vm.speakEnglish(it) }
                                )

                                AppTab.VOCAB -> VocabularyScreen(
                                    vocab = vocab,
                                    uploads = uploads,
                                    publishedCurricula = publishedCurricula,
                                    uploadBusy = uploadBusy,
                                    uploadStatusText = uploadStatusText,
                                    canRetryUpload = canRetryUpload,
                                    revisionDueCount = revisionDueCount,
                                    onUploadFile = { vm.processUploadedFile(it) },
                                    onRetryUpload = { vm.retryLastUpload() },
                                    onAddManualWord = { en, ar, ex -> vm.addManualDraftWord(en, ar, ex) },
                                    onEditWord = { id, en, ar, ex -> vm.editExistingWord(id, en, ar, ex) },
                                    onDeleteWord = { vm.deleteWord(it) },
                                    onSpeak = { vm.speakEnglish(it) },
                                    onStartSmartRevision = { vm.openOverlay(AppOverlay.SmartRevision) },
                                    onStartOptionalPack = { vm.openOptionalStarterPackReview() },
                                    onImportCurriculum = { vm.importOfficialCurriculum(it) }
                                )

                                AppTab.PROFILE -> ProfileScreen(
                                    profile = profile,
                                    achievements = achievements,
                                    masteredCount = masteredCount,
                                    completedStagesCount = completedStagesCount,
                                    isAdmin = vm.isAdmin,
                                    onEditName = { vm.saveDisplayName(it) },
                                    onOpenOverlay = { vm.openOverlay(it) },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    }
                                )
                            }
                        }

                        is AppOverlay.StageDetail -> {
                            val stage = stages.firstOrNull { it.stageNumber.toInt() == ov.stageNumber }
                            if (stage != null) {
                                StageDetailScreen(
                                    stage = stage,
                                    stageWords = vm.wordsForStage(ov.stageNumber),
                                    onBack = { vm.closeOverlay() },
                                    onStartLesson = { idx -> vm.openOverlay(AppOverlay.LessonPlayer(ov.stageNumber, idx)) }
                                )
                            } else {
                                LaunchedEffect(ov) { vm.closeOverlay() }
                            }
                        }

                        is AppOverlay.LessonPlayer -> {
                            val stage = stages.firstOrNull { it.stageNumber.toInt() == ov.stageNumber }
                            if (stage != null) {
                                LessonPlayerScreen(
                                    stage = stage,
                                    lessonIndex = ov.lessonIndex,
                                    stageWords = vm.wordsForStage(ov.stageNumber),
                                    allWords = vocab,
                                    writingEvalState = writingEvalState,
                                    onBack = { vm.closeOverlay() },
                                    onSpeak = { vm.speakEnglish(it) },
                                    onRecordPractice = { w, ok -> vm.recordPractice(w, ok) },
                                    onEvaluateWriting = { w, m, s -> vm.evaluateWriting(w, m, s) },
                                    onResetWritingEval = { vm.resetWritingEval() },
                                    onCompleteLesson = { passed, score ->
                                        vm.completeLesson(stage, ov.lessonIndex, passed, score)
                                    },
                                    onOpenTeacherTab = {
                                        vm.openOverlay(AppOverlay.None)
                                        vm.selectTab(AppTab.TEACHER)
                                    }
                                )
                            } else {
                                LaunchedEffect(ov) { vm.closeOverlay() }
                            }
                        }

                        AppOverlay.SmartRevision -> SmartRevisionScreen(
                            dueWords = vm.revisionDueWords(),
                            allWords = vocab,
                            onBack = { vm.closeOverlay() },
                            onSpeak = { vm.speakEnglish(it) },
                            onRecordPractice = { w, ok -> vm.recordPractice(w, ok) },
                            onComplete = { vm.completeRevisionSession(it) }
                        )

                        AppOverlay.UploadReview -> UploadReviewScreen(
                            sourceFileName = activeUploadName,
                            draftWords = draftWords,
                            busy = uploadBusy,
                            onBack = { vm.closeOverlay() },
                            onUpdateWord = { id, fn -> vm.updateDraftWord(id, fn) },
                            onRemoveWord = { vm.removeDraftWord(it) },
                            onApprove = { vm.approveDraftWordsAndBuildJourney() }
                        )

                        is AppOverlay.StoryMode -> StoryModeScreen(
                            state = storyState,
                            onBack = { vm.closeOverlay() },
                            onSpeak = { vm.speakEnglish(it) },
                            onRetry = { vm.launchStoryMode(ov.stageNumber) },
                            onReward = { vm.rewardStoryCompletion() }
                        )

                        is AppOverlay.DetectiveMode -> DetectiveModeScreen(
                            state = detectiveState,
                            onBack = { vm.closeOverlay() },
                            onSpeak = { vm.speakEnglish(it) },
                            onRetry = { vm.launchDetectiveMode(ov.stageNumber) },
                            onReward = { vm.rewardDetectiveCompletion() }
                        )

                        is AppOverlay.RadioMode -> RadioModeScreen(
                            state = radioState,
                            onBack = { vm.closeOverlay() },
                            onSpeak = { vm.speakEnglish(it) },
                            onRetry = { vm.launchRadioMode(ov.stageNumber) },
                            onReward = { vm.rewardRadioCompletion() }
                        )

                        AppOverlay.Support -> SupportScreen(
                            tickets = myTickets,
                            onBack = { vm.closeOverlay() },
                            onSubmitTicket = { s, m -> vm.submitTicket(s, m) }
                        )

                        AppOverlay.Admin -> if (vm.isAdmin) {
                            AdminScreen(
                                curricula = adminCurricula,
                                tickets = adminTickets,
                                onBack = { vm.closeOverlay() },
                                onCreateCurriculum = { t, d, p -> vm.adminCreateCurriculum(t, d, p) },
                                onTogglePublished = { vm.adminToggleCurriculum(it) },
                                onAddWordToCurriculum = { id, en, ar, ex -> vm.adminAddCurriculumWord(id, en, ar, ex) },
                                onDeleteCurriculum = { vm.adminDeleteCurriculum(it) },
                                onReplyTicket = { id, rep, res -> vm.adminReplyTicket(id, rep, res) }
                            )
                        } else {
                            LaunchedEffect(ov) { vm.closeOverlay() }
                        }

                        AppOverlay.VoiceSettings -> VoiceSettingsScreen(
                            profile = profile,
                            availableVoices = availableVoices,
                            onBack = { vm.closeOverlay() },
                            onPreview = { vm.speakEnglish(it) },
                            onSave = { acc, spd, vn -> vm.saveVoicePrefs(acc, spd, vn) }
                        )

                        AppOverlay.CharacterShop -> CharacterShopScreen(
                            profile = profile,
                            onBack = { vm.closeOverlay() },
                            onSelectCosmetic = { vm.buyOrEquipCosmetic(it) }
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppTab.JOURNEY -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
    AppTab.TEACHER -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    AppTab.VOCAB -> if (selected) Icons.Filled.Book else Icons.Outlined.Book
    AppTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
}
