package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.QRCodeCanvas
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.SuccessTick
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

/* ------------------------------------------------------------------------------------------
 * E15: Devolver, o solicitante apresenta o código (rota return_code/{orderId})
 * ---------------------------------------------------------------------------------------- */

@Composable
fun ReturnCodeScreen(
    orderId: String,
    onBack: () -> Unit,
    onBackToOrder: () -> Unit,
    onHome: () -> Unit,
    vm: ReturnCodeViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsStateWithLifecycle()
    val order = s.order

    if (s.confirmed && order != null) {
        BackHandler(onBack = onHome)
        ReturnRegistered(order, onHome)
        return
    }

    KeepBrightnessMax()
    val overdue = order?.delivery == DeliveryStatus.ATRASADA

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        InternalHeader(title = stringResource(R.string.return_title), onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Introdução
            Column {
                Text(stringResource(R.string.return_show_code), style = GesKitText.Title, color = IsptecTextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.return_show_code_body),
                    style = GesKitText.BodySmall, color = IsptecTextSecondary,
                )
            }

            // 2. Avisos condicionais
            s.error?.let {
                InlineNotice(
                    NoticeVariant.ERROR, it,
                    actionLabel = stringResource(R.string.action_retry), onAction = vm::retry,
                )
            }
            if (!s.loading && order == null) return@Column

            // 3. Talão grande
            TalaoCard(
                barColor = if (overdue) IsptecError else IsptecAccent,
                modifier = Modifier.fillMaxWidth(),
                notchFraction = 0.76f, // a perfuração cai na margem branca inferior do QR
                perforated = true,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            ) {
                if (order != null) {
                    val n = order.equipment.size
                    Text(
                        pluralStringResource(R.plurals.return_equipment_count, n, n),
                        style = GesKitText.Item, color = IsptecTextPrimary,
                    )
                    if (overdue) {
                        Text(
                            pluralStringResource(R.plurals.return_overdue, order.overdueDays, order.overdueDays),
                            style = GesKitText.BodySmallTabular.copy(fontWeight = FontWeight.Medium),
                            color = IsptecError,
                        )
                    } else {
                        Text(
                            stringResource(R.string.return_due, "${order.dueDate}, ${order.dueTime}"),
                            style = GesKitText.BodySmallTabular, color = IsptecTextSecondary,
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                    // O mesmo código do pedido: é o que o técnico lê em «Receber equipamento» (RF3.10)
                    if (order == null) SkeletonBlock(Modifier.size(200.dp), GesKitShapes.Image)
                    else QRCodeCanvas(order.code, size = 200.dp)
                }
                if (order != null) {
                    Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
                        Text(
                            order.code,
                            style = GesKitText.Code.copy(fontSize = 32.sp, lineHeight = 40.sp),
                            color = IsptecTextPrimary,
                        )
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp)) {
            GesKitTextButton(stringResource(R.string.return_back_to_order), onBackToOrder, Modifier.fillMaxWidth())
        }
    }
}

/** Vista de sucesso, mostrada logo que o técnico confirma. */
@Composable
private fun ReturnRegistered(order: Order, onHome: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            SuccessTick()
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.return_registered), style = GesKitText.Title, color = IsptecTextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.return_registered_body, order.receivedByName ?: "-", order.code),
                style = GesKitText.BodySmall, color = IsptecTextSecondary,
            )
        }
        PrimaryButton(stringResource(R.string.action_go_home), onHome)
    }
}
