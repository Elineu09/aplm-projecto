package ao.co.isptec.aplm.geskitinfo.ui.screens.transfer

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.QRCodeCanvas
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E19: Repassar pedido, quem passa (rota transfer_order/{orderId})
 * ---------------------------------------------------------------------------------------- */

/**
 * Estado partilhado com o E20 (mesmo package). O OrderRepository ainda não tem escrita,
 * por isso os repasses activos e concluídos ficam aqui, em memória.
 */
internal object TransferMock {
    const val PEER = "Carlos Quissanga"
    const val REQUESTER_DEPT = "Engenharias e Tecnologias"
    const val TRANSFER_TIME = "11:20"
    const val TRANSFER_PLACE = "Sala dos Professores"
    val active = MutableStateFlow<Set<String>>(emptySet())      // ids de pedidos com código de repasse válido
    val completed = MutableStateFlow<Set<String>>(emptySet())   // ids de pedidos já repassados
    /** Põe a true para ver o erro ao gerar o código (falha uma vez). */
    var failNextGenerate = false
}

enum class TransferMode { SERVER, WIFI_DIRECT }
enum class TransferError { GENERATE, WIFI_LOST }

data class TransferUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val mode: TransferMode = TransferMode.SERVER,
    val peerConnected: Boolean = false,
    val searching: Boolean = false,
    val generating: Boolean = false,
    val codeGenerated: Boolean = false,
    val error: TransferError? = null,
    val connection: ConnectionMode = ConnectionMode.ONLINE,
) {
    val canGenerate: Boolean
        get() = order != null && !loading && !generating && when (mode) {
            TransferMode.SERVER -> connection == ConnectionMode.ONLINE
            TransferMode.WIFI_DIRECT -> peerConnected
        }
}

class TransferOrderViewModel(
    orders: OrderRepository = MockRepository,
    private val status: AppStatusRepository = MockRepository,
) : ViewModel() {

    private data class Local(
        val orderId: String? = null,
        val loading: Boolean = true,
        val mode: TransferMode = TransferMode.SERVER,
        val peerConnected: Boolean = false,
        val searching: Boolean = false,
        val generating: Boolean = false,
        val codeGenerated: Boolean = false,
        val error: TransferError? = null,
    )

    private val local = MutableStateFlow(Local())
    private var job: Job? = null

    /** Em modo WiFi Direct global, o modo "Por WiFi Direct" vem pré-seleccionado. */
    fun load(id: String) {
        if (local.value.orderId == id) return
        local.value = Local(
            orderId = id,
            mode = if (status.connection.value == ConnectionMode.WIFI_DIRECT) TransferMode.WIFI_DIRECT else TransferMode.SERVER,
        )
        job?.cancel()
        job = viewModelScope.launch {
            delay(350)
            local.update { it.copy(loading = false) }
        }
    }

    fun selectMode(mode: TransferMode) = local.update { it.copy(mode = mode, error = null) }

    /** "Configurar rede": simula a descoberta e a ligação ao par (ou a desligação). */
    fun toggleNetwork() {
        val l = local.value
        if (l.searching) return
        if (l.peerConnected) {
            local.update { it.copy(peerConnected = false) }
            return
        }
        local.update { it.copy(searching = true, error = null) }
        viewModelScope.launch {
            delay(900)
            local.update { it.copy(searching = false, peerConnected = true) }
        }
    }

    fun generate() {
        val id = local.value.orderId ?: return
        if (!state.value.canGenerate) return
        local.update { it.copy(generating = true, error = null) }
        viewModelScope.launch {
            delay(350)
            if (TransferMock.failNextGenerate) {
                TransferMock.failNextGenerate = false
                local.update {
                    val wifi = it.mode == TransferMode.WIFI_DIRECT
                    it.copy(
                        generating = false,
                        error = if (wifi) TransferError.WIFI_LOST else TransferError.GENERATE,
                        peerConnected = if (wifi) false else it.peerConnected,
                    )
                }
            } else {
                TransferMock.active.update { it + id }
                local.update { it.copy(generating = false, codeGenerated = true) }
            }
        }
    }

    fun cancelCode() {
        val id = local.value.orderId ?: return
        TransferMock.active.update { it - id }
        local.update { it.copy(codeGenerated = false) }
    }

    val state: StateFlow<TransferUiState> = combine(orders.orders, status.connection, local) { all, conn, l ->
        TransferUiState(
            loading = l.loading || l.orderId == null,
            order = all.firstOrNull { it.id == l.orderId },
            mode = l.mode,
            peerConnected = l.peerConnected,
            searching = l.searching,
            generating = l.generating,
            codeGenerated = l.codeGenerated,
            error = l.error,
            connection = conn,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransferUiState())
}

@Composable
fun TransferOrderScreen(
    orderId: String,
    onBack: () -> Unit,
    onSimulateScan: (orderId: String) -> Unit,
    onCancelled: () -> Unit,
    vm: TransferOrderViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsState()
    val order = s.order
    var showCancel by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        InternalHeader(title = "Repassar pedido", onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (s.error) {
                TransferError.GENERATE -> InlineNotice(
                    NoticeVariant.ERROR, "Não foi possível gerar o código.",
                    actionLabel = "Tentar de novo", onAction = vm::generate,
                )
                TransferError.WIFI_LOST -> InlineNotice(
                    NoticeVariant.ERROR, "Perdeu a ligação WiFi Direct. Aproxime-se do colega.",
                    actionLabel = "Tentar de novo", onAction = vm::toggleNetwork,
                )
                null -> {}
            }

            if (s.loading) {
                SkeletonBlock(Modifier.fillMaxWidth().height(96.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(88.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(88.dp))
            } else if (order == null) {
                EmptyStateBlock(Icons.Outlined.Assignment, "Pedido não encontrado")
            } else if (!s.codeGenerated) {
                // ---------- Etapa 1: escolher o modo ----------
                SummaryTalao(order)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Como quer entregar?", style = GesKitText.Section, color = IsptecTextPrimary)
                    ModeCard(
                        Icons.Outlined.Cloud, "Pelo servidor",
                        "O pedido passa para o colega através do ISPTEC. Precisa de ligação.",
                        selected = s.mode == TransferMode.SERVER,
                        onClick = { vm.selectMode(TransferMode.SERVER) },
                    )
                    ModeCard(
                        Icons.Outlined.WifiTethering, "Por WiFi Direct",
                        "Sem servidor. O colega tem de estar perto de si.",
                        selected = s.mode == TransferMode.WIFI_DIRECT,
                        onClick = { vm.selectMode(TransferMode.WIFI_DIRECT) },
                    )
                }
                if (s.mode == TransferMode.WIFI_DIRECT) {
                    NetworkBlock(s.peerConnected, enabled = !s.searching, onConfigure = vm::toggleNetwork)
                    if (!s.peerConnected) {
                        InlineNotice(
                            NoticeVariant.WARNING,
                            "Nenhum dispositivo por perto. Peça ao colega para abrir o GesKitInfo.",
                        )
                    }
                }
            } else {
                // ---------- Etapa 2: código gerado ----------
                TalaoCard(
                    barColor = IsptecPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    notchFraction = 0.73f, // a perfuração cai na margem branca por baixo do QR
                    perforated = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                ) {
                    Text(
                        buildAnnotatedString {
                            append("Repasse de ")
                            withStyle(SpanStyle(fontFamily = IbmPlexMono)) { append(order.code) }
                        },
                        style = GesKitText.Item, color = IsptecTextPrimary,
                    )
                    Text(
                        "${order.registeredDate}, ${TransferMock.TRANSFER_TIME}, ${TransferMock.TRANSFER_PLACE}",
                        style = GesKitText.BodySmallTabular, color = IsptecTextSecondary,
                    )
                    Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                        QRCodeCanvas(
                            value = "REP-${order.code}",
                            modifier = Modifier.clickable(
                                onClickLabel = "Simular leitura pelo colega",
                                role = Role.Button, onClick = { onSimulateScan(orderId) },
                            ),
                            size = 200.dp,
                        )
                    }
                    Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            order.code,
                            style = GesKitText.Code.copy(fontSize = 32.sp, lineHeight = 40.sp),
                            color = IsptecTextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (s.mode == TransferMode.WIFI_DIRECT) "Por WiFi Direct · ${TransferMock.PEER}"
                            else "Pelo servidor ISPTEC",
                            style = GesKitText.BodySmall, color = IsptecTextSecondary,
                        )
                    }
                }
                InlineNotice(NoticeVariant.INFO, "Peça ao colega para tocar em Levantar repasse.")
            }
        }

        // Rodapé fixo
        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Column(Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp)) {
                if (!s.codeGenerated) {
                    PrimaryButton(
                        text = if (s.generating) "A gerar código…" else "Gerar código de repasse",
                        onClick = vm::generate, enabled = s.canGenerate,
                    )
                } else {
                    GesKitTextButton("Cancelar repasse", { showCancel = true }, Modifier.fillMaxWidth(), destructive = true)
                }
            }
        }
    }

    // BS5: cancelar repasse
    if (showCancel) {
        ConfirmActionSheet(
            title = "Cancelar este repasse?",
            message = "O código deixará de estar válido e o pedido continua em seu nome.",
            confirmLabel = "Cancelar repasse", dismissLabel = "Manter código",
            onConfirm = { showCancel = false; vm.cancelCode(); onCancelled() },
            onDismiss = { showCancel = false },
        )
    }
}

/* ------------------------------- componentes privados ------------------------------- */

@Composable
private fun SummaryTalao(order: Order) {
    TalaoCard(
        barColor = IsptecAccent,
        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(order.code, style = GesKitText.Code, color = IsptecPrimary)
            OrderStatusChip(order.status)
        }
        Spacer(Modifier.height(4.dp))
        val n = order.equipment.size
        Text(
            if (n == 1) "1 equipamento" else "$n equipamentos",
            style = GesKitText.Item, color = IsptecTextPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "Devolução prevista: ${order.dueDate}, ${order.dueTime}",
            style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
        )
    }
}

@Composable
private fun ModeCard(icon: ImageVector, title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 88.dp)
            .clip(GesKitShapes.Card)
            .background(if (selected) IsptecPrimaryTint else IsptecSurface)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) IsptecPrimary else IsptecLine, GesKitShapes.Card,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = IsptecTextPrimary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = GesKitText.Item, color = IsptecTextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(description, style = GesKitText.BodySmall, color = IsptecTextSecondary)
        }
        Spacer(Modifier.width(12.dp))
        RadioDot(selected)
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        Modifier.size(24.dp).border(2.dp, if (selected) IsptecPrimary else IsptecTextDisabled, CircleShape),
        contentAlignment = Alignment.Center,
    ) { if (selected) Box(Modifier.size(12.dp).background(IsptecPrimary, CircleShape)) }
}

@Composable
private fun NetworkBlock(connected: Boolean, enabled: Boolean, onConfigure: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp)
            .background(IsptecSurface, GesKitShapes.Card)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Rede", style = GesKitText.Caption, color = IsptecTextSecondary)
            Text(
                if (connected) "Ligado a ${TransferMock.PEER}" else "A procurar dispositivos…",
                style = GesKitText.Body,
                color = if (connected) IsptecSuccessText else IsptecTextPrimary,
            )
        }
        GesKitTextButton("Configurar rede", onConfigure, enabled = enabled)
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
