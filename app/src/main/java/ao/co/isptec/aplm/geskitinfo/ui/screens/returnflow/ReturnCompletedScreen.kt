package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.ConnectionMode
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.repository.AppStatusRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.ReceiptFooter
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.SuccessTick
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

/* ------------------------------------------------------------------------------------------
 * E18: Recepção concluída, técnico (rota return_completed/{orderId}?problemsCount={count})
 * Usa SuccessTick e ReceiptFooter do E11 (package pickup).
 * ---------------------------------------------------------------------------------------- */

private object E18Mock {
    const val RECEIVED_TIME = "15:12"   // igual a DetailMock.RETURN_TIME do E14
}

@Composable
fun ReturnCompletedScreen(
    orderId: String,
    problemsCount: Int,
    onReceiveAnother: () -> Unit,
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
            Column {
                SuccessTick()
                Spacer(Modifier.height(16.dp))
                Text("Recepção realizada com sucesso.", style = GesKitText.Title, color = IsptecTextPrimary)
            }

            if (order == null) {
                EmptyStateBlock(Icons.Outlined.Assignment, "Pedido não encontrado")
            } else {
                if (connection != ConnectionMode.ONLINE) {
                    InlineNotice(
                        NoticeVariant.WARNING,
                        "Registado no telemóvel. Sincroniza quando houver ligação.",
                    )
                }
                val late = order.delivery == DeliveryStatus.ATRASADA
                TalaoCard(
                    barColor = IsptecSuccess,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    SummaryRow("Referência", order.code, GesKitText.Code)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    SummaryRow("Recebido de", order.requesterName)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    SummaryRow(
                        "Recebido em", "${order.dueDate}, ${E18Mock.RECEIVED_TIME}",
                        GesKitText.Body.copy(fontFeatureSettings = "tnum"),
                    )
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    SummaryRow(
                        "Estado de entrega", if (late) "Atrasada" else "Normal",
                        if (late) GesKitText.Body.copy(fontWeight = FontWeight.Medium) else GesKitText.Body,
                        valueColor = if (late) IsptecError else IsptecTextPrimary,
                    )
                    if (problemsCount > 0) {
                        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                        SummaryRow("Problemas reportados", problemsCount.toString())
                    }
                }
            }
        }

        ReceiptFooter(
            primaryLabel = "Receber outro equipamento", onPrimary = onReceiveAnother,
            secondaryLabel = "Voltar ao início", onSecondary = onHome,
        )
    }
}

@Composable
private fun SummaryRow(
    label: String, value: String,
    valueStyle: TextStyle = GesKitText.Body,
    valueColor: Color = IsptecTextPrimary,
) {
    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp)) {
        Text(label, style = GesKitText.Caption, color = IsptecTextSecondary)
        Text(value, style = valueStyle, color = valueColor)
    }
}

