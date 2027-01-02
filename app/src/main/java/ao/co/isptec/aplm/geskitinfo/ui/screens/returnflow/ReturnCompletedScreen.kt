package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.ui.components.InlineNotice
import ao.co.isptec.aplm.geskitinfo.ui.components.NoticeVariant
import ao.co.isptec.aplm.geskitinfo.ui.components.SkeletonBlock
import ao.co.isptec.aplm.geskitinfo.ui.components.TalaoCard
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.ReceiptFooter
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.ReceiptViewModel
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.SuccessTick
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitText
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecCanvas
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecError
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecLine
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecSuccess
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextPrimary
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextSecondary

/* ------------------------------------------------------------------------------------------
 * E18: Recepção concluída, técnico (rota return_completed/{orderId})
 * Só se abre depois de o servidor registar a recepção. Usa as peças de comprovativo do E11.
 * ---------------------------------------------------------------------------------------- */

@Composable
fun ReturnCompletedScreen(
    orderId: String,
    onReceiveAnother: () -> Unit,
    onHome: () -> Unit,
    vm: ReceiptViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsStateWithLifecycle()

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
                Text(stringResource(R.string.return_done), style = GesKitText.Title, color = IsptecTextPrimary)
            }
            val order = s.order
            val error = s.error
            when {
                order != null -> ReturnSummary(order)
                error != null -> InlineNotice(
                    NoticeVariant.ERROR, error,
                    actionLabel = stringResource(R.string.action_retry), onAction = { vm.load(orderId) },
                )
                else -> SkeletonBlock(Modifier.fillMaxWidth().height(240.dp))
            }
        }

        ReceiptFooter(
            primaryLabel = stringResource(R.string.return_receive_another), onPrimary = onReceiveAnother,
            secondaryLabel = stringResource(R.string.action_go_home), onSecondary = onHome,
        )
    }
}

@Composable
private fun ReturnSummary(order: Order) {
    val late = order.delivery == DeliveryStatus.ATRASADA
    val tabular = GesKitText.Body.copy(fontFeatureSettings = "tnum")
    TalaoCard(
        barColor = IsptecSuccess,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        SummaryRow(stringResource(R.string.order_reference), order.code, GesKitText.Code)
        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
        SummaryRow(stringResource(R.string.return_from), order.requesterName)
        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
        SummaryRow(
            stringResource(R.string.return_at),
            order.returnedAt?.let { "${Dates.date(it)}, ${Dates.time(it)}" } ?: "-", tabular,
        )
        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
        SummaryRow(stringResource(R.string.return_by), order.receivedByName ?: "-")
        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
        SummaryRow(
            stringResource(R.string.delivery_status),
            stringResource(if (late) R.string.delivery_late else R.string.delivery_normal),
            if (late) GesKitText.Body.copy(fontWeight = FontWeight.Medium) else GesKitText.Body,
            valueColor = if (late) IsptecError else IsptecTextPrimary,
        )
        if (order.problems.isNotEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            SummaryRow(stringResource(R.string.return_problems), order.problems.size.toString(), tabular)
        }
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
