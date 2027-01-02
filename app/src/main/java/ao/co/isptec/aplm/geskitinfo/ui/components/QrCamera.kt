package ao.co.isptec.aplm.geskitinfo.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.RepeatedReadFilter
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitText
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeView
import com.journeyapps.barcodescanner.CameraPreview
import com.journeyapps.barcodescanner.DefaultDecoderFactory

/**
 * Câmara que lê códigos QR (ZXing Android Embedded). Trata da permissão: explica para que serve antes de a pedir
 * e, se for recusada, o ecrã continua a funcionar com o número escrito à mão.
 * Ocupa o espaço que lhe derem; o fundo deve ser escuro.
 */
@Composable
fun QrCamera(onRead: (String) -> Unit, modifier: Modifier = Modifier, torch: Boolean = false) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(context.canUseCamera()) }
    var refused by rememberSaveable { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        refused = !it
    }
    // A permissão pode ter mudado nas definições do Android
    LifecycleResumeEffect(Unit) {
        granted = context.canUseCamera()
        onPauseOrDispose {}
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        if (granted) {
            QrPreview(onRead, torch)
        } else {
            val activity = context.findActivity()
            val blocked = refused && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            CameraMessage(
                text = stringResource(if (blocked) R.string.camera_blocked else R.string.camera_reason),
                actionLabel = stringResource(if (blocked) R.string.action_open_settings else R.string.camera_allow),
                onAction = {
                    if (blocked) context.openAppSettings() else askPermission.launch(Manifest.permission.CAMERA)
                },
            )
        }
    }
}

private fun Context.canUseCamera(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

@Composable
private fun QrPreview(onRead: (String) -> Unit, torch: Boolean) {
    val context = LocalContext.current
    val currentOnRead by rememberUpdatedState(onRead)
    var failed by remember { mutableStateOf(false) }
    val view = remember {
        val filter = RepeatedReadFilter()
        BarcodeView(context).apply {
            decoderFactory = DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
            // Lê tudo o que se vê: por omissão, um código encostado à borda era ignorado
            marginFraction = 0.0
            decodeContinuous { result ->
                if (filter.accept(result.text, SystemClock.elapsedRealtime())) currentOnRead(result.text)
            }
            addStateListener(CameraErrorListener { failed = true })
        }
    }

    if (failed) {
        CameraMessage(stringResource(R.string.camera_error))
    } else {
        AndroidView({ view }, Modifier.fillMaxSize())
    }
    LifecycleResumeEffect(view) {
        view.resume()
        onPauseOrDispose { view.pause() }
    }
    LaunchedEffect(torch) { view.setTorch(torch) }
}

private class CameraErrorListener(private val onError: () -> Unit) : CameraPreview.StateListener {
    override fun cameraError(error: Exception) = onError()
    override fun previewSized() = Unit
    override fun previewStarted() = Unit
    override fun previewStopped() = Unit
    override fun cameraClosed() = Unit
}

@Composable
private fun CameraMessage(text: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, style = GesKitText.BodySmall, color = Color.White, textAlign = TextAlign.Center)
        if (actionLabel != null) {
            Spacer(Modifier.height(12.dp))
            SecondaryButton(actionLabel, onAction)
        }
    }
}
