package com.rukinpavel.wordlyapp

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.play.core.install.model.ActivityResult
import com.rukinpavel.wordlyapp.core.domain.repository.AppPreferencesRepository
import com.rukinpavel.wordlyapp.core.navigation.FeatureNavGraph
import com.rukinpavel.wordlyapp.core.navigation.GameRoute
import com.rukinpavel.wordlyapp.core.navigation.OnboardingRoute
import com.rukinpavel.wordlyapp.core.platform.android.NotificationHelper
import com.rukinpavel.wordlyapp.core.platform.android.UpdateManager
import com.rukinpavel.wordlyapp.core.ui.LocalAppLocale
import com.rukinpavel.wordlyapp.core.ui.LocalLocalizedContext
import com.rukinpavel.wordlyapp.core.ui.WordlyDialog
import com.rukinpavel.wordlyapp.core.ui.WordlyDialogButton
import com.rukinpavel.wordlyapp.core.ui.WordlyTheme
import com.rukinpavel.wordlyapp.core.ui.getAppLocale
import com.rukinpavel.wordlyapp.core.ui.localizedContext
import com.rukinpavel.wordlyapp.core.ui.localizedString
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var navGraph: FeatureNavGraph

    @Inject
    lateinit var updateManager: UpdateManager

    @Inject
    lateinit var appPreferencesRepository: AppPreferencesRepository

    private val showNotificationDialogState = mutableStateOf(false)
    private var notificationDialogShown = false

    private val updateResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        when (result.resultCode) {
            RESULT_OK -> {
                // Обновление принято
            }

            RESULT_CANCELED -> {
                // Обновление отклонено пользователем
            }

            ActivityResult.RESULT_IN_APP_UPDATE_FAILED -> {
                // Ошибка обновления
            }
        }
    }

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        lifecycleScope.launch {
            appPreferencesRepository.updateNotificationsEnabled(isGranted)
            if (isGranted) {
                NotificationHelper.scheduleDailyReminder(this@MainActivity)
            } else {
                NotificationHelper.cancelDailyReminder(this@MainActivity)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notificationDialogShown = savedInstanceState?.getBoolean("notification_dialog_shown", false) ?: false
        updateManager.setupLauncher(updateResultLauncher)

        NotificationHelper.createNotificationChannel(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!notificationDialogShown &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                showNotificationDialogState.value = true
                notificationDialogShown = true
            } else if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                NotificationHelper.scheduleDailyReminder(this)
            }
        } else {
            NotificationHelper.scheduleDailyReminder(this)
        }

        if (BuildConfig.DEBUG) {
            val testDeviceIds = listOf("6C495C26EF9C34868949A080DE386002")
            val configuration = RequestConfiguration.Builder().setTestDeviceIds(testDeviceIds).build()
            MobileAds.setRequestConfiguration(configuration)
        }

        MobileAds.initialize(this)
        enableEdgeToEdge()

        configureOrientation()

        setContent {
            val viewModel: AppViewModel = hiltViewModel()
            val isTutorialCompleted by viewModel.isTutorialCompleted.collectAsStateWithLifecycle()
            val language by viewModel.language.collectAsStateWithLifecycle()

            val locale =
                remember(language) {
                    getAppLocale(language)
                }

            val context = LocalContext.current
            val localizedContext =
                remember(context, locale) {
                    context.localizedContext(locale)
                }

            val dispatcherOwner = rememberNavigationEventDispatcherOwner(parent = null)
            val onBackPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

            DisposableEffect(dispatcherOwner, onBackPressedDispatcher) {
                val inputRef =
                    object {
                        lateinit var input: BridgingNavigationEventInput
                    }
                val callback =
                    object : OnBackPressedCallback(false) {
                        override fun handleOnBackStarted(backEvent: BackEventCompat) {
                            inputRef.input.backStarted(backEvent.toNavigationEvent())
                        }

                        override fun handleOnBackProgressed(backEvent: BackEventCompat) {
                            inputRef.input.backProgressed(backEvent.toNavigationEvent())
                        }

                        override fun handleOnBackPressed() {
                            inputRef.input.backCompleted()
                        }

                        override fun handleOnBackCancelled() {
                            inputRef.input.backCancelled()
                        }
                    }

                inputRef.input = BridgingNavigationEventInput(callback)
                dispatcherOwner.navigationEventDispatcher.addInput(inputRef.input)
                onBackPressedDispatcher?.addCallback(callback)

                onDispose {
                    callback.remove()
                }
            }

            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides dispatcherOwner,
                LocalAppLocale provides locale,
                LocalLocalizedContext provides localizedContext,
            ) {
                WordlyTheme {
                    val showDialog by showNotificationDialogState
                    if (showDialog) {
                        WordlyDialog(
                            onDismissRequest = { showNotificationDialogState.value = false },
                            title = localizedString(
                                com.rukinpavel.wordlyapp.core.ui.R.string.notification_dialog_title,
                            ),
                            text = {
                                Text(
                                    text = localizedString(
                                        com.rukinpavel.wordlyapp.core.ui.R.string.notification_dialog_message,
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            },
                            confirmButton = {
                                WordlyDialogButton(
                                    onClick = {
                                        showNotificationDialogState.value = false
                                        requestNotificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        )
                                    },
                                    text = localizedString(
                                        com.rukinpavel.wordlyapp.core.ui.R.string.notification_dialog_allow,
                                    ),
                                )
                            },
                            dismissButton = {
                                WordlyDialogButton(
                                    onClick = {
                                        showNotificationDialogState.value = false
                                        lifecycleScope.launch {
                                            appPreferencesRepository.updateNotificationsEnabled(false)
                                            NotificationHelper.cancelDailyReminder(this@MainActivity)
                                        }
                                    },
                                    text = localizedString(
                                        com.rukinpavel.wordlyapp.core.ui.R.string.notification_dialog_later,
                                    ),
                                    isPrimary = false,
                                )
                            },
                        )
                    }

                    val completed = isTutorialCompleted ?: return@WordlyTheme
                    val startRoute: NavKey = if (completed) GameRoute else OnboardingRoute
                    val backStack = rememberNavBackStack(startRoute)

                    LaunchedEffect(isTutorialCompleted) {
                        val isCompleted = isTutorialCompleted ?: return@LaunchedEffect
                        if (!isCompleted && !backStack.contains(OnboardingRoute)) {
                            backStack.add(OnboardingRoute)
                        }
                    }

                    NavDisplay(
                        backStack = backStack,
                        onBack = {
                            if (backStack.size > 1) {
                                backStack.removeLastOrNull()
                            } else {
                                finish()
                            }
                        },
                        entryProvider = { key ->
                            navGraph.getEntry(
                                key = key,
                                onNavigate = { route -> backStack.add(route) },
                                onBack = {
                                    if (key is OnboardingRoute) {
                                        viewModel.completeTutorial()
                                        backStack.add(GameRoute)
                                        backStack.remove(OnboardingRoute)
                                    } else {
                                        if (backStack.size > 1) {
                                            backStack.removeLastOrNull()
                                        } else {
                                            finish()
                                        }
                                    }
                                },
                            )
                        },
                    )
                }
            }
        }
    }

    private class BridgingNavigationEventInput(private val callback: OnBackPressedCallback) : NavigationEventInput() {
        override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
            callback.isEnabled = hasEnabledHandlers
        }

        fun backStarted(event: NavigationEvent) = dispatchOnBackStarted(event)

        fun backProgressed(event: NavigationEvent) = dispatchOnBackProgressed(event)

        fun backCancelled() = dispatchOnBackCancelled()

        fun backCompleted() = dispatchOnBackCompleted()
    }

    override fun onResume() {
        super.onResume()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("notification_dialog_shown", notificationDialogShown || showNotificationDialogState.value)
    }

    private fun configureOrientation() {
        val isTablet = resources.configuration.smallestScreenWidthDp >= 600

        requestedOrientation =
            if (isTablet) {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
    }
}
