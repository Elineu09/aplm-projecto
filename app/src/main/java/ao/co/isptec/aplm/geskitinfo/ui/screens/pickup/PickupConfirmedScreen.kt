package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

/* ------------------------------------------------------------------------------------------
 * E11: Levantamento confirmado, solicitante (rota pickup_confirmed/{orderId}?isTransfer=...)
 * Também define SuccessTick e ReceiptFooter, que o E12 reutiliza (mesmo package).
 * ---------------------------------------------------------------------------------------- */

/** Dados que o zip ainda não modela. */
private object E11Mock {
    const val TECHNICIAN = "Luis Almeida"                       // técnico do MockRepository (igual ao E10)
    const val REQUESTER_DEPT = "Engenharias e Tecnologias"
    const val CARE_NOTE = "Transporte o portátil na mochila acolchoada. Não deixe equipamentos no carro."
    /** Põe a true para ver o aviso "erro ao guardar localmente". */
    var simulateLocalSaveError = false
}

/** Círculo verde-claro 56 dp com visto de 32 dp desenhado em 300 ms. */
@Composable
fun SuccessTick(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(300)) }
    Box(
        modifier.size(56.dp).background(IsptecSuccessTint, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(32.dp)) {
            val w = size.width
            val path = Path().apply {
                moveTo(w * 0.22f, w * 0.52f)
                lineTo(w * 0.42f, w * 0.72f)
                lineTo(w * 0.78f, w * 0.30f)
            }
            val measure = PathMeasure()
            measure.setPath(path, false)
            val partial = Path()
            measure.getSegment(0f, measure.length * progress.value, partial, true)
            drawPath(
                partial, IsptecSuccess,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/** Rodapé fixo dos ecrãs de comprovativo: botão primário + botão de texto. */
@Composable
fun ReceiptFooter(
    primaryLabel: String, onPrimary: () -> Unit,
    secondaryLabel: String, onSecondary: () -> Unit,
    primaryEnabled: Boolean = true,
) {
    Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
        Column(
            Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PrimaryButton(primaryLabel, onPrimary, enabled = primaryEnabled)
            GesKitTextButton(secondaryLabel, onSecondary, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun PickupConfirmedScreen(
    orderId: String,
    isTransfer: Boolean,
    onViewOrder: () -> Unit,
    onHome: () -> Unit,
    orders: OrderRepository = ServiceLocator.orders,
) {
    val all by orders.orders.collectAsState()
    val order = all.firstOrNull { it.id == orderId }
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Bloco de sucesso (alinhado à esquerda)
            Column {
                SuccessTick()
                Spacer(Modifier.height(16.dp))
                Text(
                    if (isTransfer) "Repasse recebido" else "Levantamento registado",
                    style = GesKitText.Title, color = IsptecTextPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (isTransfer) "A responsabilidade passou para si."
                    else "Os equipamentos ficam em seu nome até à devolução.",
                    style = GesKitText.BodySmall, color = IsptecTextSecondary,
                )
            }

            if (order == null) {
                EmptyStateBlock(Icons.Outlined.Assignment, "Pedido não encontrado")
            } else {
                // 2. Erro local ao guardar o comprovativo
                if (E11Mock.simulateLocalSaveError) {
                    InlineNotice(
                        NoticeVariant.WARNING,
                        "Guarde a referência ${order.code}. O comprovativo não ficou guardado no telemóvel.",
                        actionLabel = if (copied) "Referência copiada" else "Copiar referência",
                        onAction = {
                            clipboard.setText(AnnotatedString(order.code))
                            copied = true
                        },
                    )
                }
                // 3. Talão de comprovativo
                TalaoCard(
                    barColor = IsptecSuccess,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    ProofRow("Referência do pedido", order.code, GesKitText.Code)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ProofRow(
                        "Devolver até", "${order.dueDate}, ${order.dueTime}",
                        GesKitText.Body.copy(fontFeatureSettings = "tnum"),
                    )
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ProofRow("Local de devolução", order.location)
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ProofRow(
                        "Entregue por",
                        if (isTransfer) "${order.requesterName}, ${E11Mock.REQUESTER_DEPT}"
                        else "${E11Mock.TECHNICIAN}, técnico do DTI",
                    )
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    ProofRow("Cuidados", E11Mock.CARE_NOTE)
                }
            }
        }

        ReceiptFooter(
            primaryLabel = "Ver pedido", onPrimary = onViewOrder,
            secondaryLabel = "Voltar ao início", onSecondary = onHome,
            primaryEnabled = order != null,
        )
    }
}

@Composable
private fun ProofRow(label: String, value: String, valueStyle: TextStyle = GesKitText.Body) {
    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp)) {
        Text(label, style = GesKitText.Caption, color = IsptecTextSecondary)
        Text(value, style = valueStyle, color = IsptecTextPrimary)
    }
}