package ao.co.isptec.aplm.geskitinfo.ui.screens.transfer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType
import ao.co.isptec.aplm.geskitinfo.ui.components.EmptyStateBlock
import ao.co.isptec.aplm.geskitinfo.ui.components.InlineNotice
import ao.co.isptec.aplm.geskitinfo.ui.components.InternalHeader
import ao.co.isptec.aplm.geskitinfo.ui.components.NoticeVariant
import ao.co.isptec.aplm.geskitinfo.ui.components.PrimaryButton
import ao.co.isptec.aplm.geskitinfo.ui.components.SkeletonBlock
import ao.co.isptec.aplm.geskitinfo.ui.components.TalaoCard
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.SuccessTick
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitInfoTheme
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitText
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecCanvas
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecLine
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecPrimary
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecSurface
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextPrimary
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextSecondary

/** O solicitante confirma que o Ajudador lhe devolveu o equipamento (RA1.3). [code] vem do "Ler código". */
@Composable
fun ReceiveFromHelperScreen(
    code: String,
    onBack: () -> Unit,
    onHome: () -> Unit,
    vm: ReceiveFromHelperViewModel = viewModel(),
) {
    LaunchedEffect(code) { vm.load(code) }
    val s by vm.state.collectAsStateWithLifecycle()
    // Depois de confirmar não se volta à leitura do código.
    BackHandler(enabled = s.confirmed, onBack = onHome)
    ReceiveFromHelperContent(s, onBack, vm::confirm, onHome)
}

@Composable
private fun ReceiveFromHelperContent(
    s: ReceiveFromHelperUiState, onBack: () -> Unit, onConfirm: () -> Unit, onHome: () -> Unit,
) {
    val helpReturn = s.helpReturn
    Column(Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding()) {
        if (!s.confirmed) InternalHeader(title = stringResource(R.string.receive_back_title), onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = if (s.confirmed) 24.dp else 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                s.loading -> SkeletonBlock(Modifier.fillMaxWidth().height(220.dp))
                helpReturn == null -> EmptyStateBlock(
                    Icons.Outlined.QrCodeScanner, stringResource(R.string.receive_back_not_found),
                    description = stringResource(R.string.receive_back_not_found_body),
                )
                s.confirmed -> Confirmation(helpReturn)
                else -> {
                    HelpReturnCard(helpReturn)
                    InlineNotice(NoticeVariant.INFO, stringResource(R.string.receive_back_notice))
                }
            }
        }

        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(color = IsptecLine)
            val modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)
            when {
                s.confirmed -> PrimaryButton(stringResource(R.string.action_go_home), onHome, modifier)
                !s.loading && helpReturn == null -> PrimaryButton(stringResource(R.string.action_back), onBack, modifier)
                else -> PrimaryButton(
                    stringResource(R.string.receive_back_confirm), onConfirm, modifier, enabled = !s.loading,
                )
            }
        }
    }
}

@Composable
private fun HelpReturnCard(helpReturn: HelpReturn) {
    TalaoCard(barColor = IsptecPrimary, modifier = Modifier.fillMaxWidth()) {
        Text(helpReturn.orderCode, style = GesKitText.Code, color = IsptecTextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.receive_back_from, helpReturn.helperName),
            style = GesKitText.BodySmall, color = IsptecTextSecondary,
        )
    }
    Text(
        stringResource(R.string.equipment_section, helpReturn.equipment.size),
        style = GesKitText.Section, color = IsptecTextPrimary,
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        helpReturn.equipment.forEach { EquipmentLine(it) }
    }
}

@Composable
private fun Confirmation(helpReturn: HelpReturn) {
    Column {
        SuccessTick()
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.receive_back_done), style = GesKitText.Title, color = IsptecTextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.receive_back_done_body, helpReturn.helperName, helpReturn.orderCode),
            style = GesKitText.BodySmall, color = IsptecTextSecondary,
        )
    }
}

private val previewReturn = HelpReturn(
    "AJU-0137", "PED-0137", "Carlos Quissanga",
    listOf(Equipment("1", "EQ-0482", "Portátil Dell Latitude 5420", EquipmentType.PORTATIL)),
)

@Preview
@Composable
private fun ReceiveFromHelperPreview() = GesKitInfoTheme {
    ReceiveFromHelperContent(ReceiveFromHelperUiState(loading = false, helpReturn = previewReturn), {}, {}, {})
}

@Preview
@Composable
private fun ReceiveFromHelperDonePreview() = GesKitInfoTheme {
    ReceiveFromHelperContent(
        ReceiveFromHelperUiState(loading = false, helpReturn = previewReturn, confirmed = true), {}, {}, {},
    )
}
