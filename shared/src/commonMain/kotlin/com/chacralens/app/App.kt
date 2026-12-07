package com.chacralens.app

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chacralens.app.domain.usecase.SyncEngine
import androidx.lifecycle.compose.LifecycleResumeEffect
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.app_name
import com.chacralens.app.core.ui.ChacraTheme
import com.chacralens.app.di.appModule
import com.chacralens.app.feature.analyze.AnalyzeRoute
import com.chacralens.app.feature.assistant.AssistantRoute
import com.chacralens.app.feature.followup.FollowUpRoute
import com.chacralens.app.feature.guide.GuideDetailScreen
import com.chacralens.app.feature.guide.GuideScreen
import com.chacralens.app.feature.history.HistoryRoute
import com.chacralens.app.feature.settings.SettingsRoute
import com.chacralens.app.feature.result.ResultRoute
import com.chacralens.app.ml.DiseaseLabel
import com.chacralens.app.navigation.Destination
import com.chacralens.app.navigation.Navigator
import com.chacralens.app.navigation.TabItem
import com.chacralens.app.navigation.TabItems
import com.chacralens.app.platform.PlatformBackHandler
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.core.module.Module
import org.koin.dsl.module

private val WideLayoutBreakpoint = 840.dp

/**
 * Root composable shared by Android and Desktop.
 *
 * @param platformModule Koin module with the platform adapters (file storage).
 */
@Composable
@Preview
fun App(platformModule: Module = module {}) {
    KoinApplication(application = { modules(appModule, platformModule) }) {
        ChacraTheme {
            AppShell()
        }
    }
}

/** Adaptive shell: bottom bar on phones, navigation rail on wide windows (SPEC §2.2). */
@Composable
private fun AppShell(navigator: Navigator = koinInject()) {
    val backStack by navigator.backStack.collectAsStateWithLifecycle()
    val current = backStack.last()
    val currentTab = backStack.first() as Destination.Tab
    PlatformBackHandler(enabled = Navigator.canGoBack(backStack)) { navigator.back() }
    // Coming back to the app (for example after turning Wi-Fi on) syncs at once instead of waiting.
    val syncEngine: SyncEngine = koinInject()
    LifecycleResumeEffect(Unit) {
        syncEngine.requestSync()
        onPauseOrDispose { }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth >= WideLayoutBreakpoint) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize().safeDrawingPadding().consumeWindowInsets(WindowInsets.safeDrawing)) {
                    NavigationRail(
                        header = {
                            Text(
                                stringResource(Res.string.app_name),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        },
                    ) {
                        TabItems.forEach { item ->
                            NavigationRailItem(
                                selected = item.tab == currentTab,
                                onClick = { navigator.navigate(item.tab) },
                                icon = { Icon(item.icon, contentDescription = null) },
                                label = { Text(stringResource(item.label)) },
                            )
                        }
                    }
                    ScreenContent(current, navigator)
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TabItems.forEach { item -> BottomItem(item, item.tab == currentTab, navigator) }
                    }
                },
            ) { padding ->
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    // Consumed so screens can add imePadding() without counting the bottom bar twice.
                    modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
                ) {
                    ScreenContent(current, navigator)
                }
            }
        }
    }
}

@Composable
private fun RowScope.BottomItem(
    item: TabItem,
    selected: Boolean,
    navigator: Navigator,
) {
    NavigationBarItem(
        selected = selected,
        onClick = { navigator.navigate(item.tab) },
        icon = { Icon(item.icon, contentDescription = null) },
        // One line on every phone width: long labels are shortened instead of wrapping.
        label = { Text(stringResource(item.label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

@Composable
private fun ScreenContent(destination: Destination, navigator: Navigator) {
    when (destination) {
        Destination.Tab.ANALYZE -> AnalyzeRoute()
        Destination.Tab.HISTORY -> HistoryRoute()
        Destination.Tab.ASSISTANT -> AssistantRoute()
        Destination.Tab.GUIDE -> GuideScreen(onOpen = { navigator.navigate(Destination.GuideDetail(it.key)) })
        Destination.Settings -> SettingsRoute(onBack = { navigator.back() })
        Destination.FollowUps -> FollowUpRoute(onBack = { navigator.back() })
        Destination.Result -> ResultRoute(onBack = { navigator.back() })
        is Destination.GuideDetail -> {
            val label = DiseaseLabel.fromKey(destination.labelKey) ?: DiseaseLabel.HEALTHY
            GuideDetailScreen(label = label, onBack = { navigator.back() })
        }
    }
}
