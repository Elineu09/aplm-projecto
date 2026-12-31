package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

/* ------------------------------------------------------------------------------------------
 * E10: Rever pedido e confirmar levantamento (rota review_pickup/{orderId})
 * ---------------------------------------------------------------------------------------- */

@Composable
fun ReviewPickupScreen(
    orderId: String,
    onBack: () -> Unit,
    onConfirmed: (orderId: String) -> Unit,
    onCancelled: () -> Unit,
    vm: ReviewPickupViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsState()
    val order = s.order

    var detailEquipment by remember { mutableStateOf<Equipment?>(null) }
    var reportEquipment by remember { mutableStateOf<Equipment?>(null) }
    var showCancel by remember { mutableStateOf(false) }

    val confirm: () -> Unit = { vm.confirm { onConfirmed(orderId) } }
    val notFound = !s.loading && order == null

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        InternalHeader(title = "Rever pedido", onBack = onBack)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Avisos condicionais
            if (s.problemRegistered) {
                item { InlineNotice(NoticeVariant.SUCCESS, "Problema registado.") }
            }
            s.error?.let { msg -> item { InlineNotice(NoticeVariant.ERROR, msg) } }

            if (s.loading) {
                item { SkeletonBlock(Modifier.fillMaxWidth().height(96.dp)) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(72.dp)) }
                    }
                }
            } else if (order != null) {
                // 2. Talão compacto
                item { PickupTalao(order) }
                // 3. Equipamentos
                item {
                    Column {
                        Text("Equipamentos (${order.equipment.size})", style = GesKitText.Section, color = IsptecTextPrimary)
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            order.equipment.forEach { eq ->
                                EquipmentRowCard(eq, reported = eq.id in s.reportedIds) { detailEquipment = eq }
                            }
                        }
                    }
                }
                // 4. Devolução
                item { ReturnCard(order) }
                // 5. Nota de responsabilidade
                item {
                    InlineNotice(
                        NoticeVariant.INFO,
                        "Ao confirmar, assume a responsabilidade por estes equipamentos até à devolução.",
                    )
                }
            } else {
                item { EmptyStateBlock(Icons.Outlined.Assignment, "Pedido não encontrado") }
            }
        }

        // Rodapé fixo
        if (!notFound) {
            Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
                HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                Column(
                    Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PrimaryButton(
                        text = if (s.working) "A confirmar…" else "Confirmar levantamento",
                        onClick = confirm,
                        enabled = !s.loading && !s.working && order != null,
                    )
                    GesKitTextButton(
                        "Cancelar pedido", { showCancel = true },
                        Modifier.fillMaxWidth(), destructive = true, enabled = !s.working,
                    )
                }
            }
        }
    }

    // BS1: detalhe do equipamento
    detailEquipment?.let { eq ->
        EquipmentDetailSheet(
            equipment = eq,
            stateLabel = if (eq.id in s.reportedIds) "Problema reportado" else "Por levantar",
            onClose = { detailEquipment = null },
            onReport = { detailEquipment = null; reportEquipment = eq },
        )
    }
    // BS2: reportar problema
    reportEquipment?.let { eq ->
        ReportProblemSheet(
            equipment = eq,
            onCancel = { reportEquipment = null },
            onSend = { type, description -> reportEquipment = null; vm.reportProblem(eq.id, type, description) },
        )
    }
    // BS5: cancelar pedido
    if (showCancel) {
        ConfirmActionSheet(
            title = "Cancelar este pedido?",
            message = "O levantamento não será feito e o pedido fica cancelado.",
            confirmLabel = "Cancelar pedido", dismissLabel = "Voltar",
            onConfirm = { showCancel = false; vm.cancel(onCancelled) },
            onDismiss = { showCancel = false },
        )
    }
}

/* ------------------------------- componentes privados ------------------------------- */

@Composable
private fun PickupTalao(order: Order) {
    TalaoCard(
        barColor = IsptecAccent,
        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(order.code, style = GesKitText.Code, color = IsptecPrimary)
            PickupStatusChip()
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Registado por ${order.technicianName}, DTI",
            style = GesKitText.BodySmall, color = IsptecPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "${order.registeredDate}, ${Dates.time(order.registeredAt)}",
            style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
        )
    }
}

/** O OrderStatus do zip só tem "Pendente"; neste ecrã o texto é "Por levantar" (mesmo estilo do chip Pendente). */
@Composable
private fun PickupStatusChip() {
    Row(
        Modifier.height(24.dp).background(IsptecAccentTint, GesKitShapes.Chip).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(IsptecAccent, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text("Por levantar", style = GesKitText.Caption, color = IsptecWarningChipText)
    }
}

/** Linha de equipamento com seta (mode = Chevron) e aviso de problema reportado. */
@Composable
private fun EquipmentRowCard(equipment: Equipment, reported: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(GesKitShapes.Card).background(IsptecSurface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EquipmentThumb(equipment.type, size = 56.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(equipment.name, style = GesKitText.Item, color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            EquipmentTagChip(equipment.code)
            if (reported) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Flag, null, Modifier.size(13.dp), tint = IsptecWarning)
                    Spacer(Modifier.width(4.dp))
                    Text("Problema reportado", style = GesKitText.Caption, color = IsptecWarningText)
                }
            }
        }
        Icon(Icons.Outlined.ChevronRight, null, Modifier.size(22.dp), tint = IsptecTextSecondary)
    }
}

@Composable
private fun ReturnCard(order: Order) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 88.dp)
            .background(IsptecSurface, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Schedule, null, Modifier.size(18.dp), tint = IsptecTextSecondary)
            Text("Até ${order.dueDate}, ${order.dueTime}", style = GesKitText.BodySmallTabular, color = IsptecPrimary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.LocationOn, null, Modifier.size(18.dp), tint = IsptecTextSecondary)
            Text(order.location, style = GesKitText.BodySmall, color = IsptecPrimary)
        }
    }
}

/** Bloco cinzento com pulsação suave, usado no estado "a carregar". */
@Composable
private fun SkeletonBlock(modifier: Modifier, shape: Shape = GesKitShapes.Card) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(modifier.alpha(pulse).background(IsptecSurface2, shape))
}