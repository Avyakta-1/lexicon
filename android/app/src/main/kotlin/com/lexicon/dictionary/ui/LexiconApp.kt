package com.lexicon.dictionary.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.lexicon.dictionary.data.*
import com.lexicon.dictionary.model.ExploreTopic
import com.lexicon.dictionary.ui.screens.*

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
    val settings by settingsStore.state.collectAsState()
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var backStack by remember { mutableStateOf<List<AppDestination>>(emptyList()) }

    fun push(dest: AppDestination) {
        backStack = backStack + dest
    }

    fun pop() {
        if (backStack.isNotEmpty()) backStack = backStack.dropLast(1)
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.HOME -> HomeScreen(
                    database = database,
                    vocabulary = vocabulary,
                    speech = speech,
                    settings = settings,
                    onOpenWord = { id -> push(AppDestination.Word(id)) },
                    onOpenTopic = { topic -> push(AppDestination.Topic(topic)) },
                    onJumpToSearch = { selectedTab = AppTab.SEARCH },
                    onJumpToLearn = { selectedTab = AppTab.LEARN }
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
    }
}
