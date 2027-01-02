package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.problems.ProblemNotice
import ao.co.isptec.aplm.geskitinfo.ui.screens.problems.ProblemUiState
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

/* ------------------------------------------------------------------------------------------
 * E17: Conferir devolução, técnico (rota check_return/{orderId}). Usa BS1, BS2.
 * ---------------------------------------------------------------------------------------- */

@Composable
fun CheckReturnScreen(
    orderId: String,
    onBack: () -> Unit,
    onRegistered: (orderId: String) -> Unit,
    vm: CheckReturnViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsStateWithLifecycle()
    val order = s.order

    var detailEquipment by remember { mutableStateOf<Equipment?>(null) }
    var reportEquipment by remember { mutableStateOf<Equipment?>(null) }

    val withDtiLocation = rememberDtiLocationPermission()
    val overdue = order?.delivery == DeliveryStatus.ATRASADA

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        InternalHeader(title = stringResource(R.string.check_return_title), onBack = onBack)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Avisos condicionais
            if (s.problem != ProblemUiState()) item { ProblemNotice(s.problem, vm::retryProblem) }
            s.registerError?.let { item { InlineNotice(NoticeVariant.ERROR, it) } }
            s.loadError?.let {
                item {
                    InlineNotice(
                        NoticeVariant.ERROR, it,
                        actionLabel = stringResource(R.string.action_retry), onAction = vm::retry,
                    )
                }
            }
            if (order != null && !s.returnable) {
                item { InlineNotice(NoticeVariant.WARNING, stringResource(R.string.check_return_not_pending)) }
            }

            if (s.loading) {
                item { SkeletonBlock(Modifier.fillMaxWidth().height(140.dp)) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(72.dp)) }
                    }
                }
            } else if (order != null) {
                // 2. Talão compacto
                item { ReturnTalao(order, overdue) }
                // 3. Equipamentos a receber
                item {
                    Column {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                stringResource(R.string.check_return_equipment, s.total),
                                style = GesKitText.Section, color = IsptecTextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(R.string.check_return_progress, s.total - s.uncheckedCount, s.total),
                                style = GesKitText.BodySmallTabular, color = IsptecTextSecondary,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            order.equipment.forEach { eq ->
                                CheckRowCard(
                                    equipment = eq,
                                    checked = eq.id in s.checkedIds,
                                    problems = order.problemsOf(eq),
                                    canReport = s.returnable && !s.problem.sending,
                                    onToggleChecked = { vm.toggleChecked(eq.id) },
                                    onOpen = { detailEquipment = eq },
                                    onReport = { reportEquipment = eq },
                                )
                            }
                        }
                    }
                }
                // 4. Aviso enquanto houver itens sem conferência
                if (s.returnable && s.uncheckedCount > 0) {
                    item {
                        InlineNotice(
                            NoticeVariant.WARNING,
                            pluralStringResource(R.plurals.check_return_missing, s.uncheckedCount, s.uncheckedCount),
                        )
                    }
                }
            }
        }

        // Rodapé fixo
        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Column(
                Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PrimaryButton(
                    text = stringResource(
                        if (s.registering) R.string.check_return_registering else R.string.check_return_register,
                    ),
                    onClick = { withDtiLocation { vm.register { onRegistered(orderId) } } },
                    enabled = s.canRegister,
                )
                GesKitTextButton(stringResource(R.string.action_cancel), onBack, Modifier.fillMaxWidth(), enabled = !s.registering)
            }
        }
    }

    // BS1: detalhe do equipamento
    detailEquipment?.let { eq ->
        EquipmentDetailSheet(
            equipment = eq,
            stateLabel = stringResource(if (s.returnable) R.string.equipment_lent else R.string.equipment_returned),
            onClose = { detailEquipment = null },
            onReport = if (!s.returnable || s.problem.sending) null else ({ detailEquipment = null; reportEquipment = eq }),
            problems = order?.problemsOf(eq).orEmpty(),
        )
    }
    // BS2: reportar problema
    reportEquipment?.let { eq ->
        ReportProblemSheet(
            equipment = eq,
            onCancel = { reportEquipment = null },
            onSend = { type, description -> reportEquipment = null; vm.reportProblem(eq, type, description) },
        )
    }
}

/* ------------------------------- componentes privados ------------------------------- */

@Composable
private fun ReturnTalao(order: Order, overdue: Boolean) {
    TalaoCard(
        barColor = if (overdue) IsptecError else IsptecAccent,
        modifier = Modifier.fillMaxWidth().heightIn(min = 136.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(order.code, style = GesKitText.Code, color = IsptecPrimary)
                    OrderStatusChip(order.status)
                }
                Text(order.requesterName, style = GesKitText.Item, color = IsptecTextPrimary)
                Text(order.requesterDepartment, style = GesKitText.BodySmall, color = IsptecTextSecondary)
                Text(
                    stringResource(R.string.check_return_registered, "${order.registeredDate}, ${Dates.time(order.registeredAt)}"),
                    style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
                )
            }
            Column(Modifier.padding(top = 2.dp), horizontalAlignment = Alignment.End) {
                if (overdue) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LateChip()
                        Text(
                            pluralStringResource(R.plurals.days, order.overdueDays, order.overdueDays),
                            style = GesKitText.Caption, color = IsptecError,
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = IsptecTextSecondary)
                        Text(stringResource(R.string.delivery_normal), style = GesKitText.Caption, color = IsptecTextSecondary)
                    }
                }
            }
        }
    }
}

/** Linha de equipamento com caixa de verificação (mode = Check). */
@Composable
private fun CheckRowCard(
    equipment: Equipment,
    checked: Boolean,
    problems: List<ProblemReport>,
    canReport: Boolean,
    onToggleChecked: () -> Unit,
    onOpen: () -> Unit,
    onReport: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(GesKitShapes.Card).background(IsptecSurface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Caixa de verificação (alvo 48x48)
        Box(
            Modifier.size(48.dp)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggleChecked() })
                .semantics { contentDescription = equipment.name },
            contentAlignment = Alignment.Center,
        ) {
            val boxShape = RoundedCornerShape(6.dp)
            Box(
                Modifier.size(24.dp).clip(boxShape)
                    .background(if (checked) IsptecPrimary else Color.Transparent)
                    .then(if (checked) Modifier else Modifier.border(1.5.dp, IsptecTextDisabled, boxShape)),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) Icon(Icons.Outlined.Check, null, Modifier.size(16.dp), tint = Color.White)
            }
        }
        // Centro clicável: abre BS1
        Row(
            Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpen).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EquipmentThumb(equipment.type, size = 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(equipment.name, style = GesKitText.Item, color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                EquipmentTagChip(equipment.code)
                if (problems.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Flag, null, Modifier.size(13.dp), tint = IsptecWarning)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.problem_reported), style = GesKitText.Caption, color = IsptecWarningText)
                    }
                }
            }
        }
        val report = stringResource(R.string.problem_report)
        Box(
            Modifier.size(44.dp, 48.dp)
                .clickable(enabled = canReport, onClickLabel = report, role = Role.Button, onClick = onReport),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Flag, report, Modifier.size(20.dp),
                tint = if (problems.isNotEmpty()) IsptecWarning else IsptecTextSecondary,
            )
        }
    }
}
