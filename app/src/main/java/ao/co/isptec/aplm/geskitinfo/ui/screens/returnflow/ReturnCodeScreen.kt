package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.QRCodeCanvas
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.SuccessTick
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E15: Devolver, o solicitante apresenta o código (rota return_code/{orderId})
 * ---------------------------------------------------------------------------------------- */

/**
 * O OrderRepository ainda não tem escrita, por isso as devoluções confirmadas ficam aqui,
 * em memória. Ver a sugestão markReturned() para as passar para o MockRepository.
 */
private object E15Mock {
    val returned = MutableStateFlow<Set<String>>(emptySet())  // ids de pedidos devolvidos
}

data class ReturnCodeUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val error: Boolean = false,
    val confirmed: Boolean = false,
    val connection: ConnectionMode = ConnectionMode.ONLINE,
) {
    val offline: Boolean get() = connection != ConnectionMode.ONLINE
}

class ReturnCodeViewModel(
    orders: OrderRepository = MockRepository,
    status: AppStatusRepository = MockRepository,
) : ViewModel() {

    private data class Local(val orderId: String? = null, val loading: Boolean = true)

    private val local = MutableStateFlow(Local())
    private var job: Job? = null

    /** Simula a geração do código no servidor (estado "a carregar"). */
    fun load(id: String, force: Boolean = false) {
        if (!force && local.value.orderId == id) return
        local.value = Local(orderId = id)
        job?.cancel()
        job = viewModelScope.launch {
            delay(350)
            local.update { it.copy(loading = false) }
        }
    }

    fun retry() { local.value.orderId?.let { load(it, force = true) } }

    /** Tocar no QR simula o técnico a confirmar a recepção. */
    fun simulateTechnicianConfirmation() {
        val id = local.value.orderId ?: return
        E15Mock.returned.update { it + id }
    }

    val state: StateFlow<ReturnCodeUiState> = combine(
        orders.orders, status.connection, local, E15Mock.returned,
    ) { all, conn, l, returned ->
        val order = all.firstOrNull { it.id == l.orderId }
        ReturnCodeUiState(
            loading = l.loading || l.orderId == null,
            order = order,
            error = !l.loading && l.orderId != null && order == null,
            confirmed = l.orderId != null && l.orderId in returned,
            connection = conn,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReturnCodeUiState())
}

@Composable
fun ReturnCodeScreen(
    orderId: String,
    onBack: () -> Unit,
    onBackToOrder: () -> Unit,
    onHome: () -> Unit,
    vm: ReturnCodeViewModel = viewModel(),
) {
    LaunchedEffect(orderId) { vm.load(orderId) }
    val s by vm.state.collectAsState()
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
        InternalHeader(title = "Devolver", onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Introdução
            Column {
                Text("Mostre este código ao técnico", style = GesKitText.Title, color = IsptecTextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "O técnico lê o código e confere os equipamentos.",
                    style = GesKitText.BodySmall, color = IsptecTextSecondary,
                )
            }

            // 2. Avisos condicionais
            if (s.error) {
                InlineNotice(
                    NoticeVariant.ERROR, "Não foi possível gerar o código.",
                    actionLabel = "Tentar de novo", onAction = vm::retry,
                )
            }
            if (s.offline) {
                InlineNotice(NoticeVariant.INFO, "Sem ligação. O técnico confirma quando houver rede.")
            }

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
                        if (n == 1) "1 equipamento para devolver" else "$n equipamentos para devolver",
                        style = GesKitText.Item, color = IsptecTextPrimary,
                    )
                    if (overdue) {
                        Text(
                            "Atrasado há ${order.overdueDays} ${if (order.overdueDays == 1) "dia" else "dias"}",
                            style = GesKitText.BodySmallTabular.copy(fontWeight = FontWeight.Medium),
                            color = IsptecError,
                        )
                    } else {
                        Text(
                            "Entrega até ${order.dueDate}, ${order.dueTime}",
                            style = GesKitText.BodySmallTabular, color = IsptecTextSecondary,
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                    when {
                        s.loading -> SkeletonBlock(Modifier.size(200.dp), GesKitShapes.Image)
                        order != null -> QRCodeCanvas(
                            value = "DEV-${order.code}",
                            modifier = Modifier.clickable(
                                onClickLabel = "Simular confirmação do técnico",
                                role = Role.Button, onClick = vm::simulateTechnicianConfirmation,
                            ),
                            size = 200.dp,
                        )
                        // Erro: QR esbatido (30%), sem acção
                        else -> QRCodeCanvas(value = "DEV-PED-0000", modifier = Modifier.alpha(0.3f), size = 200.dp)
                    }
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
            GesKitTextButton("Voltar ao pedido", onBackToOrder, Modifier.fillMaxWidth())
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
            Text("Devolução registada", style = GesKitText.Title, color = IsptecTextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                buildAnnotatedString {
                    append("O técnico do DTI confirmou a recepção de ")
                    withStyle(SpanStyle(fontFamily = IbmPlexMono, color = IsptecTextPrimary)) { append(order.code) }
                    append(".")
                },
                style = GesKitText.BodySmall, color = IsptecTextSecondary,
            )
        }
        PrimaryButton("Voltar ao início", onHome)
    }
}

/* ------------------------------- peças privadas ------------------------------- */

/** Brilho do ecrã no máximo enquanto o QR está visível; restaura o valor anterior ao sair. */
@Composable
private fun KeepBrightnessMax() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        val previous = window?.attributes?.screenBrightness
        window?.let { w -> w.attributes = w.attributes.also { it.screenBrightness = 1f } }
        onDispose {
            window?.let { w ->
                w.attributes = w.attributes.also {
                    it.screenBrightness = previous ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Bloco cinzento com pulsação suave, usado no estado "a carregar". */
@Composable
private fun SkeletonBlock(modifier: Modifier, shape: Shape = GesKitShapes.Card) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(modifier.alpha(pulse).background(IsptecSurface2, shape))
}
