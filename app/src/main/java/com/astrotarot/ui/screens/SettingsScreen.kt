package com.astrotarot.ui.screens

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.astrotarot.R
import com.astrotarot.data.BirthData
import com.astrotarot.data.ReminderTime
import com.astrotarot.ui.BirthDataDialog
import com.astrotarot.ui.LocalSoundManager
import com.astrotarot.ui.SoundSet
import com.astrotarot.ui.art.ArtPage
import com.astrotarot.ui.art.LilyFoot
import com.astrotarot.ui.art.PageTitle
import com.astrotarot.ui.art.PaperPanel
import com.astrotarot.ui.art.TextLink
import com.astrotarot.ui.art.Wave
import com.astrotarot.ui.art.drawZodiacRing
import com.astrotarot.ui.art.onPage
import com.astrotarot.ui.art.rememberSymbols
import com.astrotarot.ui.clockWords
import com.astrotarot.ui.shortPlace
import com.astrotarot.ui.theme.Brick
import com.astrotarot.ui.theme.Cream
import com.astrotarot.ui.theme.Ink
import com.astrotarot.ui.theme.PaleGold
import com.astrotarot.ui.theme.Rust
import com.astrotarot.ui.theme.Slate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Birth chart, daily reminder, sound and the Full Sky, each on its own sheet of paper.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    // Anything locked here opens the Full Sky page. See docs/monetization.md.
    fullSkyUnlocked: Boolean = false,
    onShowFullSky: () -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    // The birth chart (premium natal weighting, see NatalStore). natalEnabled mirrors the
    // "use my birth chart" switch; birthData is the saved chart (or null).
    natalEnabled: Boolean = false,
    onNatalEnabledChange: (Boolean) -> Unit = {},
    birthData: BirthData? = null,
    onSaveBirthData: (BirthData) -> Unit = {},
    onClearBirthData: () -> Unit = {},
    // The reminder mirrors DailySkyStore; notificationsDenied is true only when the reader
    // turned it on but declined the notification permission.
    reminderEnabled: Boolean = false,
    onReminderEnabledChange: (Boolean) -> Unit = {},
    reminderTime: ReminderTime = ReminderTime(8, 0),
    onReminderTimeChange: (hour: Int, minute: Int) -> Unit = { _, _ -> },
    notificationsDenied: Boolean = false,
) {
    val context = LocalContext.current
    val use24Hour = DateFormat.is24HourFormat(context)
    val sound = LocalSoundManager.current
    var showBirthDialog by rememberSaveable { mutableStateOf(false) }

    // Only reachable while unlocked (its row is not shown otherwise).
    if (showBirthDialog && fullSkyUnlocked) {
        BirthDataDialog(
            initial   = birthData,
            onSave    = onSaveBirthData,
            onClear   = onClearBirthData,
            onDismiss = { showBirthDialog = false },
        )
    }

    val symbols = rememberSymbols()
    ArtPage(modifier) { unit ->
        Box(
            Modifier.fillMaxWidth().drawBehind {
                onPage { drawZodiacRing(symbols, Offset(412f, -212f), 330f, 384f, CREST_ASCENDANT) }
            },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(unit * 206))
                // Side by side while they fit; with large type, one above the other.
                val stacked = LocalDensity.current.fontScale > 1.3f
                if (stacked) TextLink("‹  Back", onBack, Modifier.align(Alignment.Start).padding(start = 20.dp), Cream)
                Box(Modifier.fillMaxWidth()) {
                    if (!stacked) {
                        TextLink("‹  Back", onBack, Modifier.align(Alignment.CenterStart).padding(start = 20.dp), Cream)
                    }
                    PageTitle("Settings", Modifier.align(Alignment.Center))
                }
            }
        }

        Group("Your birth chart") {
            when {
                !fullSkyUnlocked -> {
                    LinkRow(
                        "Part of the Full Sky", "See", onShowFullSky,
                        note = "Your own chart weighs on every draw. A card can come forward because " +
                            "Saturn is crossing your natal Sun, and it tells you so.",
                    )
                }
                birthData == null -> {
                    LinkRow(
                        "Birth details", "Add", { showBirthDialog = true },
                        note = "Once they are in, your own chart weighs on every draw.",
                    )
                }
                else -> {
                    SwitchRowOnPaper(
                        "Use my birth chart", natalEnabled, onNatalEnabledChange,
                        note = if (natalEnabled) "Applied to every draw" else "Off. Draws use the sky alone.",
                    )
                    PaperRule()
                    LinkRow(
                        "Birth details", "Edit", { showBirthDialog = true },
                        note = birthWords(birthData, use24Hour),
                    )
                }
            }
        }

        Group("Daily reminder") {
            SwitchRowOnPaper(
                "Remind me each day", reminderEnabled, onReminderEnabledChange,
                note = if (reminderEnabled) null else "One quiet note about the sky, with today's card.",
            )
            // The time only means something while the reminder is on.
            if (reminderEnabled) {
                PaperRule()
                val at = LocalDate.EPOCH.atTime(reminderTime.hour, reminderTime.minute)
                LinkRow("Time", "around " + clockWords(at, use24Hour), {
                    TimePickerDialog(
                        context,
                        R.style.AstroPickerDialog,
                        { _, hour, minute -> onReminderTimeChange(hour, minute) },
                        reminderTime.hour,
                        reminderTime.minute,
                        use24Hour,
                    ).show()
                })
            }
            if (notificationsDenied) {
                Text(
                    "Notifications are off for Astro Tarot, so the reminder stays off. " +
                        "Allow them in your phone's settings, then turn this on again.",
                    color = Rust,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }

        if (sound != null) Group("Sound") {
            SwitchRowOnPaper("Music", sound.musicOn, { sound.musicOn = it })
            PaperRule()
            SwitchRowOnPaper("Card sounds", sound.cardSoundsOn, { sound.cardSoundsOn = it })
        }

        if (sound != null) Group("Sound set") {
            Column(Modifier.selectableGroup()) {
                SoundSet.entries.forEachIndexed { i, set ->
                    if (i > 0) PaperRule()
                    ChoiceRow(set.title, set.note, set == sound.soundSet, { sound.soundSet = set })
                }
            }
        }

        Group("Full Sky") {
            LinkRow(if (fullSkyUnlocked) "Unlocked on this phone" else "What is included", "See", onShowFullSky)
            if (!fullSkyUnlocked) {
                PaperRule()
                LinkRow("Restore purchases", "Check", onRestorePurchases)
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            "Your birth details stay on this phone.",
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            color = Cream,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 40.dp),
        )
        Spacer(Modifier.height(8.dp))
        Wave()
        Spacer(Modifier.weight(1f))
        LilyFoot(unit)
    }
}

/** Puts Libra and Virgo at the foot of the wheel that peeks over the top of a page. */
internal const val CREST_ASCENDANT = 90.0

private fun birthWords(birth: BirthData, use24Hour: Boolean): String {
    val zone = runCatching { ZoneId.of(birth.zoneId) }.getOrNull() ?: ZoneId.systemDefault()
    val born = Instant.ofEpochMilli(birth.birthUtcMillis).atZone(zone).toLocalDateTime()
    val day = born.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.US))
    val time = if (birth.timeUnknown) "time unknown" else clockWords(born, use24Hour)
    return "${shortPlace(birth.label)}  ·  $day, $time"
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        color = PaleGold,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 22.dp, bottom = 8.dp).semantics { heading() },
    )
    PaperPanel(Modifier.padding(horizontal = 23.dp), content)
}

@Composable
private fun PaperRule() =
    HorizontalDivider(color = PaperLine, modifier = Modifier.padding(horizontal = 14.dp))

private val PaperLine = Color(0xFFB99A5E)

@Composable
private fun RowWords(label: String, note: String?, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
        if (note != null) Text(note, style = MaterialTheme.typography.labelMedium, color = Slate)
    }
}

/** A row that goes somewhere, with the current value or an action at its right. */
@Composable
private fun LinkRow(label: String, value: String, onClick: () -> Unit, note: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        RowWords(label, note, Modifier.weight(1f))
        Text(
            "$value  ›",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = Rust,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 150.dp),
        )
    }
}

/** A row with a switch. The whole row can be tapped, and is read out as one control. */
@Composable
private fun SwitchRowOnPaper(
    label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, note: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        RowWords(label, note, Modifier.weight(1f))
        ArtSwitch(checked)
    }
}

/** One of several, of which only one can be chosen. */
@Composable
private fun ChoiceRow(label: String, note: String, chosen: Boolean, onChoose: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onChoose)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        RowWords(label, note, Modifier.weight(1f))
        Canvas(Modifier.size(26.dp)) {
            drawCircle(Ink, size.width / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            if (chosen) drawCircle(Brick, size.width / 2 - 6.dp.toPx())
        }
    }
}

/** The switch itself, for show only: the row around it does the switching. */
@Composable
internal fun ArtSwitch(checked: Boolean) {
    val slide by animateFloatAsState(if (checked) 1f else 0f, label = "switch")
    Canvas(Modifier.size(width = 50.dp, height = 28.dp)) {
        val line = 2.dp.toPx()
        val r = size.height / 2
        val track = Size(size.width - line, size.height - line)
        drawRoundRect(lerp(SwitchOff, Brick, slide), Offset(line / 2, line / 2), track, CornerRadius(r))
        drawRoundRect(Ink, Offset(line / 2, line / 2), track, CornerRadius(r), Stroke(line))
        val at = Offset(r + (size.width - 2 * r) * slide, r)
        drawCircle(Cream, r - 4.5.dp.toPx(), at)
        drawCircle(Ink, r - 4.5.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
    }
}

private val SwitchOff = Color(0xFF53697A)
