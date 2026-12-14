package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ao.co.isptec.aplm.geskitinfo.data.model.ConnectionMode
import ao.co.isptec.aplm.geskitinfo.data.repository.AppStatusRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

/* ------------------------------------------------------------------------------------------
 * E12: Comprovativo de levantamento, técnico (rota tech_receipt/{orderId})
 * Usa SuccessTick e ReceiptFooter definidos no E11 (mesmo package).
 * ---------------------------------------------------------------------------------------- */

/** Dados que o zip ainda não modela. */
private object E12Mock {
    const val REQUESTER_DEPT = "Engenharias e Tecnologias"
    const val PICKUP_TIME = "09:42"   // igual a DetailMock.PICKUP_TIME do E14
}

@Composable
fun TechnicianReceiptScreen(
    orderId: String,
    onNewOrder: () -> Unit,
    onHome: () -> Unit,
    orders: OrderRepository = ServiceLocator.orders,
    status: AppStatusRepository = ServiceLocator.status,
) {
    val all by orders.orders.collectAsState()
    val connection by status.connection.collectAsState()
    val order = all.firstOrNull { it.id == orderId }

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
                EmptyStateBlock(Icons.Outlined.Assignment, "Pedido não encontrado")
            } else {
                // 2. Aviso de sincronização (sem ligação ao servidor)
                if (connection != ConnectionMode.ONLINE) {
                    InlineNotice(
                        NoticeVariant.WARNING,
                        "Comprovativo guardado no telemóvel. Sincroniza quando houver ligação.",
                    )
                }
                // 3. Talão de comprovativo
                TalaoCard(
                    barColor = IsptecSuccess,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    ReceiptRow("Solicitante", order.requesterName)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ReceiptRow("Departamento", E12Mock.REQUESTER_DEPT)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ReceiptRow("Referência do pedido", order.code, GesKitText.Code)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ReceiptRow(
                        "Levantado em", "${order.registeredDate}, ${E12Mock.PICKUP_TIME}",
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