package com.lexicon.dictionary.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexicon.dictionary.data.*
import com.lexicon.dictionary.model.ExploreTopic
import com.lexicon.dictionary.ui.screens.*
import com.lexicon.dictionary.ui.theme.LocalIosPalette

enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    SEARCH("Search", Icons.Rounded.Search),
    FAVOURITES("Favourites", Icons.Rounded.Bookmark),
    LEARN("Learn", Icons.Rounded.School),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

sealed interface AppDestination {
    data class Word(val wordId: Int) : AppDestination
    data class Topic(val topic: ExploreTopic) : AppDestination
    data class CollectionDetail(val collectionId: String) : AppDestination
    data object Licenses : AppDestination
}

@Composable
fun LexiconApp(
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    speech: SpeechService,
    settingsStore: AppSettings
) {
    val palette = LocalIosPalette.current
    val settings by settingsStore.state.collectAsState()
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var tabHistory by remember { mutableStateOf<List<AppTab>>(emptyList()) }
    var backStack by remember { mutableStateOf<List<AppDestination>>(emptyList()) }

    fun push(dest: AppDestination) {
        backStack = backStack + dest
    }

    fun pop() {
        if (backStack.isNotEmpty()) backStack = backStack.dropLast(1)
    }

    fun selectTab(tab: AppTab) {
        if (tab == selectedTab) return
        if (tab == AppTab.HOME) {
            tabHistory = emptyList()
        } else {
            tabHistory = (tabHistory.filterNot { it == selectedTab } + selectedTab).takeLast(4)
        }
        selectedTab = tab
    }

    // Intercept Android Back button / predictive back gesture so it navigates within the app
    BackHandler(enabled = backStack.isNotEmpty()) {
        pop()
    }
    BackHandler(enabled = backStack.isEmpty() && (tabHistory.isNotEmpty() || selectedTab != AppTab.HOME)) {
        if (tabHistory.isNotEmpty()) {
            val previous = tabHistory.last()
            tabHistory = tabHistory.dropLast(1)
            selectedTab = previous
        } else {
            selectedTab = AppTab.HOME
        }
    }

    val currentOverlay = backStack.lastOrNull()
    if (currentOverlay != null) {
        when (currentOverlay) {
            is AppDestination.Word -> WordDetailScreen(
                wordId = currentOverlay.wordId,
                database = database,
                vocabulary = vocabulary,
                speech = speech,
                settings = settings,
                onBack = ::pop,
                onOpenWord = { id -> push(AppDestination.Word(id)) }
            )
            is AppDestination.Topic -> TopicExploreScreen(
                topic = currentOverlay.topic,
                database = database,
                settings = settings,
                onBack = ::pop,
                onOpenWord = { id -> push(AppDestination.Word(id)) }
            )
            is AppDestination.CollectionDetail -> CollectionDetailScreen(
                collectionId = currentOverlay.collectionId,
                vocabulary = vocabulary,
                settings = settings,
                onBack = ::pop,
                onOpenWord = { id -> push(AppDestination.Word(id)) }
            )
            AppDestination.Licenses -> LicensesScreen(onBack = ::pop)
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Content scrolls seamlessly underneath the floating Liquid Glass tab bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            when (selectedTab) {
                AppTab.HOME -> HomeScreen(
                    database = database,
                    vocabulary = vocabulary,
                    speech = speech,
                    settings = settings,
                    onOpenWord = { id -> push(AppDestination.Word(id)) },
                    onOpenTopic = { topic -> push(AppDestination.Topic(topic)) },
                    onJumpToSearch = { selectTab(AppTab.SEARCH) },
                    onJumpToLearn = { selectTab(AppTab.LEARN) }
                )
                AppTab.SEARCH -> SearchScreen(
                    database = database,
                    vocabulary = vocabulary,
                    settings = settings,
                    onOpenWord = { id -> push(AppDestination.Word(id)) }
                )
                AppTab.FAVOURITES -> FavouritesScreen(
                    vocabulary = vocabulary,
                    settings = settings,
                    onOpenWord = { id -> push(AppDestination.Word(id)) },
                    onOpenCollection = { id -> push(AppDestination.CollectionDetail(id)) }
                )
                AppTab.LEARN -> LearnScreen(
                    database = database,
                    vocabulary = vocabulary,
                    speech = speech,
                    settings = settings
                )
                AppTab.SETTINGS -> SettingsScreen(
                    database = database,
                    vocabulary = vocabulary,
                    speech = speech,
                    settingsStore = settingsStore,
                    onOpenLicenses = { push(AppDestination.Licenses) }
                )
            }
        }

        // iOS 26-style Floating Liquid Glass Tab Bar
        IosFloatingTabBar(
            selectedTab = selectedTab,
            hapticsEnabled = settings.hapticsEnabled,
            onSelect = ::selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun IosFloatingTabBar(
    selectedTab: AppTab,
    hapticsEnabled: Boolean,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalIosPalette.current
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = palette.glassSurface,
        border = BorderStroke(0.75.dp, palette.glassBorder),
        shadowElevation = if (palette.isDark) 0.dp else 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (palette.isDark) Color(0xFF2C2C2E) else Color(0xFFE8EDF3)
                    } else Color.Transparent,
                    animationSpec = tween(durationMillis = 160),
                    label = "tabPill"
                )
                val tintColor by animateColorAsState(
                    targetValue = if (isSelected) palette.accent else palette.label.copy(alpha = 0.72f),
                    animationSpec = tween(durationMillis = 160),
                    label = "tabTint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(tab)
                        }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tintColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tintColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
