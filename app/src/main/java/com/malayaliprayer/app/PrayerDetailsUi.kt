@file:OptIn(ExperimentalLayoutApi::class)

package com.malayaliprayer.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.malayaliprayer.app.alerts.AlertScheduler
import com.malayaliprayer.app.data.AppState
import com.malayaliprayer.app.data.CalculationMethod
import com.malayaliprayer.app.data.Language
import com.malayaliprayer.app.data.PrayerTime
import com.malayaliprayer.app.domain.ChatGptPromptFactory
import com.malayaliprayer.app.domain.Formatters
import com.malayaliprayer.app.domain.PrayerDetailsGuide
import com.malayaliprayer.app.domain.PrayerDetailsItem
import com.malayaliprayer.app.domain.PrayerDetailsSection
import com.malayaliprayer.app.domain.Strings

@Composable
internal fun PrayerDetailsScreen(
    state: AppState,
    prayerTime: PrayerTime,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onToggleItem: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val lang = state.settings.language
    val haptics = LocalHapticFeedback.current
    val method = state.settings.calculationProfile.method
    val iqamahTime = remember(prayerTime, state.settings.selectedIqamaProfile) {
        AlertScheduler.iqamaTime(prayerTime.name, prayerTime.time, state.settings.selectedIqamaProfile)
    }
    val content = remember(prayerTime.name, method) {
        PrayerDetailsGuide.content(prayerTime.name, method)
    }
    val checked = PrayerDetailsGuide.checkedItems(state, prayerTime.time.toLocalDate(), prayerTime.name)
    var expandedSections by rememberSaveable(prayerTime.name.name, prayerTime.time.toLocalDate().toString()) {
        mutableStateOf(listOf("sunnah", "after-prayer"))
    }

    LazyColumn(
        modifier = Modifier,
        contentPadding = prayerDetailsPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PrayerDetailsHeroCard(
                prayerTime = prayerTime,
                iqamahTime = iqamahTime,
                method = method,
                content = content,
                lang = lang,
                onBack = onBack
            )
        }
        items(content.sections, key = { it.id }) { section ->
            PrayerDetailsSectionCard(
                section = section,
                expanded = section.id in expandedSections,
                checked = checked,
                lang = lang,
                onToggleExpanded = {
                    expandedSections = if (section.id in expandedSections) {
                        expandedSections - section.id
                    } else {
                        expandedSections + section.id
                    }
                },
                onToggleItem = { itemId ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleItem(itemId)
                }
            )
        }
        item {
            ChatGptPromptActionsCard(
                title = com.malayaliprayer.app.domain.LocalizedText(
                    en = "Ask ChatGPT",
                    ml = "ChatGPT-നോട് ചോദിക്കുക"
                ),
                lang = lang,
                subtitle = com.malayaliprayer.app.domain.LocalizedText(
                    en = "Opens ChatGPT with a ready-made prompt.",
                    ml = "തയ്യാറായ prompt ഉപയോഗിച്ച് ChatGPT തുറക്കും."
                ),
                actions = ChatGptPromptFactory.prayerDetailsActions(prayerTime, method, lang)
            )
        }
    }
}

@Composable
private fun PrayerDetailsHeroCard(
    prayerTime: PrayerTime,
    iqamahTime: java.time.ZonedDateTime,
    method: CalculationMethod,
    content: com.malayaliprayer.app.domain.PrayerDetailsContent,
    lang: Language,
    onBack: () -> Unit
) {
    val shape = MaterialTheme.shapes.large
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(prayerDetailsHeroBrush())
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier.padding(start = 18.dp, top = 16.dp, end = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = backLabel(lang),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column {
                        Text(
                            text = content.screenTitle.resolve(lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = content.heroHint.resolve(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.84f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                PrayerDetailsBadge(
                    text = Formatters.date(prayerTime.time.toLocalDate()),
                    containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = Formatters.prayerName(prayerTime.name, lang),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = methodLine(method, lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                PrayerHeaderTile(
                    modifier = Modifier.weight(1f),
                    label = azanLabel(lang),
                    value = Formatters.time(prayerTime.time)
                )
                PrayerHeaderTile(
                    modifier = Modifier.weight(1f),
                    label = iqamahLabel(lang),
                    value = Formatters.time(iqamahTime)
                )
            }
        }
    }
}

@Composable
private fun PrayerDetailsSectionCard(
    section: PrayerDetailsSection,
    expanded: Boolean,
    checked: Set<String>,
    lang: Language,
    onToggleExpanded: () -> Unit,
    onToggleItem: (String) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = section.title.resolve(lang),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = section.subtitle.resolve(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onToggleExpanded) {
                    Text(toggleLabel(expanded, lang))
                }
            }

            if (section.badges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    section.badges.forEach { badge ->
                        PrayerDetailsBadge(text = badge.resolve(lang))
                    }
                }
            }

            section.note?.let { note ->
                Text(
                    text = note.resolve(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    section.items.forEach { item ->
                        PrayerDetailsChecklistRow(
                            item = item,
                            checked = item.id in checked,
                            lang = lang,
                            onToggle = { onToggleItem(item.id) }
                        )
                    }
                }
                section.sourceNote?.let { source ->
                    Text(
                        text = source.resolve(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerDetailsChecklistRow(
    item: PrayerDetailsItem,
    checked: Boolean,
    lang: Language,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            ),
        shape = MaterialTheme.shapes.medium,
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.Done,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title.resolve(lang),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                item.supporting?.let { supporting ->
                    Text(
                        text = supporting.resolve(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item.badge?.let { badge ->
                PrayerDetailsBadge(
                    text = badge,
                    containerColor = if (checked) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

@Composable
private fun PrayerHeaderTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PrayerDetailsBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(shape = CircleShape, color = containerColor) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun prayerDetailsPadding(contentPadding: PaddingValues): PaddingValues {
    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return PaddingValues(
        start = 16.dp,
        top = contentPadding.calculateTopPadding() + statusInset + 8.dp,
        end = 16.dp,
        bottom = contentPadding.calculateBottomPadding() + 18.dp
    )
}

@Composable
private fun prayerDetailsHeroBrush(): Brush {
    return Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.secondary
        )
    )
}

private fun toggleLabel(expanded: Boolean, lang: Language): String {
    return if (lang == Language.EN) {
        if (expanded) "Hide" else "Show"
    } else {
        if (expanded) "മറയ്ക്കുക" else "തുറക്കുക"
    }
}

private fun backLabel(lang: Language): String {
    return if (lang == Language.EN) "Back" else "തിരികെ"
}

private fun azanLabel(lang: Language): String {
    return if (lang == Language.EN) "Azan" else "അസാൻ"
}

private fun iqamahLabel(lang: Language): String {
    return if (lang == Language.EN) "Iqamah" else "ഇഖാമത്ത്"
}

private fun methodLine(method: CalculationMethod, lang: Language): String {
    return if (lang == Language.EN) {
        "Current method: ${Strings.method(method, lang)}"
    } else {
        "നിലവിലെ രീതി: ${Strings.method(method, lang)}"
    }
}
