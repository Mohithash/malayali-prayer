package com.malayaliprayer.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.domain.ChatGptPromptAction
import com.malayaliprayer.app.domain.LocalizedText

internal object ChatGptPromptLauncher {
    private const val CHATGPT_PACKAGE = "com.openai.chatgpt"

    fun openPrompt(context: Context, prompt: String) {
        val chatGptIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage(CHATGPT_PACKAGE)
            putExtra(Intent.EXTRA_TEXT, prompt)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val packageManager = context.packageManager
        val intent = if (chatGptIntent.resolveActivity(packageManager) != null) {
            chatGptIntent
        } else {
            Intent(Intent.ACTION_VIEW, webFallbackUri(prompt)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }

    internal fun webFallbackUri(prompt: String): Uri {
        return Uri.parse("https://chatgpt.com/?q=${Uri.encode(prompt)}")
    }
}

@Composable
internal fun ChatGptPromptActionsCard(
    title: LocalizedText,
    lang: Language,
    actions: List<ChatGptPromptAction>,
    subtitle: LocalizedText? = null,
    framed: Boolean = true
) {
    if (actions.isEmpty()) return
    val context = LocalContext.current

    @Composable
    fun Content() {
        Column(
            modifier = if (framed) Modifier.padding(16.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title.resolve(lang),
                style = MaterialTheme.typography.titleMedium
            )
            subtitle?.let {
                Text(
                    text = it.resolve(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            actions.forEach { action ->
                FilledTonalButton(
                    onClick = { ChatGptPromptLauncher.openPrompt(context, action.prompt) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(action.label.resolve(lang))
                }
            }
        }
    }

    if (framed) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Content()
        }
    } else {
        Content()
    }
}
