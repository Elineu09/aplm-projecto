package ao.co.isptec.aplm.geskitinfo.ui.screens.transfer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.CodeScanScreen   // ajusta se o package for outro
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.ScanResult       // ajusta se o package for outro
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E20: Levantar repasse, novo solicitante (rota receive_transfer/{orderId})
 * Dois passos internos: SCAN (CodeScanScreen) e REVIEW (rever e confirmar).
 * ---------------------------------------------------------------------------------------- */

private enum class TransferStep { SCAN, REVIEW }

@Composable
fun ReceiveTransferScreen(
    orderId: String,
    onBack: () -> Unit,
    onConfirmed: (orderId: String) -> Unit,
    onCancelled: () -> Unit,
    orders: OrderRepository = MockRepository,
    status: AppStatusRepository = MockRepository,
) {
    var step by remember { mutableStateOf(TransferStep.SCAN) }
    var scannedId by remember { mutableStateOf(orderId) }
    val all by orders.orders.collectAsState()

    when (step) {
        TransferStep.SCAN -> CodeScanScreen(
            title = "Ler código de repasse",
            hint = "Aponte ao QR de quem lhe passa o pedido",
            openingText = "A abrir pedido…",
            prefix = "PED-",
            placeholder = "0137",
            submitLabel = "Abrir repasse",
            simulatedDigits = all.firstOrNull { it.id == orderId }?.code?.removePrefix("PED-") ?: "0137",
            resolve = { digits ->
                val order = orders.orders.value.firstOrNull { it.code == "PED-$digits" }
                when {
                    order == null ->
                        ScanResult.Failure(
                            if (status.connection.value == ConnectionMode.ONLINE) "Este código de repasse expirou."
                            else "Não encontrámos o pedido por WiFi Direct. Aproxime-se de quem passa.",
                        )
                    order.id !in TransferMock.active.value ->
                        ScanResult.Failure("Este código de repasse expirou.")
                    else -> ScanResult.Found(order.id)
                }
            },
            onFound = { id -> scannedId = id; step = TransferStep.REVIEW },
            onBack = onBack,
            infoNote = { InlineNotice(NoticeVariant.INFO, "Funciona por WiFi Direct ou pelo servidor.") },
        )
        TransferStep.REVIEW -> {
            BackHandler { step = TransferStep.SCAN }
            TransferReview(
                orderId = scannedId,
                onBack = { step = TransferStep.SCAN },
                onConfirmed = onConfirmed,
                onCancelled = onCancelled,
                orders = orders,
            )
        }
    }
}

@Composable
private fun TransferReview(
    orderId: String,
    onBack: () -> Unit,
    onConfirmed: (orderId: String) -> Unit,
    onCancelled: () -> Unit,
    orders: OrderRepository,
) {
    val all by orders.orders.collectAsState()
    val order = all.firstOrNull { it.id == orderId }
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var confirming by remember { mutableStateOf(false) }
    var reportedIds by remember { mutableStateOf(emptySet<String>()) }
    var problemRegistered by remember { mutableStateOf(false) }
    var detailEquipment by remember { mutableStateOf<Equipment?>(null) }
    var reportEquipment by remember { mutableStateOf<Equipment?>(null) }
    var showCancel by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { delay(350); loading = false }

    val confirm: () -> Unit = {
        if (!confirming && order != null) {
            confirming = true
            scope.launch {
                delay(350)
                TransferMock.completed.update { it + orderId }
                TransferMock.active.update { it - orderId }
                onConfirmed(orderId)
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        InternalHeader(title = "Rever repasse", onBack = onBack)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (problemRegistered) {
                item { InlineNotice(NoticeVariant.SUCCESS, "Problema registado.") }
            }
            if (loading) {
                item { SkeletonBlock(Modifier.fillMaxWidth().height(96.dp)) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(72.dp)) }
                    }
                }
            } else if (order != null) {
                // Talão compacto (barra #141414, estado "Repassado")
                item {
                    TalaoCard(
                        barColor = IsptecPrimary,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(order.code, style = GesKitText.Code, color = IsptecPrimary)
                            OrderStatusChip(OrderStatus.REPASSADO)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "De ${order.requesterName}, ${TransferMock.REQUESTER_DEPT}",
                            style = GesKitText.BodySmall, color = IsptecPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text("${order.registeredDate}, 09:38", style = GesKitText.CaptionTabular, color = IsptecTextSecondary)
                    }
                }
                // Equipamentos
                item {
                    Column {
                        Text("Equipamentos (${order.equipment.size})", style = GesKitText.Section, color = IsptecTextPrimary)
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            order.equipment.forEach { eq ->
                                EquipmentRowCard(eq, reported = eq.id in reportedIds) { detailEquipment = eq }
                            }
                        }
                    }
                }
                // Devolução
                item { ReturnCard(order) }
                item {
                    InlineNotice(
                        NoticeVariant.INFO,
                        "Confirme se os equipamentos recebidos são exactamente os desta lista.",
                    )
                }
            } else {
                item { EmptyStateBlock(Icons.Outlined.Assignment, "Pedido não encontrado") }
            }
        }

        // Rodapé fixo. O botão fica activo mesmo offline / em WiFi Direct.
        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Column(
                Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PrimaryButton(
                    text = if (loading || confirming) "A confirmar…" else "Confirmar levantamento",
                    onClick = confirm, enabled = !loading && !confirming && order != null,
                )
                GesKitTextButton(
                    "Cancelar repasse", { showCancel = true }, Modifier.fillMaxWidth(),
                    destructive = true, enabled = !confirming,
                )
            }
        }
    }

    detailEquipment?.let { eq ->
        EquipmentDetailSheet(
            equipment = eq,
            stateLabel = if (eq.id in reportedIds) "Problema reportado" else "Emprestado",
            onClose = { detailEquipment = null },
            onReport = { detailEquipment = null; reportEquipment = eq },
        )
    }
    reportEquipment?.let { eq ->
        ReportProblemSheet(
            equipment = eq,
            onCancel = { reportEquipment = null },
            onSend = { reportEquipment = null; reportedIds = reportedIds + eq.id; problemRegistered = true },
        )
    }
    if (showCancel) {
        ConfirmActionSheet(
            title = "Cancelar repasse?",
            message = "A responsabilidade continua com quem passou o pedido.",
            confirmLabel = "Cancelar repasse", dismissLabel = "Continuar",
            onConfirm = { showCancel = false; onCancelled() },
            onDismiss = { showCancel = false },
        )
    }
}

/* ------------------------------- componentes privados ------------------------------- */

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
            .background(IsptecSurface, GesKitShapes.Card)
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