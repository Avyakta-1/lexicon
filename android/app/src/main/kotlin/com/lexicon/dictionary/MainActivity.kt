package com.lexicon.dictionary

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexicon.dictionary.data.*
import com.lexicon.dictionary.model.AppAppearance
import com.lexicon.dictionary.ui.LexiconApp
import com.lexicon.dictionary.ui.theme.LexiconColors
import com.lexicon.dictionary.ui.theme.LexiconTheme

class MainActivity : ComponentActivity() {
    private var speechService: SpeechService? = null
    private var dictionaryDb: DictionaryDatabase? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val settingsStore = AppSettings(applicationContext)
        val vocabulary = UserVocabularyStore(applicationContext)
        val speech = SpeechService(applicationContext).also { speechService = it }

        setContent {
            val settings by settingsStore.state.collectAsState()
            val dark = when (settings.appearance) {
                AppAppearance.SYSTEM -> isSystemInDarkTheme()
                AppAppearance.LIGHT -> false
                AppAppearance.DARK -> true
            }

            // Sync transparent status & gesture bars with active Light / OLED Dark theme
            SideEffect {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            var database by remember { mutableStateOf<DictionaryDatabase?>(null) }
            var errorMessage by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                try {
                    val file = DatabaseInstaller.ensureInstalled(applicationContext)
                    val db = DictionaryDatabase(file)
                    dictionaryDb = db
                    database = db
                } catch (t: Throwable) {
                    errorMessage = t.localizedMessage ?: "Failed to prepare offline dictionary."
                }
            }

            LexiconTheme(appearance = settings.appearance) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val readyDb = database
                    when {
                        readyDb != null -> LexiconApp(
                            database = readyDb,
                            vocabulary = vocabulary,
                            speech = speech,
                            settingsStore = settingsStore
                        )
                        errorMessage != null -> Box(
                            modifier = Modifier.fillMaxSize().padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Dictionary Unavailable", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Lexicon",
                                    fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords),
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Preparing offline dictionary…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        speechService?.shutdown()
        dictionaryDb?.close()
        super.onDestroy()
    }
}
