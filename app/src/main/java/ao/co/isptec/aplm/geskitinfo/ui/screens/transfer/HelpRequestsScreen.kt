package ao.co.isptec.aplm.geskitinfo.ui.screens.transfer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType
import ao.co.isptec.aplm.geskitinfo.ui.components.EmptyStateBlock
import ao.co.isptec.aplm.geskitinfo.ui.components.EquipmentTagChip
import ao.co.isptec.aplm.geskitinfo.ui.components.EquipmentThumb
import ao.co.isptec.aplm.geskitinfo.ui.components.InlineNotice
import ao.co.isptec.aplm.geskitinfo.ui.components.InternalHeader
import ao.co.isptec.aplm.geskitinfo.ui.components.NoticeVariant
import ao.co.isptec.aplm.geskitinfo.ui.components.PrimaryButton
import ao.co.isptec.aplm.geskitinfo.ui.components.SecondaryButton
import ao.co.isptec.aplm.geskitinfo.ui.components.SkeletonBlock
import ao.co.isptec.aplm.geskitinfo.ui.components.TalaoCard
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.QRCodeCanvas
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitInfoTheme
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitText
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecAccent
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecCanvas
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecPrimary
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextPrimary
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextSecondary

/** Pedidos de ajuda recebidos: o Ajudador aceita ou recusa, e depois entrega ao DTI ou devolve (RA1.1 a RA1.3). */
@Composable
fun HelpRequestsScreen(onBack: () -> Unit, vm: HelpRequestsViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val code = s.code
    if (code != null) {
        BackHandler(onBack = vm::closeCode)
        HelpCodeContent(code, vm::closeCode)
    } else {
        HelpRequestsContent(s, onBack, vm::load, vm::accept, vm::decline, vm::showCode)
    }
}

@Composable
private fun HelpRequestsContent(
    s: HelpRequestsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAccept: (id: String) -> Unit,
    onDecline: (id: String) -> Unit,
    onShowCode: (id: String, HelpDelivery) -> Unit,
) {
    Column(Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding()) {
        InternalHeader(title = stringResource(R.string.help_requests_title), onBack = onBack)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            s.declinedName?.let { name ->
                item { InlineNotice(NoticeVariant.INFO, stringResource(R.string.help_requests_declined, name)) }
            }
            when {
                s.loading -> items(2) { SkeletonBlock(Modifier.fillMaxWidth().height(220.dp)) }
                s.failed -> item {
                    InlineNotice(
                        NoticeVariant.ERROR, stringResource(R.string.help_requests_error),
                        actionLabel = stringResource(R.string.action_retry), onAction = onRetry,
                    )
                }
                s.requests.isEmpty() -> item {
                    EmptyStateBlock(
                        Icons.Outlined.Group, stringResource(R.string.help_requests_empty),
                        description = stringResource(R.string.help_requests_empty_body),
                    )
                }
                else -> {
                    item {
                        Text(stringResource(R.string.help_requests_intro), style = GesKitText.BodySmall, color = IsptecTextSecondary)
                    }
                    requestSection(R.string.help_requests_accepted, s.accepted) { request ->
                        PrimaryButton(
                            stringResource(R.string.help_deliver_dti),
                            { onShowCode(request.id, HelpDelivery.DTI) },
                        )
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton(
                            stringResource(R.string.help_deliver_requester, request.requesterName),
                            { onShowCode(request.id, HelpDelivery.REQUESTER) },
                        )
                    }
                    requestSection(R.string.help_requests_pending, s.pending) { request ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SecondaryButton(stringResource(R.string.help_decline), { onDecline(request.id) }, Modifier.weight(1f))
                            PrimaryButton(stringResource(R.string.help_accept), { onAccept(request.id) }, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.requestSection(
    title: Int, requests: List<HelpRequest>, actions: @Composable (HelpRequest) -> Unit,
) {
    if (requests.isEmpty()) return
    item {
        Text(
            stringResource(title, requests.size), style = GesKitText.Section, color = IsptecTextPrimary,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    items(requests, key = { it.id }) { request -> HelpRequestCard(request) { actions(request) } }
}

@Composable
private fun HelpRequestCard(request: HelpRequest, actions: @Composable () -> Unit) {
    TalaoCard(
        barColor = if (request.accepted) IsptecPrimary else IsptecAccent,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                request.requesterName, style = GesKitText.Item, color = IsptecTextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(request.orderCode, style = GesKitText.CodeSmall, color = IsptecTextPrimary)
        }
        Text(request.requesterDepartment, style = GesKitText.Caption, color = IsptecTextSecondary)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.help_requests_due, request.dueLabel),
            style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            request.equipment.forEach { EquipmentLine(it) }
        }
        Spacer(Modifier.height(16.dp))
        actions()
    }
}

/** Linha compacta de equipamento. Partilhada com o ecrã de receber de volta. */
@Composable
internal fun EquipmentLine(equipment: Equipment) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        EquipmentThumb(equipment.type)
        Spacer(Modifier.width(12.dp))
        Text(
            equipment.name, style = GesKitText.BodySmall, color = IsptecTextPrimary,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        EquipmentTagChip(equipment.code)
    }
}

@Composable
private fun HelpCodeContent(code: HelpCode, onBack: () -> Unit) {
    val requester = code.request.requesterName
    val toDti = code.delivery == HelpDelivery.DTI
    val title =
        if (toDti) stringResource(R.string.help_deliver_dti)
        else stringResource(R.string.help_deliver_requester, requester)

    Column(Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding()) {
        InternalHeader(title = title, onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TalaoCard(
                barColor = IsptecPrimary, modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { QRCodeCanvas(code.label) }
                Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        code.label, color = IsptecTextPrimary,
                        style = GesKitText.Code.copy(fontSize = 32.sp, lineHeight = 40.sp),
                    )
                    val count = code.request.equipment.size
                    Text(
                        pluralStringResource(R.plurals.equipment_count, count, count),
                        style = GesKitText.BodySmall, color = IsptecTextSecondary,
                    )
                }
            }
            InlineNotice(
                NoticeVariant.INFO,
                if (toDti) stringResource(R.string.help_code_dti_hint)
                else stringResource(R.string.help_code_requester_hint, requester),
            )
        }
    }
}

private val previewRequest = HelpRequest(
    "1", "Ana Mbala", "Reitoria", "PED-0137", "08/01/2027, 16:00",
    listOf(Equipment("1", "EQ-0482", "Portátil Dell Latitude 5420", EquipmentType.PORTATIL)),
)

@Preview
@Composable
private fun HelpRequestsPreview() = GesKitInfoTheme {
    HelpRequestsContent(
        HelpRequestsUiState(requests = listOf(previewRequest, previewRequest.copy(id = "2", accepted = true))),
        {}, {}, {}, {}, { _, _ -> },
    )
}

@Preview
@Composable
private fun HelpRequestsEmptyPreview() = GesKitInfoTheme {
    HelpRequestsContent(HelpRequestsUiState(), {}, {}, {}, {}, { _, _ -> })
}

@Preview
@Composable
private fun HelpCodePreview() = GesKitInfoTheme {
    HelpCodeContent(HelpCode(previewRequest, HelpDelivery.REQUESTER)) {}
}
