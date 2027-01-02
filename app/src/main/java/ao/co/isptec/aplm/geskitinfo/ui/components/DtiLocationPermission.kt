package ao.co.isptec.aplm.geskitinfo.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitText
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecSurface

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

/**
 * Devolve uma função que pede a localização, se faltar, e depois corre a acção (RN06).
 * A acção corre mesmo com a permissão recusada: é o repositório que a impede e explica porquê.
 */
@Composable
fun rememberDtiLocationPermission(): (action: () -> Unit) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    var explaining by remember { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        pending?.invoke()
        pending = null
    }

    if (explaining) {
        AlertDialog(
            onDismissRequest = { explaining = false },
            title = { Text(stringResource(R.string.location_title), style = GesKitText.Section) },
            text = { Text(stringResource(R.string.location_reason), style = GesKitText.BodySmall) },
            confirmButton = {
                GesKitTextButton(
                    stringResource(R.string.action_continue),
                    { explaining = false; askPermission.launch(LOCATION_PERMISSIONS) },
                )
            },
            dismissButton = { GesKitTextButton(stringResource(R.string.action_not_now), { explaining = false }) },
            containerColor = IsptecSurface,
        )
    }

    return { action ->
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        if (granted == PackageManager.PERMISSION_GRANTED) {
            action()
        } else {
            pending = action
            explaining = true
        }
    }
}
