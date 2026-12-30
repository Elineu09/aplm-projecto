package ao.co.isptec.aplm.geskitinfo.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTonalElevationEnabled
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitText
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecAccentTint
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecSurface
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecSurface2
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextPrimary

/** Os dias são meias-noites UTC, como no DatePicker. Dias antes de [firstDay] ficam desactivados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPickerDialog(selectedDay: Long?, firstDay: Long, onConfirm: (Long) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selectedDay,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= firstDay
        },
    )
    val colors = DatePickerDefaults.colors(containerColor = IsptecSurface)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            GesKitTextButton(
                stringResource(R.string.action_confirm),
                { state.selectedDateMillis?.let(onConfirm) },
                enabled = state.selectedDateMillis != null,
            )
        },
        dismissButton = { GesKitTextButton(stringResource(R.string.action_cancel), onDismiss) },
        colors = colors,
    ) { DatePicker(state, colors = colors) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HourPickerDialog(hour: Int, minute: Int, onConfirm: (hour: Int, minute: Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    // Sem isto o Material escurece o fundo branco do diálogo.
    CompositionLocalProvider(LocalTonalElevationEnabled provides false) {
        TimePickerDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.due_time_title), Modifier.padding(bottom = 16.dp), style = GesKitText.Item) },
            confirmButton = {
                GesKitTextButton(stringResource(R.string.action_confirm), { onConfirm(state.hour, state.minute) })
            },
            dismissButton = { GesKitTextButton(stringResource(R.string.action_cancel), onDismiss) },
            containerColor = IsptecSurface,
        ) {
            TimePicker(
                state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = IsptecSurface2,
                    timeSelectorSelectedContainerColor = IsptecAccentTint,
                    timeSelectorSelectedContentColor = IsptecTextPrimary,
                    timeSelectorUnselectedContainerColor = IsptecSurface2,
                ),
            )
        }
    }
}
