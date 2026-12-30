package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E17: Conferir devolução, técnico (rota check_return/{orderId}). Usa BS1, BS2.
 * ---------------------------------------------------------------------------------------- */

/** Dados que o zip ainda não modela. O OrderRepository não tem escrita, por isso as recepções ficam aqui. */
private object E17Mock {
    const val DEPARTMENT = "Engenharias e Tecnologias"
    const val REGISTERED_TIME = "09:38"          // igual a DetailMock.REGISTERED_TIME do E14
    val received = MutableStateFlow<Set<String>>(emptySet())  // ids de pedidos recebidos
    /** Põe a true para ver o erro "Não foi possível registar a recepção" (só falha uma vez). */
    var failNextRegister = false
}

data class CheckReturnUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val checkedIds: Set<String> = emptySet(),
    val missingIds: Set<String> = emptySet(),
    val problems: List<ProblemReport> = emptyList(),
    val problemRegistered: Boolean = false,
    val registering: Boolean = false,
    val registerError: Boolean = false,
) {
    val reportedIds: Set<String> get() = problems.map { it.equipmentId }.toSet()
    val total: Int get() = order?.equipment?.size ?: 0
    val uncheckedCount: Int
        get() = order?.equipment?.count { it.id !in checkedIds && it.id !in missingIds } ?: 0
    val canRegister: Boolean get() = order != null && !loading && !registering && uncheckedCount == 0
}

class CheckReturnViewModel(
    private val orders: OrderRepository = MockRepository,
) : ViewModel() {

    private data class Local(
        val orderId: String? = null,
        val loading: Boolean = true,
        val checked: Set<String> = emptySet(),
        val missing: Set<String> = emptySet(),
        val problems: List<ProblemReport> = emptyList(),
        val problemRegistered: Boolean = false,
        val registering: Boolean = false,
        val registerError: Boolean = false,
    )

    private val local = MutableStateFlow(Local())
    private var job: Job? = null

    /** Simula a latência do servidor. No fim marca N-1 equipamentos como conferidos (para mostrar o contador). */
    fun load(id: String) {
        if (local.value.orderId == id) return
        local.value = Local(orderId = id)
        job?.cancel()
        job = viewModelScope.launch {
            delay(350)
            val eq = orders.orders.value.firstOrNull { it.id == id }?.equipment.orEmpty()
            local.update { it.copy(loading = false, checked = eq.dropLast(1).map { e -> e.id }.toSet()) }
        }
    }

    fun toggleChecked(id: String) = local.update {
        if (id in it.checked) it.copy(checked = it.checked - id)
        else it.copy(checked = it.checked + id, missing = it.missing - id)
    }

    fun toggleMissing(id: String) = local.update {
        if (id in it.missing) it.copy(missing = it.missing - id)
        else it.copy(missing = it.missing + id, checked = it.checked - id)
    }

    fun reportProblem(equipmentId: String, type: ProblemType, description: String) = local.update {
        it.copy(problems = it.problems + ProblemReport(equipmentId, type, description), problemRegistered = true)
    }

    /** Regista a recepção (mock) e chama onDone com o número de problemas reportados. */
    fun register(onDone: (problemsCount: Int) -> Unit) {
        val snapshot = state.value
        val id = local.value.orderId ?: return
        if (!snapshot.canRegister) return
        local.update { it.copy(registering = true, registerError = false) }
        viewModelScope.launch {
            delay(350)
            if (E17Mock.failNextRegister) {
                E17Mock.failNextRegister = false
                local.update { it.copy(registering = false, registerError = true) }
            } else {
                E17Mock.received.update { it + id }
                local.update { it.copy(registering = false) }
                onDone(snapshot.problems.size)
            }
        }
    }

    val state: StateFlow<CheckReturnUiState> = combine(orders.orders, local) { all, l ->
        CheckReturnUiState(
            loading = l.loading || l.orderId == null,
            order = all.firstOrNull { it.id == l.orderId },
            checkedIds = l.checked,
            missingIds = l.missing,
            problems = l.problems,
            problemRegistered = l.problemRegistered,
            registering = l.registering,
            registerError = l.registerError,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckReturnUiState())
}

@Composable
fun CheckReturnScreen(
    orderId: String,
    onBack: () -> Unit,
    onRegistered: (orderId: String, problemsCount: Int) -> Unit,
    vm: CheckReturnViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsState()
    val order = s.order

    var detailEquipment by remember { mutableStateOf<Equipment?>(null) }
    var reportEquipment by remember { mutableStateOf<Equipment?>(null) }

    val register: () -> Unit = { vm.register { n -> onRegistered(orderId, n) } }
    val overdue = order?.delivery == DeliveryStatus.ATRASADA

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        InternalHeader(title = "Conferir devolução", onBack = onBack)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Avisos condicionais
            if (s.problemRegistered) {
                item { InlineNotice(NoticeVariant.SUCCESS, "Problema registado.") }
            }
            if (s.registerError) {
                item {
                    InlineNotice(
                        NoticeVariant.ERROR, "Não foi possível registar a recepção. Nada foi alterado.",
                        actionLabel = "Tentar de novo", onAction = register,
                    )
                }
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
                                "Equipamentos a receber (${s.total})",
                                style = GesKitText.Section, color = IsptecTextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "${s.total - s.uncheckedCount} de ${s.total} conferidos",
                                style = GesKitText.BodySmallTabular, color = IsptecTextSecondary,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            order.equipment.forEach { eq ->
                                CheckRowCard(
                                    equipment = eq,
                                    checked = eq.id in s.checkedIds,
                                    missing = eq.id in s.missingIds,
                                    reported = eq.id in s.reportedIds,
                                    onToggleChecked = { vm.toggleChecked(eq.id) },
                                    onToggleMissing = { vm.toggleMissing(eq.id) },
                                    onOpen = { detailEquipment = eq },
                                    onReport = { reportEquipment = eq },
                                )
                            }
                        }
                    }
                }
                // 4. Aviso enquanto houver itens sem conferência
                if (s.uncheckedCount > 0) {
                    item {
                        InlineNotice(
                            NoticeVariant.WARNING,
                            if (s.uncheckedCount == 1) "Falta conferir 1 equipamento."
                            else "Falta conferir ${s.uncheckedCount} equipamentos.",
                        )
                    }
                }
            } else {
                item { EmptyStateBlock(Icons.Outlined.Assignment, "Pedido não encontrado") }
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
                    text = if (s.loading || s.registering) "A registar…" else "Registar recepção",
                    onClick = register, enabled = s.canRegister,
                )
                GesKitTextButton("Cancelar", onBack, Modifier.fillMaxWidth(), enabled = !s.registering)
            }
        }
    }

    // BS1: detalhe do equipamento
    detailEquipment?.let { eq ->
        EquipmentDetailSheet(
            equipment = eq,
            stateLabel = when {
                eq.id in s.reportedIds -> "Problema reportado"
                eq.id in s.missingIds -> "Não devolvido"
                else -> "Emprestado"
            },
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
                Text(E17Mock.DEPARTMENT, style = GesKitText.BodySmall, color = IsptecTextSecondary)
                Text(
                    "Pedido de ${order.registeredDate}, ${E17Mock.REGISTERED_TIME}",
                    style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
                )
            }
            Column(Modifier.padding(top = 2.dp), horizontalAlignment = Alignment.End) {
                if (overdue) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LateChip()
                        Text(
                            "${order.overdueDays} ${if (order.overdueDays == 1) "dia" else "dias"}",
                            style = GesKitText.Caption, color = IsptecError,
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = IsptecTextSecondary)
                        Text("Normal", style = GesKitText.Caption, color = IsptecTextSecondary)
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
    missing: Boolean,
    reported: Boolean,
    onToggleChecked: () -> Unit,
    onToggleMissing: () -> Unit,
    onOpen: () -> Unit,
    onReport: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(GesKitShapes.Card).background(IsptecSurface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Caixa de verificação (alvo 48x48)
        Box(
            Modifier.size(48.dp).toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggleChecked() }),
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
                if (reported) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Flag, null, Modifier.size(13.dp), tint = IsptecWarning)
                        Spacer(Modifier.width(4.dp))
                        Text("Problema reportado", style = GesKitText.Caption, color = IsptecWarningText)
                    }
                }
                if (missing) {
                    Spacer(Modifier.height(4.dp))
                    Text("Não devolvido", style = GesKitText.Caption, color = IsptecError)
                }
            }
        }
        // Direita: "Falta" (só se não conferido) + bandeira
        if (!checked) {
            Box(
                Modifier.height(32.dp).clip(GesKitShapes.Chip)
                    .background(if (missing) IsptecErrorTint else IsptecCanvas)
                    .border(1.dp, if (missing) IsptecError else IsptecLine, GesKitShapes.Chip)
                    .clickable(onClickLabel = "Marcar como não devolvido", role = Role.Button, onClick = onToggleMissing)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Falta", style = GesKitText.Caption, color = if (missing) IsptecError else IsptecTextSecondary)
            }
        }
        Box(
            Modifier.size(44.dp, 48.dp)
                .clickable(onClickLabel = "Reportar problema", role = Role.Button, onClick = onReport),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Flag, "Reportar problema", Modifier.size(20.dp),
                tint = if (reported) IsptecWarning else IsptecTextSecondary,
            )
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
