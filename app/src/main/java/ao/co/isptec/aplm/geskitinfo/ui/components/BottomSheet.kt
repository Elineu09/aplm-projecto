package ao.co.isptec.aplm.geskitinfo.ui.components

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