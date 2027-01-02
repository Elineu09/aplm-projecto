package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.CodeScanScreen

/* ------------------------------------------------------------------------------------------
 * E16: Receber equipamento, ler código (técnico), rota scan_return.
 * Reutiliza o CodeScanScreen do E09 com textos e validação próprios da devolução.
 * ---------------------------------------------------------------------------------------- */

@Composable
fun ScanReturnScreen(
    onBack: () -> Unit,
    onFound: (orderId: String) -> Unit,
    vm: ScanReturnViewModel = viewModel(),
) {
    CodeScanScreen(
        title = stringResource(R.string.scan_return_title),
        hint = stringResource(R.string.scan_return_hint),
        openingText = stringResource(R.string.scan_return_opening),
        prefix = CodeType.ORDER.prefix,
        placeholder = "0137",
        submitLabel = stringResource(R.string.scan_return_submit),
        resolve = vm::resolve,
        onFound = { onFound(it.value) },
        onBack = onBack,
    )
}
