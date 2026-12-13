package ao.co.isptec.aplm.geskitinfo.ui.components

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.platform.LocalConfiguration

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GesKitSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = GesKitShapes.BottomSheetTop,
        containerColor = IsptecSurface,
        scrimColor = IsptecPrimary.copy(alpha = 0.4f),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 8.dp).size(36.dp, 4.dp).background(IsptecLine, RoundedCornerShape(2.dp)))
        },
        content = content,
    )
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        Modifier.size(24.dp).border(2.dp, if (selected) IsptecPrimary else IsptecTextDisabled, CircleShape),
        contentAlignment = Alignment.Center,
    ) { if (selected) Box(Modifier.size(12.dp).background(IsptecPrimary, CircleShape)) }
}

/** BS3: escolher departamento */
@Composable
fun DepartmentPickerSheet(
    departments: List<String>, selected: String?,
    onConfirm: (String) -> Unit, onDismiss: () -> Unit,
) {
    var temp by remember { mutableStateOf(selected) }
    val sheetHeight = (LocalConfiguration.current.screenHeightDp * 0.6f).dp
    GesKitSheet(onDismiss) {
        Column(Modifier.height(sheetHeight)) {
            Text("A que área pertence?", style = GesKitText.Section, color = IsptecTextPrimary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            LazyColumn(Modifier.weight(1f)) {
                items(departments) { d ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .selectable(selected = d == temp, role = Role.RadioButton, onClick = { temp = d })
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(d, style = GesKitText.Body, color = IsptecTextPrimary, modifier = Modifier.weight(1f))
                        RadioDot(d == temp)
                    }
                    HorizontalDivider(color = IsptecLine)
                }
            }
            HorizontalDivider(color = IsptecLine)
            PrimaryButton(
                "Confirmar", onClick = { temp?.let(onConfirm) }, enabled = temp != null,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            )
        }
    }
}

/** BS4: ordenar e filtrar pedidos */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderFiltersSheet(
    sort: OrderSort, delivery: DeliveryStatus?,
    onApply: (OrderSort, DeliveryStatus?) -> Unit, onDismiss: () -> Unit,
) {
    var tSort by remember { mutableStateOf(sort) }
    var tDelivery by remember { mutableStateOf(delivery) }
    GesKitSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("Filtrar pedidos", style = GesKitText.Section, color = IsptecTextPrimary)
            Spacer(Modifier.height(16.dp))
            Text("Ordenar", style = GesKitText.Caption, color = IsptecTextSecondary)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrderSort.entries.forEach { s ->
                    SelectableChip(s.label, tSort == s, { tSort = s }, inactiveColor = IsptecCanvas)
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Entrega", style = GesKitText.Caption, color = IsptecTextSecondary)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectableChip("Normal", tDelivery == DeliveryStatus.NORMAL, {
                    tDelivery = if (tDelivery == DeliveryStatus.NORMAL) null else DeliveryStatus.NORMAL
                }, inactiveColor = IsptecCanvas)
                SelectableChip("Atrasada", tDelivery == DeliveryStatus.ATRASADA, {
                    tDelivery = if (tDelivery == DeliveryStatus.ATRASADA) null else DeliveryStatus.ATRASADA
                }, inactiveColor = IsptecCanvas)
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 24.dp)) {
                SecondaryButton("Limpar", { tSort = OrderSort.RECENTES; tDelivery = null }, Modifier.weight(1f))
                PrimaryButton("Aplicar filtros", { onApply(tSort, tDelivery) }, Modifier.weight(2f))
            }
        }
    }
}
/* ============================================================================
 * E07 / E14: BS1 (detalhe de equipamento), BS2 (reportar problema), BS5 (confirmar acção)
 * ========================================================================== */

@Composable
fun EquipmentTagChip(code: String, modifier: Modifier = Modifier) {
    Box(
        modifier.height(24.dp).background(IsptecAccentTint, GesKitShapes.Chip).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(code, style = GesKitText.CodeSmall, color = IsptecTextPrimary) }
}

private fun EquipmentType.typeLabel() = when (this) {
    EquipmentType.PORTATIL -> "Portátil"
    EquipmentType.PROJECTOR -> "Projector"
    EquipmentType.CABO -> "Cabo"
    EquipmentType.ADAPTADOR -> "Adaptador"
    EquipmentType.EXTENSAO -> "Extensão eléctrica"
}

@Composable
private fun SheetCircleButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(IsptecCanvas)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, Modifier.size(22.dp), tint = IsptecTextPrimary) }
}

/** BS1: detalhe de equipamento (70% do ecrã). */
@Composable
fun EquipmentDetailSheet(equipment: Equipment, stateLabel: String, onClose: () -> Unit, onReport: () -> Unit) {
    val sheetHeight = (LocalConfiguration.current.screenHeightDp * 0.7f).dp
    val rows = listOf(
        "Tipo" to equipment.type.typeLabel(),
        "Marca e modelo" to equipment.name,
        "Número de série" to "SN-${equipment.code.removePrefix("EQ-")}-DTI",
        "Estado actual" to stateLabel,
    )
    GesKitSheet(onClose) {
        Column(Modifier.height(sheetHeight)) {
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
                Arrangement.SpaceBetween, Alignment.CenterVertically,
            ) {
                SheetCircleButton(Icons.Outlined.Close, "Fechar", onClose)
                SheetCircleButton(Icons.Outlined.Flag, "Reportar problema", onReport)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(IsptecSurface2, GesKitShapes.Image),
                    contentAlignment = Alignment.Center,
                ) { EquipmentThumb(equipment.type, size = 96.dp) }
                Spacer(Modifier.height(16.dp))
                EquipmentTagChip(equipment.code)
                Spacer(Modifier.height(6.dp))
                Text(equipment.name, style = GesKitText.Title, color = IsptecTextPrimary)
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = IsptecLine)
                rows.forEachIndexed { i, (label, value) ->
                    if (i > 0) HorizontalDivider(color = IsptecLine)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 10.dp),
                        Arrangement.SpaceBetween, Alignment.CenterVertically,
                    ) {
                        Text(label, style = GesKitText.Caption, color = IsptecTextSecondary)
                        Spacer(Modifier.width(16.dp))
                        Text(value, style = GesKitText.Body, color = IsptecTextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    }
                }
                HorizontalDivider(color = IsptecLine)
                Spacer(Modifier.height(16.dp))
            }
            HorizontalDivider(color = IsptecLine)
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SecondaryButton("Reportar problema", onReport)
                PrimaryButton("Fechar", onClose)
            }
        }
    }
}

private val problemTypes = listOf("Não liga", "Ecrã danificado", "Falta acessório", "Bateria", "Teclado ou rato", "Outro")

/** BS2: reportar problema (85% do ecrã). */
@Composable
fun ReportProblemSheet(equipment: Equipment, onCancel: () -> Unit, onSend: () -> Unit) {
    val sheetHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
    var type by remember { mutableStateOf<String?>(null) }
    var description by remember { mutableStateOf("") }
    var descFocused by remember { mutableStateOf(false) }
    var photoAttached by remember { mutableStateOf(false) } // simulado: não abre câmara nem galeria
    GesKitSheet(onCancel) {
        Column(Modifier.height(sheetHeight)) {
            // Cabeçalho
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
                Text("Que problema encontrou?", style = GesKitText.Section, color = IsptecTextPrimary)
                Text(
                    buildAnnotatedString {
                        append("${equipment.name}, ")
                        withStyle(SpanStyle(fontFamily = IbmPlexMono, color = IsptecTextPrimary)) { append(equipment.code) }
                    },
                    style = GesKitText.BodySmall, color = IsptecTextSecondary,
                )
            }
            // Conteúdo
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            ) {
                problemTypes.forEachIndexed { i, t ->
                    if (i > 0) HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    Row(
                        Modifier.fillMaxWidth().height(48.dp)
                            .selectable(selected = type == t, role = Role.RadioButton, onClick = { type = t }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioDot(type == t)
                        Spacer(Modifier.width(12.dp))
                        Text(t, style = GesKitText.Body, color = IsptecTextPrimary)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row {
                    Text("Descrição", style = GesKitText.LabelField, color = IsptecTextPrimary)
                    Text(" (opcional)", style = GesKitText.BodySmall, color = IsptecTextSecondary)
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.fillMaxWidth().height(112.dp)
                        .background(IsptecSurface, GesKitShapes.Field)
                        .border(
                            if (descFocused) 2.dp else 1.dp,
                            if (descFocused) IsptecPrimary else IsptecLine, GesKitShapes.Field,
                        ),
                ) {
                    Box(Modifier.fillMaxSize().padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 28.dp)) {
                        if (description.isEmpty()) {
                            Text("Explique brevemente o que observou", style = GesKitText.Body, color = IsptecTextDisabled)
                        }
                        BasicTextField(
                            value = description, onValueChange = { if (it.length <= 300) description = it },
                            textStyle = GesKitText.Body.copy(color = IsptecTextPrimary),
                            cursorBrush = SolidColor(IsptecPrimary),
                            modifier = Modifier.fillMaxSize().onFocusChanged { descFocused = it.isFocused },
                        )
                    }
                    Text(
                        "${description.length}/300", style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 8.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text("Foto do equipamento (opcional)", style = GesKitText.LabelField, color = IsptecTextPrimary)
                Spacer(Modifier.height(8.dp))
                if (!photoAttached) {
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 96.dp)
                            .drawBehind {
                                drawRoundRect(
                                    color = IsptecLine,
                                    cornerRadius = CornerRadius(12.dp.toPx()),
                                    style = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx())),
                                    ),
                                )
                            }
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, null, Modifier.size(24.dp), tint = IsptecTextSecondary)
                        Text("Tirar foto ou escolher da galeria", style = GesKitText.BodySmall, color = IsptecTextSecondary)
                        SecondaryButton("Escolher foto", { photoAttached = true }, Modifier.height(40.dp))
                    }
                } else {
                    Box(Modifier.size(80.dp)) {
                        Box(
                            Modifier.align(Alignment.BottomStart).size(72.dp)
                                .background(IsptecSurface2, GesKitShapes.Image)
                                .border(1.dp, IsptecLine, GesKitShapes.Image),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.Image, null, Modifier.size(28.dp), tint = IsptecTextSecondary) }
                        Box(
                            Modifier.align(Alignment.TopEnd).size(28.dp).clip(CircleShape).background(IsptecPrimary)
                                .clickable(onClickLabel = "Remover foto", role = Role.Button) { photoAttached = false },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.Close, "Remover foto", Modifier.size(16.dp), tint = Color.White) }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            // Rodapé fixo
            HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SecondaryButton("Cancelar", onCancel, Modifier.weight(1f))
                PrimaryButton("Enviar relatório", onSend, Modifier.weight(2f), enabled = type != null)
            }
        }
    }
}

/** BS5: confirmar uma acção destrutiva (ex.: cancelar pedido). */
@Composable
fun ConfirmActionSheet(
    title: String, message: String, confirmLabel: String, dismissLabel: String,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
    GesKitSheet(onDismiss) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp)) {
            Text(title, style = GesKitText.Section, color = IsptecTextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(message, style = GesKitText.BodySmall, color = IsptecTextSecondary)
            Spacer(Modifier.height(24.dp))
            DestructiveButton(confirmLabel, onConfirm)
            Spacer(Modifier.height(8.dp))
            GesKitTextButton(dismissLabel, onDismiss, Modifier.fillMaxWidth())
        }
    }
}