package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E07: Novo pedido (rota new_order?orderId={orderId}). Técnico compõe a lista de equipamentos.
 * Com orderId, altera um pedido já registado e ainda por levantar (RF3.5).
 * ---------------------------------------------------------------------------------------- */

@Composable
fun NewOrderScreen(
    orderId: String?,
    onBack: () -> Unit,
    onSaved: (orderId: String) -> Unit,
    onCancelled: () -> Unit,
    vm: NewOrderViewModel = viewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<Equipment?>(null) }
    var showCancel by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val withDtiLocation = rememberDtiLocationPermission()
    // Voltar de um pedido já registado mostra outra vez o código, sem gravar as alterações.
    // Se o pedido não abriu, o código também não abriria: volta ao início.
    val goBack = { if (orderId == null || s.loadError != null) onBack() else onSaved(orderId) }
    val editing = orderId != null
    val ready = !editing || s.editing != null

    LaunchedEffect(orderId) { orderId?.let(vm::edit) }
    LaunchedEffect(s.savedOrderId) { s.savedOrderId?.let { vm.onNavigated(); onSaved(it) } }
    BackHandler(enabled = editing, onBack = goBack)

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding().imePadding(),
    ) {
        InternalHeader(
            title = s.editing?.let { stringResource(R.string.order_edit_title, it.code) }
                ?: stringResource(if (editing) R.string.order_edit_loading else R.string.order_new_title),
            onBack = goBack,
            rightAction = {
                GesKitTextButton(stringResource(R.string.action_cancel), { showCancel = true }, enabled = ready && !s.sending)
            },
        )

        LazyColumn(
            Modifier.weight(1f), state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            s.loadError?.let { msg ->
                item {
                    InlineNotice(
                        NoticeVariant.ERROR, msg,
                        actionLabel = stringResource(R.string.action_retry), onAction = { orderId?.let(vm::edit) },
                    )
                }
            }
            if (!ready) {
                if (s.loadError == null) items(4) { SkeletonBlock(Modifier.fillMaxWidth().height(88.dp)) }
                return@LazyColumn
            }

            // 1. Solicitante
            item {
                s.editing?.let {
                    InputField(stringResource(R.string.requester), it.requesterName, {}, enabled = false)
                } ?: InputField(
                    stringResource(R.string.requester_email), s.requesterEmail, vm::onRequesterEmail,
                    placeholder = stringResource(R.string.requester_email_placeholder),
                    keyboardType = KeyboardType.Email, enabled = !s.sending,
                    error = s.requesterError?.let { stringResource(it) },
                )
            }

            // 2. Data e hora de devolução
            item { DueBlock(s, vm::onDueDay, vm::onDueTime) }
            item {
                InputField(
                    stringResource(R.string.care_note), s.careNote, vm::onCareNote,
                    placeholder = stringResource(R.string.care_note_placeholder), enabled = !s.sending,
                )
            }

            // 3. Leitor QR + entrada manual
            item {
                Column {
                    ScannerViewport(s.searching, vm::onScanned)
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.End) {
                        GesKitTextButton(stringResource(R.string.equipment_type_code), vm::toggleManual)
                    }
                    if (s.showManual) {
                        ManualCodeCard(s.digits, vm::onDigits, s.digits.length >= 4 && !s.searching, vm::addManual)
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
                    when {
                        s.sending -> stringResource(if (editing) R.string.order_saving else R.string.order_registering)
                        editing -> stringResource(R.string.order_save, s.items.size)
                        else -> stringResource(R.string.order_register, s.items.size)
                    },
                    {
                        when {
                            // o campo com erro pode estar fora do ecrã
                            !vm.validate() -> scope.launch { listState.animateScrollToItem(0) }
                            editing -> vm.submit()
                            else -> withDtiLocation(vm::submit) // RN06: só o registo exige estar no DTI
                        }
                    },
                    enabled = s.items.isNotEmpty() && !s.sending,
                )
            }
        }
    }

    // BS1
    detail?.let { eq ->
        EquipmentDetailSheet(
            equipment = eq, stateLabel = "Disponível",
            onClose = { detail = null },
            onReport = null, // os problemas relatam-se no levantamento e na devolução (RF3.7, RF3.13)
        )
    }
    // BS5
    if (showCancel) {
        ConfirmActionSheet(
            title = stringResource(R.string.order_cancel_title),
            message = stringResource(if (editing) R.string.order_cancel_registered else R.string.order_cancel_draft),
            confirmLabel = stringResource(R.string.order_cancel_confirm),
            dismissLabel = stringResource(R.string.order_cancel_dismiss),
            onConfirm = { showCancel = false; vm.cancel(onCancelled) },
            onDismiss = { showCancel = false },
        )
    }
}

/* ------------------------------ peças do ecrã ------------------------------ */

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

/** A câmara só se liga ao tocar e fica ligada para ler vários equipamentos seguidos. */
@Composable
private fun ScannerViewport(searching: Boolean, onScanned: (String) -> Unit) {
    var cameraOn by rememberSaveable { mutableStateOf(false) }
    if (cameraOn) {
        Box(Modifier.fillMaxWidth().height(240.dp).clip(GesKitShapes.Card).background(IsptecPrimary)) {
            QrCamera(onScanned, Modifier.fillMaxSize())
            if (searching) ScannerCaption(stringResource(R.string.equipment_searching))
        }
        GesKitTextButton(stringResource(R.string.camera_close), { cameraOn = false })
        return
    }
    val open = stringResource(R.string.equipment_scan_hint)
    Box(
        Modifier.fillMaxWidth().height(168.dp).clip(GesKitShapes.Card).background(IsptecPrimary)
            .clickable(onClickLabel = open, role = Role.Button, onClick = { cameraOn = true }),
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
        ScannerCaption(if (searching) stringResource(R.string.equipment_searching) else open)
    }
}

@Composable
private fun BoxScope.ScannerCaption(text: String) {
    Text(
        text, style = GesKitText.BodySmall, color = Color.White,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
    )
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
