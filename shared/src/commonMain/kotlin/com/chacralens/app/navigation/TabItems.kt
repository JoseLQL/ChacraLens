package com.chacralens.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import chacralens.shared.generated.resources.Res
import chacralens.shared.generated.resources.tab_analyze
import chacralens.shared.generated.resources.tab_assistant
import chacralens.shared.generated.resources.tab_guide
import chacralens.shared.generated.resources.tab_history
import chacralens.shared.generated.resources.tab_settings
import org.jetbrains.compose.resources.StringResource

/** One entry of the bottom bar / navigation rail. */
data class TabItem(val tab: Destination.Tab, val label: StringResource, val icon: ImageVector)

/** Tabs in display order. */
val TabItems: List<TabItem> = listOf(
    TabItem(Destination.Tab.ANALYZE, Res.string.tab_analyze, Icons.Filled.Home),
    TabItem(Destination.Tab.HISTORY, Res.string.tab_history, Icons.Filled.DateRange),
    TabItem(Destination.Tab.ASSISTANT, Res.string.tab_assistant, Icons.Filled.Face),
    TabItem(Destination.Tab.GUIDE, Res.string.tab_guide, Icons.Filled.Info),
    TabItem(Destination.Tab.SETTINGS, Res.string.tab_settings, Icons.Filled.Settings),
)
