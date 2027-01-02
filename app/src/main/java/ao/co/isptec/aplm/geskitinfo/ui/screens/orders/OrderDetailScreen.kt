package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.problems.ProblemNotice
import ao.co.isptec.aplm.geskitinfo.ui.screens.problems.ProblemUiState
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.delay

enum class StepState { DONE, PENDING, LATE }
data class StepUi(val label: String, val caption: String, val state: StepState)
data class InfoRow(val label: String, val value: String, val care: Boolean = false)
data class TimelineEvent(val time: String, val date: String, val text: String)

/* ------------------------- dados derivados do pedido (zip) ------------------------- */
private fun Order.event(type: OrderEventType) = events.lastOrNull { it.type == type }

/** Ainda por devolver e fora do prazo. Um pedido devolvido tarde continua ATRASADA, mas já não está em falta. */
private fun Order.isLate(): Boolean = status == OrderStatus.PENDENTE && delivery == DeliveryStatus.ATRASADA
private fun Order.closingEvent(): OrderEvent? = when (status) {
    OrderStatus.PENDENTE -> null
    OrderStatus.REPASSADO -> event(OrderEventType.REPASSADO)
    OrderStatus.ARQUIVADO -> event(OrderEventType.ARQUIVADO) ?: event(OrderEventType.DEVOLVIDO)
    OrderStatus.DEVOLVIDO -> event(OrderEventType.DEVOLVIDO)
}

private fun Order.steps(): List<StepUi> {
    val registered = event(OrderEventType.REGISTADO)
    val pickedUp = event(OrderEventType.LEVANTADO)
    val closing = closingEvent()
    val third = when {
        isLate() -> StepUi("Devolvido", "Em atraso", StepState.LATE)
        status == OrderStatus.PENDENTE -> StepUi("Devolvido", "Por concluir", StepState.PENDING)
        status == OrderStatus.REPASSADO -> StepUi("Repassado", closing?.time.orEmpty(), StepState.DONE)
        else -> StepUi("Devolvido", closing?.time.orEmpty(), StepState.DONE)
    }
    return listOf(
        StepUi("Registado", registered?.time.orEmpty(), StepState.DONE),
        if (pickedUp != null) StepUi("Levantado", pickedUp.time, StepState.DONE)
        else StepUi("Levantado", "Por levantar", StepState.PENDING),
        third,
    )
}
private fun Order.infoRows(): List<InfoRow> = buildList {
    val registered = event(OrderEventType.REGISTADO)
    add(InfoRow("Pedido feito em", registered?.let { "${it.date}, ${it.time}" } ?: registeredDate))
    add(InfoRow("Registado por", technicianName.ifBlank { "-" }))
    add(InfoRow("Devolução prevista", "$dueDate, $dueTime"))
    add(InfoRow("Local de devolução", location))
    careNote?.takeIf { it.isNotBlank() }?.let { add(InfoRow("Cuidados", it, care = true)) }
    closingEvent()?.let { ev ->
        when (status) {
            OrderStatus.REPASSADO -> {
                add(InfoRow("Repassado em", "${ev.date}, ${ev.time}"))
                add(InfoRow("Recebido por", ev.targetName ?: "-"))
            }
            else -> {
                add(InfoRow("Devolvido em", "${ev.date}, ${ev.time}"))
                add(InfoRow("Recebido por", ev.actorName ?: "-"))
            }
        }
    }
}

private fun Order.timeline(): List<TimelineEvent> = events.map { e ->
    val text = when (e.type) {
        OrderEventType.REGISTADO -> "Pedido registado por ${e.actorName ?: technicianName}"
        OrderEventType.LEVANTADO -> "Levantado por ${e.actorName ?: requesterName}"
        OrderEventType.DEVOLVIDO -> "Devolvido por $requesterName. Recebido por ${e.actorName ?: "o DTI"}"
        OrderEventType.REPASSADO -> "Repassado a ${e.targetName ?: "outro funcionário"}"
        OrderEventType.ARQUIVADO -> "Devolvido ao DTI após repasse. Pedido arquivado"
    }
    TimelineEvent(e.time, e.date, text)
}

/* ----------------------------------- ecrã ----------------------------------- */

@Composable
fun OrderDetailScreen(
    orderId: String,
    onBack: () -> Unit,
    onReturn: () -> Unit,
    onTransfer: () -> Unit,
    onAskHelp: () -> Unit,
    onReceive: () -> Unit,
    vm: OrderDetailViewModel = viewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(orderId) { vm.load(orderId) }

    var copied by remember { mutableStateOf(false) }
    var detailEquipment by remember { mutableStateOf<Equipment?>(null) }
    var reportEquipment by remember { mutableStateOf<Equipment?>(null) }

    LaunchedEffect(copied) { if (copied) { delay(1800); copied = false } }

    val order = s.order

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        InternalHeader(title = "Detalhes do pedido", onBack = onBack)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 1. Avisos condicionais
            if (s.problem != ProblemUiState()) item { ProblemNotice(s.problem, vm::retryProblem) }
            s.error?.let {
                item {
                    InlineNotice(
                        NoticeVariant.ERROR, it,
                        actionLabel = stringResource(R.string.action_retry), onAction = vm::retry,
                    )
                }
            }
            if (s.offline && !s.loading) item {
                InlineNotice(
                    NoticeVariant.INFO,
                    if (!s.isOwner) "Sem ligação ao servidor. Só pode receber equipamento com ligação."
                    else "Sem ligação ao servidor. Pode repassar por WiFi Direct.",
                )
            }

            if (s.loading) {
                item { SkeletonBlock(Modifier.fillMaxWidth().height(80.dp)) }
                item { SkeletonBlock(Modifier.fillMaxWidth().height(220.dp), GesKitShapes.HeroCard) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(72.dp)) }
                    }
                }
            } else if (order != null) {
                // 2. Identificação
                item {
                    IdentificationRow(
                        order = order, copied = copied,
                        onCopy = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Pedido", order.code))
                            copied = true
                        },
                    )
                }
                // 3. Stepper
                item { HorizontalStepper(order.steps()) }
                // 4. Painel tingido
                item {
                    TintedPanel("Dados do pedido", Icons.Outlined.Assignment) {
                        order.infoRows().forEachIndexed { i, row ->
                            if (i > 0) HorizontalDivider(color = IsptecLine)
                            InfoRowItem(row)
                        }
                    }
                }
                // 5. Equipamentos
                item {
                    Column {
                        Text("Equipamentos (${order.equipment.size})", style = GesKitText.Section, color = IsptecTextPrimary)
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            order.equipment.forEach { eq ->
                                EquipmentRowCard(eq, reported = order.problemsOf(eq).isNotEmpty()) { detailEquipment = eq }
                            }
                        }
                    }
                }
                // 6. Histórico
                item {
                    Column {
                        Text("Histórico do pedido", style = GesKitText.Section, color = IsptecTextPrimary)
                        Spacer(Modifier.height(12.dp))
                        Column(
                            Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface)
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                        ) { VerticalTimeline(order.timeline()) }
                    }
                }
            }
        }

        // Rodapé fixo
        if (!s.loading && order != null) {
            DetailFooter(order, s.isOwner, s.isTechnician, s.offline, onReturn, onTransfer, onAskHelp, onReceive)
        }
    }

    // BS1: detalhe do equipamento
    detailEquipment?.let { eq ->
        EquipmentDetailSheet(
            equipment = eq,
            stateLabel = stringResource(
                when {
                    order?.pickedUpAt == null -> R.string.equipment_not_picked_up
                    order.status == OrderStatus.PENDENTE -> R.string.equipment_lent
                    order.status == OrderStatus.REPASSADO -> R.string.equipment_transferred
                    else -> R.string.equipment_returned
                },
            ),
            onClose = { detailEquipment = null },
            onReport = if (s.canReport) ({ detailEquipment = null; reportEquipment = eq }) else null,
            problems = order?.problemsOf(eq).orEmpty(),
        )
    }
    // BS2: reportar problema
    reportEquipment?.let { eq ->
        ReportProblemSheet(
            equipment = eq,
            onCancel = { reportEquipment = null },
            onSend = { type, description ->
                reportEquipment = null
                vm.reportProblem(eq, type, description)
            },
        )
    }
}

/* ------------------------------ peças do ecrã ------------------------------ */

@Composable
private fun IdentificationRow(order: Order, copied: Boolean, onCopy: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(48.dp).background(IsptecPrimaryTint, GesKitShapes.Card), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Assignment, null, Modifier.size(22.dp), tint = IsptecTextPrimary)
            }
            Column {
                Text("Referência", style = GesKitText.Caption, color = IsptecTextSecondary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(order.code, style = GesKitText.Code, color = IsptecTextPrimary)
                    Box(
                        Modifier.size(32.dp).clip(CircleShape)
                            .clickable(onClickLabel = "Copiar referência", role = Role.Button, onClick = onCopy),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.ContentCopy, "Copiar", Modifier.size(18.dp), tint = IsptecTextPrimary) }
                    if (copied) Text("Copiado", style = GesKitText.Caption, color = IsptecSuccessText)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        if (order.isLate()) LateChip() else OrderStatusChip(order.status)
    }
}

@Composable
private fun HorizontalStepper(steps: List<StepUi>) {
    Column(Modifier.fillMaxWidth().heightIn(min = 80.dp).padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            steps.forEachIndexed { i, st ->
                if (i > 0) {
                    Box(
                        Modifier.weight(1f).height(3.dp)
                            .background(if (st.state == StepState.DONE) IsptecPrimary else IsptecLine),
                    )
                }
                val nodeColor = when (st.state) {
                    StepState.DONE -> IsptecPrimary
                    StepState.PENDING -> IsptecLine
                    StepState.LATE -> IsptecError
                }
                Box(Modifier.size(24.dp).background(nodeColor, CircleShape), contentAlignment = Alignment.Center) {
                    when (st.state) {
                        StepState.DONE -> Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = Color.White)
                        StepState.LATE -> Icon(Icons.Outlined.Schedule, null, Modifier.size(14.dp), tint = Color.White)
                        StepState.PENDING -> Unit
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth()) {
            StepLabel(steps[0], Alignment.Start, Modifier.align(Alignment.CenterStart))
            StepLabel(steps[1], Alignment.CenterHorizontally, Modifier.align(Alignment.Center))
            StepLabel(steps[2], Alignment.End, Modifier.align(Alignment.CenterEnd))
        }
    }
}

@Composable
private fun StepLabel(step: StepUi, horizontal: Alignment.Horizontal, modifier: Modifier) {
    val late = step.state == StepState.LATE
    Column(modifier, horizontalAlignment = horizontal) {
        Text(step.label, style = GesKitText.Caption.copy(fontWeight = FontWeight.SemiBold), color = if (late) IsptecError else IsptecTextPrimary)
        Text(
            step.caption, style = GesKitText.CaptionTabular,
            color = if (late) IsptecError else IsptecTextSecondary,
        )
    }
}

@Composable
private fun TintedPanel(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(IsptecPrimaryTint, GesKitShapes.HeroCard).padding(8.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(20.dp), tint = IsptecTextPrimary)
            Spacer(Modifier.width(8.dp))
            Text(title, style = GesKitText.Item, color = IsptecTextPrimary)
        }
        Column(Modifier.fillMaxWidth().background(IsptecSurface, GesKitShapes.Card).padding(horizontal = 16.dp), content = content)
    }
}

@Composable
private fun InfoRowItem(row: InfoRow) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(row.label, style = GesKitText.BodySmall, color = IsptecTextSecondary)
        Spacer(Modifier.width(16.dp))
        if (row.care) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Warning, null, Modifier.size(15.dp), tint = IsptecError)
                Spacer(Modifier.width(6.dp))
                Text(row.value, style = GesKitText.BodySmall, color = IsptecTextPrimary)
            }
        } else {
            Text(row.value, style = GesKitText.BodySmallTabular, color = IsptecTextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun EquipmentRowCard(equipment: Equipment, reported: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface)
            .clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EquipmentThumb(equipment.type, size = 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(equipment.name, style = GesKitText.Item, color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            EquipmentTagChip(equipment.code)
            if (reported) {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.problem_reported), style = GesKitText.Caption, color = IsptecWarningText)
            }
        }
        Icon(Icons.Outlined.ChevronRight, null, Modifier.size(22.dp), tint = IsptecTextSecondary)
    }
}

@Composable
private fun VerticalTimeline(events: List<TimelineEvent>) {
    events.forEachIndexed { i, e ->
        val last = i == events.lastIndex
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Column(Modifier.width(64.dp)) {
                Text(e.time, style = GesKitText.BodySmallTabular.copy(fontWeight = FontWeight.SemiBold), color = IsptecTextPrimary)
                Text(e.date, style = GesKitText.CaptionTabular, color = IsptecTextSecondary)
            }
            Box(
                Modifier.width(24.dp).fillMaxHeight().drawBehind {
                    if (!last) {
                        drawLine(
                            color = IsptecTextDisabled,
                            start = Offset(size.width / 2, 24.dp.toPx()),
                            end = Offset(size.width / 2, size.height),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                        )
                    }
                },
            ) {
                Box(Modifier.size(24.dp).background(IsptecPrimary, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = Color.White)
                }
            }
            Text(
                e.text, style = GesKitText.BodySmall, color = IsptecTextPrimary,
                modifier = Modifier.weight(1f).padding(start = 12.dp, top = 2.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun DetailFooter(
    order: Order, isOwner: Boolean, isTechnician: Boolean, offline: Boolean,
    onReturn: () -> Unit, onTransfer: () -> Unit, onAskHelp: () -> Unit, onReceive: () -> Unit,
) {
    val pending = order.status == OrderStatus.PENDENTE
    Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)) {
            when {
                // Vem primeiro: um técnico com equipamento em seu nome também o devolve, repassa ou pede ajuda.
                isOwner && pending -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrimaryButton("Devolver", onReturn, Modifier.weight(1f), enabled = !offline)
                        // "Repassar" fica activo mesmo sem servidor (repasse por WiFi Direct)
                        SecondaryButton("Repassar", onTransfer, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(4.dp))
                    GesKitTextButton("Pedir ajuda para devolver", onAskHelp, Modifier.fillMaxWidth(), enabled = !offline)
                }
                isOwner -> FooterNote("Pedido concluído")
                isTechnician && pending -> PrimaryButton("Receber equipamento", onReceive, enabled = !offline)
                else -> FooterNote("Sem acções para este pedido")
            }
        }
    }
}

@Composable
private fun FooterNote(text: String) {
    Text(
        text, style = GesKitText.BodySmall, color = IsptecTextSecondary,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
    )
}
