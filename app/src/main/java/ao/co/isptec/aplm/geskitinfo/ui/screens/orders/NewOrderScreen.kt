package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E07: Novo pedido (rota new_order). Técnico compõe a lista de equipamentos.
 * ---------------------------------------------------------------------------------------- */

data class Requester(val name: String, val email: String, val department: String)

/** Dados que o zip ainda não modela (lista de solicitantes). O resto vem dos pedidos do MockRepository. */
private object NewOrderMock {
    /** Pedido que este ecrã "está a compor" (rascunho inicial = equipamentos do PED-0137 do zip). */
    const val DRAFT_ORDER_CODE = "PED-0137"
    val REQUESTERS = listOf(
        Requester("Ana Mbala", "ana.mbala@isptec.co.ao", "Departamento de Engenharias e Tecnologias"),
        Requester("Elineu Tomás", "20230812@isptec.co.ao", "Departamento de Tecnologia e Informação"),
        Requester("Carlos Quissanga", "carlos.quissanga@isptec.co.ao", "Departamento de Geociências"),
    )
}

data class NewOrderUiState(
    val requester: Requester,
    val editingRequester: Boolean = false,
    val query: String = "",
    val items: List<Equipment> = emptyList(),
    val showManual: Boolean = false,
    val digits: String = "",
    val scanning: Boolean = false,
    val notice: String? = null,
    /** Dia de devolução (meia-noite UTC, como no DatePicker). */
    val dueDay: Long? = null,
    val dueHour: Int = 16,
    val dueMinute: Int = 0,
    @param:StringRes val dueError: Int? = null,
    val problems: List<ProblemReport> = emptyList(),
) {
    /** Data/hora de devolução em milissegundos UTC (RN13). */
    val dueAt: Long? get() = dueDay?.let { Dates.fromPicker(it, dueHour, dueMinute) }
}

class NewOrderViewModel(
    orders: OrderRepository = MockRepository,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val all = orders.orders.value

    /** Catálogo = todos os equipamentos que aparecem nos pedidos do zip (eq-1 a eq-6). */
    private val catalog: List<Equipment> = all.flatMap { it.equipment }.distinctBy { it.id }.sortedBy { it.id }

    /** Equipamentos emprestados noutros pedidos (Pendente ou Repassado), não disponíveis para este. */
    private val lentElsewhere: Set<String> = all
        .filter { it.code != NewOrderMock.DRAFT_ORDER_CODE && (it.status == OrderStatus.PENDENTE || it.status == OrderStatus.REPASSADO) }
        .flatMap { o -> o.equipment.map { it.id } }
        .toSet()

    private val _state = MutableStateFlow(
        NewOrderUiState(
            requester = NewOrderMock.REQUESTERS.first(),
            items = all.firstOrNull { it.code == NewOrderMock.DRAFT_ORDER_CODE }?.equipment.orEmpty(),
        ),
    )
    val state: StateFlow<NewOrderUiState> = _state.asStateFlow()

    fun editRequester() = _state.update { it.copy(editingRequester = true, query = "") }
    fun onQuery(q: String) = _state.update { it.copy(query = q) }
    fun pickRequester(r: Requester) = _state.update { it.copy(requester = r, editingRequester = false, query = "") }
    fun toggleManual() = _state.update { it.copy(showManual = !it.showManual, digits = "", notice = null) }
    fun onDigits(d: String) = _state.update { it.copy(digits = d) }
    fun remove(eq: Equipment) = _state.update { s -> s.copy(items = s.items.filterNot { it.id == eq.id }, notice = null) }

    fun onDueDay(day: Long) = _state.update { it.copy(dueDay = day).withDueError() }
    fun onDueTime(hour: Int, minute: Int) = _state.update { s ->
        // Escolher a hora antes da data não é erro: a data em falta só se assinala ao registar.
        s.copy(dueHour = hour, dueMinute = minute).let { if (it.dueDay == null) it else it.withDueError() }
    }

    /** Valida o que só se confirma ao registar. Devolve true se o pedido pode seguir. */
    fun validate(): Boolean {
        _state.update { it.withDueError() }
        return _state.value.dueError == null
    }

    private fun NewOrderUiState.withDueError(): NewOrderUiState {
        val due = dueAt
        return copy(
            dueError = when {
                due == null -> R.string.due_error_missing
                due <= now() -> R.string.due_error_past
                else -> null
            },
        )
    }

    /** Fica no estado do ecrã até haver gravação de problemas no Room. */
    fun reportProblem(equipmentId: String, type: ProblemType, description: String) =
        _state.update { it.copy(problems = it.problems + ProblemReport(equipmentId, type, description)) }

    /** Simula a leitura do QR: 350 ms e adiciona o próximo equipamento disponível. */
    fun scan() {
        if (_state.value.scanning) return
        viewModelScope.launch {
            _state.update { it.copy(scanning = true, notice = null) }
            delay(350)
            _state.update { s ->
                val next = catalog.firstOrNull { c -> c.id !in lentElsewhere && s.items.none { it.id == c.id } }
                if (next == null) s.copy(scanning = false, notice = "Não há mais equipamentos disponíveis.")
                else s.copy(scanning = false, items = s.items + next)
            }
        }
    }

    fun addManual() {
        val code = "EQ-${_state.value.digits}"
        _state.update { s ->
            val eq = catalog.firstOrNull { it.code == code }
            when {
                eq == null -> s.copy(notice = "Código não encontrado. Confirme o número da etiqueta.")
                eq.id in lentElsewhere || s.items.any { it.id == eq.id } -> s.copy(notice = "$code já está emprestado.")
                else -> s.copy(items = s.items + eq, digits = "", showManual = false, notice = null)
            }
        }
    }
}

@Composable
fun NewOrderScreen(
    onBack: () -> Unit,
    onRegister: () -> Unit,
    onCancelled: () -> Unit,
    vm: NewOrderViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()
    var detail by remember { mutableStateOf<Equipment?>(null) }
    var report by remember { mutableStateOf<Equipment?>(null) }
    var showCancel by remember { mutableStateOf(false) }
    var problemSent by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(problemSent) { if (problemSent) { delay(3000); problemSent = false } }

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding().imePadding(),
    ) {
        InternalHeader(
            title = "Novo pedido", onBack = onBack,
            rightAction = { GesKitTextButton("Cancelar", { showCancel = true }) },
        )

        LazyColumn(
            Modifier.weight(1f), state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (problemSent) item { InlineNotice(NoticeVariant.SUCCESS, "Problema registado.") }

            // 1. Solicitante
            item { RequesterBlock(s, vm::editRequester, vm::onQuery, vm::pickRequester) }

            // 2. Data e hora de devolução
            item { DueBlock(s, vm::onDueDay, vm::onDueTime) }

            // 3. Leitor QR + entrada manual
            item {
                Column {
                    ScannerViewport(s.scanning, vm::scan)
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.End) {
                        GesKitTextButton("Escrever código", vm::toggleManual)
                    }
                    if (s.showManual) {
                        ManualCodeCard(s.digits, vm::onDigits, s.digits.length >= 4, vm::addManual)
                    }
                }
            }

            // 4. Aviso
            s.notice?.let { msg -> item { InlineNotice(NoticeVariant.WARNING, msg) } }

            // 5. Equipamentos no pedido
            item {
                Column {
                    Text("Equipamentos no pedido (${s.items.size})", style = GesKitText.Section, color = IsptecTextPrimary)
                    Spacer(Modifier.height(12.dp))
                    if (s.items.isEmpty()) {
                        Column(Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface).padding(horizontal = 16.dp)) {
                            EmptyStateBlock(Icons.Outlined.QrCodeScanner, "Leia o código do primeiro equipamento.")
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            s.items.forEach { eq ->
                                EquipmentRowCard(eq, onOpen = { detail = eq }, onRemove = { vm.remove(eq) })
                            }
                        }
                    }
                }
            }
        }

        // Rodapé fixo
        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)) {
                PrimaryButton(
                    "Registar pedido (${s.items.size})",
                    {
                        if (vm.validate()) onRegister()
                        else scope.launch { listState.animateScrollToItem(0) } // o erro pode estar fora do ecrã
                    },
                    enabled = s.items.isNotEmpty(),
                )
            }
        }
    }

    // BS1
    detail?.let { eq ->
        EquipmentDetailSheet(
            equipment = eq, stateLabel = "Disponível",
            onClose = { detail = null },
            onReport = { detail = null; report = eq },
        )
    }
    // BS2
    report?.let { eq ->
        ReportProblemSheet(
            eq, onCancel = { report = null },
            onSend = { type, description ->
                vm.reportProblem(eq.id, type, description)
                report = null
                problemSent = true
            },
        )
    }
    // BS5
    if (showCancel) {
        ConfirmActionSheet(
            title = "Cancelar este pedido?", message = "A lista de equipamentos será descartada.",
            confirmLabel = "Cancelar pedido", dismissLabel = "Continuar a editar",
            onConfirm = { showCancel = false; onCancelled() },
            onDismiss = { showCancel = false },
        )
    }
}

/* ------------------------------ peças do ecrã ------------------------------ */

@Composable
private fun RequesterBlock(
    s: NewOrderUiState, onEdit: () -> Unit, onQuery: (String) -> Unit, onPick: (Requester) -> Unit,
) {
    if (!s.editingRequester) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(GesKitShapes.Card).background(IsptecSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Solicitante", style = GesKitText.Caption, color = IsptecTextSecondary)
                Text(s.requester.name, style = GesKitText.Item, color = IsptecTextPrimary)
                Text(s.requester.department, style = GesKitText.BodySmall, color = IsptecTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            GesKitTextButton("Alterar", onEdit)
        }
    } else {
        val q = s.query.trim().lowercase()
        val suggestions = NewOrderMock.REQUESTERS
            .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.email.lowercase().contains(q) }
            .take(4)
        Column(Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface).padding(14.dp)) {
            InputField("Solicitante", s.query, onQuery, placeholder = "Procurar por nome ou email")
            suggestions.forEach { r ->
                HorizontalDivider(color = IsptecLine)
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .clickable(role = Role.Button, onClick = { onPick(r) }).padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(r.name, style = GesKitText.Item, color = IsptecTextPrimary)
                    Text(r.email, style = GesKitText.Caption, color = IsptecTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun DueBlock(s: NewOrderUiState, onDay: (Long) -> Unit, onTime: (Int, Int) -> Unit) {
    var showDay by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    Column {
        Text(stringResource(R.string.due_section), style = GesKitText.Section, color = IsptecTextPrimary)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SelectField(
                label = stringResource(R.string.due_date),
                value = s.dueAt?.let { Dates.date(it) },
                placeholder = stringResource(R.string.due_date_placeholder),
                onClick = { showDay = true }, modifier = Modifier.weight(3f), isError = s.dueError != null,
            )
            SelectField(
                label = stringResource(R.string.due_time),
                value = "%02d:%02d".format(s.dueHour, s.dueMinute), placeholder = "",
                onClick = { showTime = true }, modifier = Modifier.weight(2f), isError = s.dueError != null,
            )
        }
        s.dueError?.let {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(it), style = GesKitText.BodySmall, color = IsptecError)
        }
    }

    if (showDay) {
        DayPickerDialog(
            selectedDay = s.dueDay, firstDay = remember { Dates.toPicker(System.currentTimeMillis()) },
            onConfirm = { onDay(it); showDay = false }, onDismiss = { showDay = false },
        )
    }
    if (showTime) {
        HourPickerDialog(
            hour = s.dueHour, minute = s.dueMinute,
            onConfirm = { h, m -> onTime(h, m); showTime = false }, onDismiss = { showTime = false },
        )
    }
}

@Composable
private fun ScannerViewport(scanning: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(168.dp).clip(GesKitShapes.Card).background(IsptecPrimary)
            .clickable(onClickLabel = "Ler equipamento", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // padrão de pontos subtil (branco a 10%)
            val step = 14.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) {
                    drawCircle(Color.White.copy(alpha = 0.10f), 1.dp.toPx(), Offset(x, y))
                    x += step
                }
                y += step
            }
            // moldura 104x104 com 4 cantos amarelos
            val frame = 104.dp.toPx(); val arm = 24.dp.toPx(); val r = 4.dp.toPx()
            val left = (size.width - frame) / 2
            val top = (size.height - frame) / 2 - 10.dp.toPx()
            corner(left, top, 1f, 1f, arm, r)
            corner(left + frame, top, -1f, 1f, arm, r)
            corner(left, top + frame, 1f, -1f, arm, r)
            corner(left + frame, top + frame, -1f, -1f, arm, r)
        }
        Icon(
            Icons.Outlined.QrCodeScanner, null,
            Modifier.size(28.dp).offset(y = (-10).dp), tint = Color.White.copy(alpha = 0.5f),
        )
        Text(
            if (scanning) "A identificar…" else "Aponte ao QR do equipamento",
            style = GesKitText.BodySmall, color = Color.White,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
        )
    }
}

private fun DrawScope.corner(x: Float, y: Float, sx: Float, sy: Float, arm: Float, r: Float) {
    val path = Path().apply {
        moveTo(x, y + sy * arm)
        lineTo(x, y + sy * r)
        quadraticTo(x, y, x + sx * r, y)
        lineTo(x + sx * arm, y)
    }
    drawPath(path, IsptecAccent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
private fun ManualCodeCard(digits: String, onDigits: (String) -> Unit, canAdd: Boolean, onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp).clip(GesKitShapes.Card).background(IsptecSurface).padding(14.dp),
    ) {
        Text("Código da etiqueta", style = GesKitText.LabelField, color = IsptecTextPrimary)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().height(56.dp).border(1.dp, IsptecLine, GesKitShapes.Field).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("EQ-", style = GesKitText.Code, color = IsptecTextSecondary)
            Box(Modifier.weight(1f)) {
                if (digits.isEmpty()) Text("0311", style = GesKitText.Code, color = IsptecTextDisabled)
                BasicTextField(
                    value = digits,
                    onValueChange = { v -> onDigits(v.filter { it.isDigit() }.take(4)) },
                    singleLine = true,
                    textStyle = GesKitText.Code.copy(color = IsptecTextPrimary),
                    cursorBrush = SolidColor(IsptecPrimary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Adicionar equipamento", onAdd, enabled = canAdd)
    }
}

/** Linha de equipamento com botão de remover (mode = Remove). */
@Composable
private fun EquipmentRowCard(equipment: Equipment, onOpen: () -> Unit, onRemove: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(GesKitShapes.Card).background(IsptecSurface)
            .clickable(role = Role.Button, onClick = onOpen).padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EquipmentThumb(equipment.type, size = 56.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(equipment.name, style = GesKitText.Item, color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            EquipmentTagChip(equipment.code)
        }
        Box(
            Modifier.size(48.dp).clickable(onClickLabel = "Remover ${equipment.code}", role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Delete, "Remover", Modifier.size(20.dp), tint = IsptecTextSecondary) }
        Spacer(Modifier.width(4.dp))
    }
}
