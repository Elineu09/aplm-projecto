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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E21: Pedir ajuda para devolver (rota ask_help/{orderId})
 * Duas perspectivas de demonstração: Solicitante (pede) e Vista do ajudador (aceita e entrega).
 * ---------------------------------------------------------------------------------------- */

data class Colleague(val id: String, val name: String, val email: String, val department: String)

/** Pedido de ajuda registado para um pedido. */
data class HelpEntry(val helperName: String, val accepted: Boolean, val sentAt: String)

/**
 * O OrderRepository ainda não tem escrita, por isso o ajudador de cada pedido fica aqui, em memória
 * (helpers: orderId -> HelpEntry). Quando houver escrita no MockRepository, mover para lá.
 */
internal object HelpMock {
    const val MAX_RESULTS = 4
    val INITIAL_COLLEAGUES = listOf(
        Colleague("col-1", "João Neto", "joao.neto@isptec.co.ao", "Departamento de Geociências"),
        Colleague("col-2", "Carlos Quissanga", "carlos.quissanga@isptec.co.ao", "Departamento de Engenharias e Tecnologias"),
        Colleague("col-3", "Beatriz Domingos", "beatriz.domingos@isptec.co.ao", "Departamento de Ciências Sociais Aplicadas"),
        Colleague("col-4", "Mateus Kiala", "mateus.kiala@isptec.co.ao", "Reitoria"),
        Colleague("col-5", "Sandra Pinto", "sandra.pinto@isptec.co.ao", "Biblioteca"),
        Colleague("col-6", "Pedro Lando", "pedro.lando@isptec.co.ao", "Serviços Administrativos"),
        Colleague("col-0", "Ana Mbala", "ana.mbala@isptec.co.ao", "Departamento de Engenharias e Tecnologias"),
    )
    val helpers = MutableStateFlow<Map<String, HelpEntry>>(emptyMap())

    /** Põe a true para ver o erro "Este pedido já tem um ajudador." (falha uma vez). */
    var forceAlreadyHasHelper = false
}

enum class HelpPerspective { SOLICITANTE, AJUDADOR }
enum class HelpError { ALREADY_HAS_HELPER, NO_CONNECTION }
enum class HelpQr { DTI, OWNER }

data class AskHelpUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val perspective: HelpPerspective = HelpPerspective.SOLICITANTE,
    val query: String = "",
    val colleagues: List<Colleague> = emptyList(),
    val selectedId: String? = null,
    val selectedName: String? = null,
    val sending: Boolean = false,
    val error: HelpError? = null,
    val entry: HelpEntry? = null,
    val qr: HelpQr? = null,
    val connection: ConnectionMode = ConnectionMode.ONLINE,
) {
    val sent: Boolean get() = entry != null
    val canSend: Boolean get() = order != null && !loading && !sending && selectedId != null && entry == null
}

private fun String.normalized(): String =
    java.text.Normalizer.normalize(this.trim(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase()

private fun nowHHmm(): String =
    java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())

class AskHelpViewModel(
    orders: OrderRepository = MockRepository,
    private val status: AppStatusRepository = MockRepository,
) : ViewModel() {

    private data class Local(
        val orderId: String? = null,
        val loading: Boolean = true,
        val perspective: HelpPerspective = HelpPerspective.SOLICITANTE,
        val query: String = "",
        val selectedId: String? = HelpMock.INITIAL_COLLEAGUES.first().id,
        val sending: Boolean = false,
        val error: HelpError? = null,
        val qr: HelpQr? = null,
    )

    private val local = MutableStateFlow(Local())

    fun load(id: String) {
        if (local.value.orderId == id) return
        local.value = Local(orderId = id)
        viewModelScope.launch {
            delay(350)
            local.update { it.copy(loading = false) }
        }
    }

    fun setPerspective(p: HelpPerspective) = local.update { it.copy(perspective = p, error = null, qr = null) }
    fun onQuery(q: String) = local.update { it.copy(query = q) }
    fun select(id: String) = local.update { it.copy(selectedId = id, error = null) }

    fun send() {
        val l = local.value
        val id = l.orderId ?: return
        val colleague = HelpMock.INITIAL_COLLEAGUES.firstOrNull { it.id == l.selectedId } ?: return
        if (!state.value.canSend) return
        local.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            delay(350)
            when {
                HelpMock.forceAlreadyHasHelper || HelpMock.helpers.value.containsKey(id) -> {
                    HelpMock.forceAlreadyHasHelper = false
                    local.update { it.copy(sending = false, error = HelpError.ALREADY_HAS_HELPER) }
                }
                status.connection.value == ConnectionMode.OFFLINE ->
                    local.update { it.copy(sending = false, error = HelpError.NO_CONNECTION) }
                else -> {
                    HelpMock.helpers.update { it + (id to HelpEntry(colleague.name, accepted = false, sentAt = nowHHmm())) }
                    local.update { it.copy(sending = false) }
                }
            }
        }
    }

    /** Vista do ajudador: aceitar. Se ainda não havia pedido enviado (demonstração), usa o colega seleccionado. */
    fun accept() {
        val id = local.value.orderId ?: return
        val fallback = state.value.selectedName ?: HelpMock.INITIAL_COLLEAGUES.first().name
        HelpMock.helpers.update { cur ->
            val e = cur[id]
            cur + (id to (e?.copy(accepted = true) ?: HelpEntry(fallback, accepted = true, sentAt = nowHHmm())))
        }
    }

    fun decline() {
        val id = local.value.orderId ?: return
        HelpMock.helpers.update { it - id }
        local.update { it.copy(qr = null) }
    }

    fun showQr(kind: HelpQr) = local.update { it.copy(qr = kind) }
    fun closeQr() = local.update { it.copy(qr = null) }

    val state: StateFlow<AskHelpUiState> = combine(
        orders.orders, status.connection, HelpMock.helpers, local,
    ) { all, conn, helpers, l ->
        val order = all.firstOrNull { it.id == l.orderId }
        val owner = order?.requesterName ?: "Ana Mbala"
        val q = l.query.normalized()
        val colleagues = HelpMock.INITIAL_COLLEAGUES
            .filter { it.name != owner }
            .filter { q.isEmpty() || it.name.normalized().contains(q) || it.email.normalized().contains(q) }
            .take(HelpMock.MAX_RESULTS)
        AskHelpUiState(
            loading = l.loading || l.orderId == null,
            order = order,
            perspective = l.perspective,
            query = l.query,
            colleagues = colleagues,
            selectedId = l.selectedId,
            selectedName = HelpMock.INITIAL_COLLEAGUES.firstOrNull { it.id == l.selectedId }?.name,
            sending = l.sending,
            error = l.error,
            entry = helpers[l.orderId],
            qr = l.qr,
            connection = conn,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AskHelpUiState())
}

@Composable
fun AskHelpScreen(
    orderId: String,
    onBack: () -> Unit,
    onBackToOrder: () -> Unit,
    vm: AskHelpViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsState()
    val order = s.order
    val helperView = s.perspective == HelpPerspective.AJUDADOR
    var detail by remember { mutableStateOf<Equipment?>(null) }

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas)
            .statusBarsPadding().navigationBarsPadding().imePadding(),
    ) {
        InternalHeader(
            title = if (helperView) "Pedido de ajuda de ${order?.requesterName ?: "Ana Mbala"}" else "Pedir ajuda",
            onBack = onBack,
        )

        // Alternador de perspectiva (demonstração)
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PerspectiveChip("Solicitante", !helperView) { vm.setPerspective(HelpPerspective.SOLICITANTE) }
            PerspectiveChip("Vista do ajudador", helperView) { vm.setPerspective(HelpPerspective.AJUDADOR) }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (s.loading) {
                SkeletonBlock(Modifier.fillMaxWidth().height(72.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(96.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(160.dp))
            } else if (order == null) {
                EmptyStateBlock(Icons.Outlined.Assignment, "Pedido não encontrado")
            } else if (!helperView && !s.sent) {
                // ---------- Solicitante: formulário ----------
                Text(
                    "Um colega pode entregar os equipamentos no DTI em seu nome. A responsabilidade continua consigo até o técnico receber.",
                    style = GesKitText.Body, color = IsptecTextPrimary,
                )
                when (s.error) {
                    HelpError.ALREADY_HAS_HELPER -> InlineNotice(NoticeVariant.ERROR, "Este pedido já tem um ajudador.")
                    HelpError.NO_CONNECTION -> InlineNotice(NoticeVariant.ERROR, "Sem ligação. Use WiFi Direct perto do colega.")
                    null -> {}
                }
                HelpSummaryTalao(order)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InputField(
                        label = "Colega", value = s.query, onValueChange = vm::onQuery,
                        placeholder = "Procurar por nome ou email institucional",
                    )
                    ColleagueList(s.colleagues, s.selectedId, vm::select)
                }
                RulesCard()
            } else if (!helperView) {
                // ---------- Solicitante: estado após envio ----------
                val entry = s.entry
                InlineNotice(NoticeVariant.SUCCESS, "Pedido de ajuda enviado a ${entry?.helperName.orEmpty()}.")
                Column(
                    Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface).padding(16.dp),
                ) {
                    HelpTimeline(
                        listOf(
                            HelpStep("Pedido enviado a ${entry?.helperName.orEmpty()}", done = true, time = entry?.sentAt),
                            HelpStep("Aceite pelo ajudador", done = entry?.accepted == true),
                            HelpStep("Entregue ao DTI ou devolvido a si", done = false),
                        ),
                    )
                }
            } else if (s.qr == null) {
                // ---------- Ajudador: rever e aceitar ----------
                Text(
                    "${order.requesterName} pediu-lhe ajuda para entregar este pedido no DTI. A responsabilidade continua em nome dela.",
                    style = GesKitText.Body, color = IsptecTextSecondary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    order.equipment.forEach { eq -> HelpEquipmentRow(eq) { detail = eq } }
                }
            } else {
                // ---------- Ajudador: QR de entrega ou devolução ----------
                val toDti = s.qr == HelpQr.DTI
                val n = order.equipment.size
                TalaoCard(
                    barColor = IsptecPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    notchFraction = 0.68f,
                    perforated = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                ) {
                    Text(
                        if (toDti) "Entregar no Balcão do DTI" else "Devolver a ${order.requesterName}",
                        style = GesKitText.Item, color = IsptecTextPrimary,
                    )
                    Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                        QRCodeCanvas(value = (if (toDti) "AJU-ENT-" else "AJU-DEV-") + order.code, size = 200.dp)
                    }
                    Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            order.code,
                            style = GesKitText.Code.copy(fontSize = 32.sp, lineHeight = 40.sp),
                            color = IsptecTextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (n == 1) "1 equipamento" else "$n equipamentos",
                            style = GesKitText.BodySmall, color = IsptecTextSecondary,
                        )
                    }
                }
            }
        }

        // Rodapé fixo
        if (!s.loading && order != null) {
            Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
                HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                Column(
                    Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when {
                        !helperView && !s.sent -> PrimaryButton(
                            text = if (s.sending) "A enviar…" else "Enviar pedido de ajuda",
                            onClick = vm::send, enabled = s.canSend,
                        )
                        !helperView -> PrimaryButton("Voltar ao pedido", onBackToOrder)
                        s.qr != null -> GesKitTextButton("Voltar", vm::closeQr, Modifier.fillMaxWidth())
                        s.entry?.accepted == true -> {
                            PrimaryButton("Entregar ao DTI", { vm.showQr(HelpQr.DTI) })
                            SecondaryButton("Devolver a ${order.requesterName}", { vm.showQr(HelpQr.OWNER) })
                        }
                        else -> {
                            PrimaryButton("Aceitar", vm::accept)
                            GesKitTextButton(
                                "Recusar", { vm.decline(); onBackToOrder() }, Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    // BS1: detalhe do equipamento (vista do ajudador)
    detail?.let { eq ->
        EquipmentDetailSheet(
            equipment = eq, stateLabel = "Em empréstimo",
            onClose = { detail = null }, onReport = { detail = null },
        )
    }
}

/* ------------------------------- componentes privados ------------------------------- */

@Composable
private fun PerspectiveChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(36.dp).clip(GesKitShapes.Chip)
            .background(if (active) IsptecPrimary else IsptecSurface)
            .then(if (active) Modifier else Modifier.border(1.dp, IsptecLine, GesKitShapes.Chip))
            .selectable(selected = active, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = GesKitText.Caption, color = if (active) Color.White else IsptecTextSecondary)
    }
}

@Composable
private fun HelpSummaryTalao(order: Order) {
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
            style = GesKitText.BodySmall, color = IsptecTextPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "Entrega até ${order.dueDate}, ${order.dueTime}",
            style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
        )
    }
}

@Composable
private fun ColleagueList(colleagues: List<Colleague>, selectedId: String?, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface)) {
        if (colleagues.isEmpty()) {
            Text(
                "Nenhum colega com esse nome.",
                style = GesKitText.BodySmall, color = IsptecTextSecondary,
                modifier = Modifier.padding(16.dp),
            )
        }
        colleagues.forEachIndexed { i, c ->
            val selected = c.id == selectedId
            if (i > 0) HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .background(if (selected) IsptecPrimaryTint else IsptecSurface)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(c.id) })
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(c.name, style = GesKitText.Item, color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(c.department, style = GesKitText.Caption, color = IsptecTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(12.dp))
                RadioDot(selected)
            }
        }
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        Modifier.size(24.dp).border(2.dp, if (selected) IsptecPrimary else IsptecTextDisabled, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(12.dp).background(IsptecPrimary, CircleShape))
    }
}

@Composable
private fun RulesCard() {
    val rules = listOf(
        "Só um ajudador de cada vez.",
        "O ajudador entrega ao DTI ou devolve a si.",
        "O ajudador não pode pedir ajuda a outro.",
    )
    Column(
        Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text("Regras", style = GesKitText.Caption, color = IsptecTextSecondary)
        Spacer(Modifier.height(4.dp))
        rules.forEachIndexed { i, text ->
            if (i > 0) HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Check, null, Modifier.size(18.dp), tint = IsptecSuccess)
                Spacer(Modifier.width(12.dp))
                Text(text, style = GesKitText.BodySmall, color = IsptecTextPrimary, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HelpEquipmentRow(equipment: Equipment, onClick: () -> Unit) {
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
        }
        Icon(Icons.Outlined.ChevronRight, null, Modifier.size(22.dp), tint = IsptecTextSecondary)
    }
}

private class HelpStep(val text: String, val done: Boolean, val time: String? = null)

@Composable
private fun HelpTimeline(steps: List<HelpStep>) {
    steps.forEachIndexed { i, st ->
        val last = i == steps.lastIndex
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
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
                if (st.done) {
                    Box(Modifier.size(24.dp).background(IsptecPrimary, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = Color.White)
                    }
                } else {
                    Box(Modifier.size(24.dp).border(1.5.dp, IsptecTextDisabled, CircleShape))
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp, top = 2.dp, bottom = if (last) 0.dp else 16.dp)) {
                Text(st.text, style = GesKitText.BodySmall, color = if (st.done) IsptecTextPrimary else IsptecTextSecondary)
                st.time?.let { Text(it, style = GesKitText.CaptionTabular, color = IsptecTextSecondary) }
            }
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
