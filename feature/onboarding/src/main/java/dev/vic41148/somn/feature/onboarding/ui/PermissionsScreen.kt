package dev.vic41148.somn.feature.onboarding.ui

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import dev.vic41148.somn.feature.onboarding.R
import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

private data class PermissionItem(
    val permission: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val required: Boolean
)

@Composable
fun PermissionsScreen(
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val permissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(
                    PermissionItem(
                        Manifest.permission.POST_NOTIFICATIONS,
                        R.string.onboarding_permission_notifications,
                        R.string.onboarding_permission_notifications_details,
                        required = true
                    )
                )
            }
            // Motion sensing uses the raw TYPE_ACCELEROMETER sensor (AccelerometerCollector),
            // which needs no runtime permission, Activity Recognition and its permission are
            // unused. Requesting it here was also dead on arrival: the team never declared it in
            // AndroidManifest.xml, so the dialog could never actually grant it.
            //
            // The app schedules exact alarms via AlarmManager.setAlarmClock() (AlarmReceiver).
            // The call is exempt from exact-alarm restrictions on every Android version and needs
            // no SCHEDULE_EXACT_ALARM at all. That permission is also a special-access
            // grant on API 31+ that a RequestMultiplePermissions dialog cannot obtain in the
            // first place, only a dedicated Settings deep-link can. As a result this always
            // showed as "not granted" regardless of what the user tapped.
            add(
                PermissionItem(
                    Manifest.permission.RECORD_AUDIO,
                    R.string.onboarding_permission_microphone,
                    R.string.onboarding_permission_microphone_details,
                    required = false
                )
            )
            // BODY_SENSORS became a runtime permission on Android 11 (API 30). Somn does not read
            // any sensor behind it directly (accelerometer needs no permission), but Android 14+
            // refuses to start a foreground service with the "health" type unless the app holds
            // this permission. Sleep tracking declares that type. Optional: without it the service
            // still starts, just under the permission-free "specialUse" type.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(
                    PermissionItem(
                        Manifest.permission.BODY_SENSORS,
                        R.string.onboarding_permission_sensors,
                        R.string.onboarding_permission_sensors_details,
                        required = false
                    )
                )
            }
        }
    }

    val grantedPermissions = remember { mutableStateMapOf<String, Boolean>() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        results.forEach { (permission, granted) ->
            grantedPermissions[permission] = granted
        }
    }

    // Body scrolls, footer stays pinned. This was one unscrollable Column. A weight(1f) Spacer
    // held the Continue button down. This worked until the content above outgrew the
    // viewport (a large system font scale, or enough permission rows on a newer SDK). Then
    // the spacer collapsed to zero and pushed the button off the bottom of the screen
    // with no way to scroll to it.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(top = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.onboarding_back))
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.onboarding_permissions),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.onboarding_copy_we_need_a_few_permissions_to_track_your_sleep_accurately_we_process_everything_on_your_device),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        permissions.forEach { item ->
            val isGranted = grantedPermissions[item.permission] == true
            val title = stringResource(item.title)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                    // Unlike the other icons flagged in the audit, this one is not decorative,
                    // it is the only indicator of grant status. item.title/description never say
                    // whether the permission was actually granted, so a screen reader user had no
                    // way to tell which permissions still needed granting.
                    contentDescription = stringResource(if (isGranted) R.string.onboarding_permission_granted else R.string.onboarding_permission_not_granted, title),
                    tint = if (isGranted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(item.description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedButton(
            onClick = {
                permissionLauncher.launch(permissions.map { it.permission }.toTypedArray())
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.onboarding_grant_permissions))
        }

            Spacer(modifier = Modifier.height(24.dp))
        }

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(stringResource(R.string.onboarding_continue))
        }
    }
}
