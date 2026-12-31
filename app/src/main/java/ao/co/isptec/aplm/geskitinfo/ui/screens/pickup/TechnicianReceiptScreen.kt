package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

/* ------------------------------------------------------------------------------------------
 * E12: Comprovativo de levantamento, técnico (rota tech_receipt/{orderId})
 * Usa SuccessTick e ReceiptFooter definidos no E11 (mesmo package).
 * ---------------------------------------------------------------------------------------- */

@Composable
fun TechnicianReceiptScreen(
    orderId: String,
    onNewOrder: () -> Unit,
    onHome: () -> Unit,
    vm: ReceiptViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsState()
    val order = s.order

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Visto + título
            Column {
                SuccessTick()
                Spacer(Modifier.height(16.dp))
                Text("Levantamento confirmado", style = GesKitText.Title, color = IsptecTextPrimary)
            }

            if (order == null) {
                Text(
                    s.error ?: "A carregar comprovativo…",
                    style = GesKitText.Body, color = IsptecTextSecondary,
                )
            } else {
                // 3. Talão de comprovativo
                TalaoCard(
                    barColor = IsptecSuccess,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    ReceiptRow("Solicitante", order.requesterName)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ReceiptRow("Departamento", order.requesterDepartment)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ReceiptRow("Referência do pedido", order.code, GesKitText.Code)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ReceiptRow(
                        "Levantado em", order.pickedUpAt?.let { "${Dates.date(it)}, ${Dates.time(it)}" } ?: "-",
                        GesKitText.Body.copy(fontFeatureSettings = "tnum"),
                    )
                }
                // 4. Lista compacta de equipamentos
                Column {
                    Text(
                        "Equipamentos entregues (${order.equipment.size})",
                        style = GesKitText.Section, color = IsptecTextPrimary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface)
                            .padding(horizontal = 16.dp),
                    ) {
                        order.equipment.forEachIndexed { i, eq ->
                            if (i > 0) HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    eq.name,
                                    style = GesKitText.BodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(12.dp))
                                EquipmentTagChip(eq.code)
                            }
                        }
                    }
                }
            }
        }

        ReceiptFooter(
            primaryLabel = "Novo pedido", onPrimary = onNewOrder,
            secondaryLabel = "Voltar ao início", onSecondary = onHome,
        )
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, valueStyle: TextStyle = GesKitText.Body) {
    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp)) {
        Text(label, style = GesKitText.Caption, color = IsptecTextSecondary)
        Text(value, style = valueStyle, color = IsptecTextPrimary)
    }
}