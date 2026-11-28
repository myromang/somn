package dev.vic41148.somn.feature.tracking.ui

import androidx.compose.ui.res.stringResource
import dev.vic41148.somn.feature.tracking.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.vic41148.somn.core.ui.components.ColorLegendItem
import dev.vic41148.somn.core.ui.components.HypnogramWithTable
import dev.vic41148.somn.core.ui.components.MetricChip
import dev.vic41148.somn.core.ui.components.PillRow
import dev.vic41148.somn.core.ui.components.SleepCard
import dev.vic41148.somn.core.ui.components.SleepScoreRing
import dev.vic41148.somn.core.ui.theme.StageAwake
import dev.vic41148.somn.core.ui.theme.StageDeep
import dev.vic41148.somn.core.ui.theme.StageLight
import dev.vic41148.somn.core.ui.theme.StageRem
import dev.vic41148.somn.core.domain.model.AudioEventType
import dev.vic41148.somn.feature.tracking.SleepTrackingViewModel

@Composable
fun MorningReviewScreen(
    sessionId: Long,
    onDone: () -> Unit,
    viewModel: SleepTrackingViewModel = hiltViewModel()
) {
    val sessionFlow by viewModel.observeSession(sessionId).collectAsState(initial = null)
    val lastScore by viewModel.lastScore.collectAsState()
    val epochs by viewModel.epochs.collectAsState()
    val audioEvents by viewModel.audioEvents.collectAsState()

    var selectedMood by rememberSaveable { mutableIntStateOf(0) }
    var notes by rememberSaveable { mutableStateOf("") }

    // This screen renders the session it was opened for (the sessionId argument), never the
    // shared lastSession flow. The stop path fills lastSession asynchronously and can race this
    // screen's creation, so a relaunch mid-flow used to show a stale session from a previous
    // night. The detail data (score explanation, epochs, audio) loads once the session row
    // arrives, so it cannot race the stop path's commit either.
    LaunchedEffect(sessionFlow?.id) {
        sessionFlow?.let { viewModel.loadSessionDetail(it.id) }
    }

    val session = sessionFlow ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.tracking_good_morning),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Incomplete-night banner (REL-02): tracking stopped early, e.g. app/service was killed
        if (session.isPartial) {
            SleepCard(
                title = stringResource(R.string.tracking_section_incomplete_night),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = stringResource(R.string.tracking_tracking_stopped_early_this_session_may_be_missing_data_from_later_in_the_night),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Oversleep banner (SESS-03)
        if (session.isOversleep) {
            SleepCard(
                title = stringResource(R.string.tracking_section_oversleep_detected),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = stringResource(R.string.tracking_copy_this_session_ran_well_beyond_your_target_sleep_duration_oversleeping_can_leave_you_groggy_consider_a_consistent_wake_time_even_on_rest_days),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Sleep Score
        SleepScoreRing(
            score = session.sleepScore,
            size = 140.dp,
            strokeWidth = 10.dp
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Score explanation
        lastScore?.let { score ->
            Text(
                text = score.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Hypnogram
        if (epochs.isNotEmpty()) {
            SleepCard(title = stringResource(R.string.tracking_section_sleep_stages)) {
                val hypnogramStages = remember(epochs) { epochs.map { it.stage } }
                HypnogramWithTable(
                    stages = hypnogramStages,
                    modifier = Modifier.fillMaxWidth(),
                    height = 100.dp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ColorLegendItem(color = StageAwake, label = "Awake")
                    ColorLegendItem(color = StageRem, label = "REM")
                    ColorLegendItem(color = StageLight, label = "Light")
                    ColorLegendItem(color = StageDeep, label = "Deep")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Sickness Flag Card
        if (session.coughEventCount >= 3) {
            SleepCard(
                title = stringResource(R.string.tracking_section_health_alert),
                containerColor = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.tracking_unusual_breathing_patterns_detected),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = stringResource(R.string.tracking_we_noticed_frequent_coughing_during_the_night_monitor_your_symptoms),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Key metrics
        SleepCard(title = stringResource(R.string.tracking_section_sleep_stats)) {
            PillRow {
                val hours = session.sleepDurationMinutes / 60
                val mins = session.sleepDurationMinutes % 60
                MetricChip(label = "Duration", value = "${hours}h ${mins}m", modifier = Modifier.weight(1f).fillMaxHeight())
                MetricChip(label = "Efficiency", value = "${session.sleepEfficiency.toInt()}%", modifier = Modifier.weight(1f).fillMaxHeight())
            }
            Spacer(modifier = Modifier.height(8.dp))
            PillRow {
                MetricChip(label = "Deep Sleep", value = "${session.deepSleepPercent.toInt()}%", modifier = Modifier.weight(1f).fillMaxHeight())
                MetricChip(label = "Wake Events", value = "${session.wakeEvents}", modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Audio Events
        if (audioEvents.isNotEmpty()) {
            SleepCard(title = stringResource(R.string.tracking_section_audio_events)) {
                PillRow {
                    val snoreCount = audioEvents.count { it.type == AudioEventType.SNORE }
                    val coughCount = audioEvents.count { it.type == AudioEventType.COUGH }
                    val talkCount = audioEvents.count { it.type == AudioEventType.TALK }
                    MetricChip(label = "Snoring", value = "$snoreCount", modifier = Modifier.weight(1f).fillMaxHeight())
                    MetricChip(label = "Coughs", value = "$coughCount", modifier = Modifier.weight(1f).fillMaxHeight())
                    MetricChip(label = "Talking", value = "$talkCount", modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Mood rating, one full-width radio row per mood so labels never wrap.
        SleepCard(title = "How do you feel?") {
            Column(modifier = Modifier.fillMaxWidth()) {
                val moods = listOf("Exhausted" to 1, "Tired" to 2, "Okay" to 3, "Good" to 4, "Great" to 5)
                moods.forEach { (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedMood = value
                                viewModel.updateMood(session.id, value)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedMood == value,
                            onClick = {
                                selectedMood = value
                                viewModel.updateMood(session.id, value)
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Notes
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.tracking_notes_optional)) },
            placeholder = { Text(stringResource(R.string.tracking_how_was_your_night)) },
            minLines = 2,
            maxLines = 4
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Done button
        Button(
            onClick = {
                if (notes.isNotBlank()) {
                    viewModel.updateNotes(session.id, notes)
                }
                onDone()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.tracking_done), style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
