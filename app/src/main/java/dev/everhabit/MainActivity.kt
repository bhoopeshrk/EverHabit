package dev.everhabit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import dagger.hilt.android.AndroidEntryPoint
import dev.everhabit.core.designsystem.theme.EverHabitTheme
import dev.everhabit.core.designsystem.theme.Spacing
import dev.everhabit.data.security.EncryptedDatabaseProvider
import dev.everhabit.data.security.PassphraseResult
import dev.everhabit.navigation.EverHabitNavHost
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var databaseProvider: EncryptedDatabaseProvider

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EverHabitTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val state by produceState<EncryptedDatabaseProvider.State?>(
                        initialValue = null,
                        key1 = databaseProvider,
                    ) {
                        value = withContext(Dispatchers.IO) { databaseProvider.state() }
                    }

                    when (val current = state) {
                        null -> LoadingSurface()
                        is EncryptedDatabaseProvider.State.Available -> EverHabitNavHost()
                        is EncryptedDatabaseProvider.State.Unavailable ->
                            DatabaseUnavailableScreen(reason = current.reason)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingSurface() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
    }
}

/**
 * Shown when the encrypted database cannot be opened. Deliberately has no "start over" action:
 * replacing the key or deleting the file would destroy user data silently.
 */
@Composable
private fun DatabaseUnavailableScreen(reason: PassphraseResult.Reason) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.screenMargin),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "Your habits can't be opened on this device",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = explanation(reason),
            modifier = Modifier.padding(top = Spacing.sm),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Nothing was deleted. Restoring a backup on a device where the key still exists " +
                "is the only supported recovery path.",
            modifier = Modifier.padding(top = Spacing.md),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
        Text(
            text = "reason: ${reason.name.lowercase()}",
            modifier = Modifier.padding(top = Spacing.md),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun explanation(reason: PassphraseResult.Reason): String = when (reason) {
    PassphraseResult.Reason.KEYSTORE_KEY_MISSING ->
        "The device key that protects your database is missing."
    PassphraseResult.Reason.ENVELOPE_MISSING ->
        "The protected database key is missing from this installation."
    PassphraseResult.Reason.ENVELOPE_MALFORMED ->
        "The protected database key is damaged."
    PassphraseResult.Reason.UNWRAP_FAILED ->
        "The protected database key could not be unlocked."
    PassphraseResult.Reason.KEYSTORE_ERROR ->
        "The device key store returned an error."
}
