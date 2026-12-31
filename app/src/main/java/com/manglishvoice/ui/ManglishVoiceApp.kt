package com.manglishvoice.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewTreeObserver
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.manglishvoice.R
import com.manglishvoice.data.preferences.AppPreferences
import com.manglishvoice.history.SqliteHistoryRepository
import com.manglishvoice.speech.OfflineModelState
import com.manglishvoice.speech.RecognitionMode
import com.manglishvoice.speech.TinyAsrModelManager
import java.util.concurrent.Executors
import com.manglishvoice.ui.history.HistoryScreen
import com.manglishvoice.ui.home.HomeScreen
import com.manglishvoice.ui.navigation.AppScreen
import com.manglishvoice.ui.navigation.MainTab
import com.manglishvoice.ui.navigation.SetupStep
import com.manglishvoice.ui.settings.SettingsScreen
import com.manglishvoice.ui.setup.EnableKeyboardScreen
import com.manglishvoice.ui.setup.MicPermissionScreen
import com.manglishvoice.ui.setup.SelectKeyboardScreen
import com.manglishvoice.ui.setup.SystemSetupHelper

@Composable
fun ManglishVoiceApp(
    initialSetupStep: SetupStep? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val appPreferences = remember(context) { AppPreferences(context) }
    val historyRepository = remember(context) { SqliteHistoryRepository(context) }
    val modelManager = remember(context) { TinyAsrModelManager(context) }
    val modelExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { modelExecutor.shutdown() }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var activeSetupStep by rememberSaveable { mutableStateOf(initialSetupStep) }
    var inGuidedSetup by rememberSaveable { mutableStateOf(false) }
    var setupStatus by remember { mutableStateOf(SystemSetupHelper.readSetupStatus(context)) }
    var suggestionsEnabled by remember { mutableStateOf(appPreferences.isSuggestionsEnabled()) }
    var doubleSpacePeriodEnabled by remember { mutableStateOf(appPreferences.isDoubleSpacePeriodEnabled()) }
    var hapticFeedbackEnabled by remember { mutableStateOf(appPreferences.isHapticFeedbackEnabled()) }
    var keypressSoundEnabled by remember { mutableStateOf(appPreferences.isKeypressSoundEnabled()) }
    var numberRowEnabled by remember { mutableStateOf(appPreferences.isNumberRowEnabled()) }
    var keyboardHeight by remember { mutableStateOf(appPreferences.getKeyboardHeight()) }
    var personalWords by remember { mutableStateOf(appPreferences.getPersonalDictionary().toList()) }
    var autoCorrectionEnabled by remember { mutableStateOf(appPreferences.isAutoCorrectionEnabled()) }
    var recognitionMode by remember { mutableStateOf(appPreferences.getRecognitionMode()) }
    var offlineModelState by remember { mutableStateOf(modelManager.currentState()) }
    var historyEnabled by remember { mutableStateOf(appPreferences.isHistoryEnabled()) }
    var historyItems by remember { mutableStateOf(historyRepository.getAll()) }
    var hasRequestedMicOnce by rememberSaveable { mutableStateOf(false) }
    var isMicPermanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var setupErrorMessage by remember { mutableStateOf<String?>(null) }

    val refreshStatus: () -> Unit = {
        val updated = SystemSetupHelper.readSetupStatus(context)
        setupStatus = updated
        if (updated.isMicPermissionGranted) {
            isMicPermanentlyDenied = false
        }
        historyItems = historyRepository.getAll()
    }

    // Refresh live IME & permission status whenever the user returns from system settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Refresh when the window regains focus (e.g., after dismissing the system keyboard picker dialog).
    DisposableEffect(view) {
        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) {
                refreshStatus()
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        onDispose {
            if (view.viewTreeObserver.isAlive) {
                view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRequestedMicOnce = true
        setupErrorMessage = null
        if (granted) {
            isMicPermanentlyDenied = false
        } else {
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.RECORD_AUDIO
                )
            } ?: false
            isMicPermanentlyDenied = hasRequestedMicOnce && !shouldShowRationale
        }
        refreshStatus()
    }

    val currentScreen: AppScreen = activeSetupStep?.let { AppScreen.Setup(it) }
        ?: AppScreen.Tab(currentTab)

    val enableErrorText = stringResource(R.string.setup_enable_error)
    val selectErrorText = stringResource(R.string.setup_select_error)
    val appSettingsErrorText = stringResource(R.string.setup_mic_settings_error)

    val appVersion = remember(context) {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.1.0"
        } catch (_: Exception) {
            "0.1.0"
        }
    }

    val handleSetupBack: () -> Unit = {
        setupErrorMessage = null
        val step = activeSetupStep
        if (step != null && inGuidedSetup) {
            val prev = step.previous()
            activeSetupStep = prev
            if (prev == null) inGuidedSetup = false
        } else {
            activeSetupStep = null
            inGuidedSetup = false
        }
    }

    BackHandler(enabled = activeSetupStep != null || currentTab != MainTab.HOME) {
        if (activeSetupStep != null) {
            handleSetupBack()
        } else if (currentTab != MainTab.HOME) {
            currentTab = MainTab.HOME
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentScreen is AppScreen.Tab) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentTab == MainTab.HOME,
                        onClick = {
                            currentTab = MainTab.HOME
                            refreshStatus()
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.nav_home)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.HISTORY,
                        onClick = {
                            currentTab = MainTab.HISTORY
                            historyItems = historyRepository.getAll()
                        },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_history),
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.nav_history)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.SETTINGS,
                        onClick = {
                            currentTab = MainTab.SETTINGS
                            refreshStatus()
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.nav_settings)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (currentScreen) {
            is AppScreen.Tab -> when (currentScreen.tab) {
                MainTab.HOME -> HomeScreen(
                    setupStatus = setupStatus,
                    onOpenSetupStep = { step ->
                        setupErrorMessage = null
                        inGuidedSetup = false
                        activeSetupStep = step
                    },
                    onRefreshStatus = refreshStatus,
                    modifier = contentModifier
                )

                MainTab.HISTORY -> HistoryScreen(
                    items = historyItems,
                    historyEnabled = historyEnabled,
                    onEditItem = { id, newText ->
                        historyRepository.updateFinalText(id, newText)
                        historyItems = historyRepository.getAll()
                    },
                    onDeleteItem = { id ->
                        historyRepository.deleteById(id)
                        historyItems = historyRepository.getAll()
                    },
                    onClearAll = {
                        historyRepository.clearAll()
                        historyItems = emptyList()
                    },
                    onGoHome = { currentTab = MainTab.HOME },
                    modifier = contentModifier
                )

                MainTab.SETTINGS -> SettingsScreen(
                    setupStatus = setupStatus,
                    appVersion = appVersion,
                    suggestionsEnabled = suggestionsEnabled,
                    doubleSpacePeriodEnabled = doubleSpacePeriodEnabled,
                    hapticFeedbackEnabled = hapticFeedbackEnabled,
                    keypressSoundEnabled = keypressSoundEnabled,
                    numberRowEnabled = numberRowEnabled,
                    keyboardHeight = keyboardHeight,
                    personalWords = personalWords,
                    autoCorrectionEnabled = autoCorrectionEnabled,
                    recognitionMode = recognitionMode,
                    offlineModelState = offlineModelState,
                    historyEnabled = historyEnabled,
                    onSuggestionsEnabledChanged = { enabled ->
                        suggestionsEnabled = enabled
                        appPreferences.setSuggestionsEnabled(enabled)
                    },
                    onDoubleSpacePeriodChanged = { enabled ->
                        doubleSpacePeriodEnabled = enabled
                        appPreferences.setDoubleSpacePeriodEnabled(enabled)
                    },
                    onHapticFeedbackChanged = { enabled ->
                        hapticFeedbackEnabled = enabled
                        appPreferences.setHapticFeedbackEnabled(enabled)
                    },
                    onKeypressSoundChanged = { enabled ->
                        keypressSoundEnabled = enabled
                        appPreferences.setKeypressSoundEnabled(enabled)
                    },
                    onNumberRowChanged = { enabled ->
                        numberRowEnabled = enabled
                        appPreferences.setNumberRowEnabled(enabled)
                    },
                    onKeyboardHeightChanged = { height ->
                        keyboardHeight = height
                        appPreferences.setKeyboardHeight(height)
                    },
                    onAddPersonalWord = { word ->
                        if (appPreferences.addPersonalWord(word)) {
                            personalWords = appPreferences.getPersonalDictionary().toList()
                        }
                    },
                    onRemovePersonalWord = { word ->
                        appPreferences.removePersonalWord(word)
                        personalWords = appPreferences.getPersonalDictionary().toList()
                    },
                    onAutoCorrectionChanged = { enabled ->
                        autoCorrectionEnabled = enabled
                        appPreferences.setAutoCorrectionEnabled(enabled)
                    },
                    onRecognitionModeChanged = { mode ->
                        recognitionMode = mode
                        appPreferences.setRecognitionMode(mode)
                    },
                    onDownloadOfflineModel = {
                        if (offlineModelState !is OfflineModelState.Downloading) {
                            offlineModelState = OfflineModelState.Downloading(0f, "Starting download…")
                            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
                            modelExecutor.execute {
                                val result = modelManager.downloadAndInstall(
                                    onProgress = { progress, label ->
                                        mainHandler.post {
                                            offlineModelState = OfflineModelState.Downloading(progress, label)
                                        }
                                    }
                                )
                                mainHandler.post {
                                    offlineModelState = result.fold(
                                        onSuccess = { modelManager.currentState() },
                                        onFailure = { err ->
                                            OfflineModelState.Error(
                                                err.message ?: "Download failed — check connection"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    },
                    onDeleteOfflineModel = {
                        modelManager.deleteModel()
                        offlineModelState = modelManager.currentState()
                    },
                    onHistoryEnabledChanged = { enabled ->
                        historyEnabled = enabled
                        appPreferences.setHistoryEnabled(enabled)
                    },
                    onClearHistory = {
                        historyRepository.clearAll()
                        historyItems = emptyList()
                    },
                    onOpenSetupStep = { step ->
                        setupErrorMessage = null
                        inGuidedSetup = false
                        activeSetupStep = step
                    },
                    modifier = contentModifier
                )
            }

            is AppScreen.Setup -> when (currentScreen.step) {
                SetupStep.ENABLE_KEYBOARD -> EnableKeyboardScreen(
                    isEnabled = setupStatus.isKeyboardEnabled,
                    errorMessage = setupErrorMessage,
                    onBack = handleSetupBack,
                    onOpenKeyboardSettings = {
                        setupErrorMessage = if (SystemSetupHelper.openInputMethodSettings(context)) {
                            null
                        } else {
                            enableErrorText
                        }
                    },
                    onNext = {
                        setupErrorMessage = null
                        inGuidedSetup = true
                        activeSetupStep = SetupStep.ENABLE_KEYBOARD.next()
                    },
                    modifier = contentModifier
                )

                SetupStep.SELECT_KEYBOARD -> SelectKeyboardScreen(
                    isSelected = setupStatus.isKeyboardSelected,
                    errorMessage = setupErrorMessage,
                    onBack = handleSetupBack,
                    onOpenKeyboardPicker = {
                        setupErrorMessage = if (SystemSetupHelper.showInputMethodPicker(context)) {
                            null
                        } else {
                            selectErrorText
                        }
                    },
                    onNext = {
                        setupErrorMessage = null
                        inGuidedSetup = true
                        activeSetupStep = SetupStep.SELECT_KEYBOARD.next()
                    },
                    modifier = contentModifier
                )

                SetupStep.MIC_PERMISSION -> MicPermissionScreen(
                    isGranted = setupStatus.isMicPermissionGranted,
                    isPermanentlyDenied = isMicPermanentlyDenied,
                    errorMessage = setupErrorMessage,
                    onBack = handleSetupBack,
                    onRequestPermission = {
                        setupErrorMessage = null
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenAppSettings = {
                        setupErrorMessage = if (SystemSetupHelper.openAppSettings(context)) {
                            null
                        } else {
                            appSettingsErrorText
                        }
                    },
                    onDone = {
                        setupErrorMessage = null
                        inGuidedSetup = false
                        activeSetupStep = null
                        currentTab = MainTab.HOME
                        refreshStatus()
                    },
                    modifier = contentModifier
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
