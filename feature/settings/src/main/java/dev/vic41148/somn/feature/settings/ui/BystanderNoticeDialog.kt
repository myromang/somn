package dev.vic41148.somn.feature.settings.ui

import androidx.compose.ui.res.stringResource
import dev.vic41148.somn.feature.settings.R
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * One-time notice when continuous-mic tracking (sonar) is chosen: the microphone captures
 * everyone in the room, and in several jurisdictions recording someone else's voice needs
 * their awareness or consent. Shown once, dismissible, never blocking.
 */
@Composable
fun BystanderNoticeDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_others_in_the_room_can_be_heard_too)) },
        text = {
            Text(
                stringResource(R.string.settings_copy_sonar_mode_keeps_the_microphone_on_all_night_it_records_snoring_sleep_talk_and_breathing_from_anyone_in_the_room_not_just_you_if_someone_shares_your_bed_or_bedroom_make_sure_they_know_recording_is_on_before_you_track)
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_got_it))
            }
        }
    )
}
