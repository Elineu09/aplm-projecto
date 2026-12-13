package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E08: Código do pedido (rota order_code/{orderId}). O técnico mostra o QR ao solicitante.
 * ---------------------------------------------------------------------------------------- */

/** Dados que o zip ainda não modela: departamento do solicitante. */
private object OrderCodeMock {
    const val REQUESTER_DEPARTMENT = "Engenharias e Tecnologias"
}

private val CodeLarge = GesKitText.Code.copy(fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = 2.sp)

data class OrderCodeUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val error: Boolean = false,
)

class OrderCodeViewModel(orders: OrderRepository = MockRepository) : ViewModel() {

    private val orderId = MutableStateFlow<String?>(null)
    private val loading = MutableStateFlow(true)
    private var job: Job? = null

    /** Simula a geração do código (350 ms) para mostrar o estado "A gerar código…". */
    fun load(id: String, force: Boolean = false) {
        if (!force && orderId.value == id) return
        orderId.value = id
        loading.value = true
        job?.cancel()
        job = viewModelScope.launch {
            delay(350)
            loading.value = false
        }
    }

    fun retry() { orderId.value?.let { load(it, force = true) } }

    val state: StateFlow<OrderCodeUiState> = combine(orders.orders, orderId, loading) { all, id, isLoading ->
        val order = all.firstOrNull { it.id == id }
        OrderCodeUiState(
            loading = isLoading || id == null,
            order = order,
            error = !isLoading && id != null && order == null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderCodeUiState())
}

@Composable
fun OrderCodeScreen(
    orderId: String,
    onBackToEdit: () -> Unit,
    onPickedUp: () -> Unit,
    onCancelled: () -> Unit,
    vm: OrderCodeViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()
    var showCancel by remember { mutableStateOf(false) }

    LaunchedEffect(orderId) { vm.load(orderId) }
    KeepBrightnessMax()

    val order = s.order
    val ready = !s.loading && !s.error

    Column(Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding()) {
        InternalHeader(title = "Pedido registado", onBack = onBackToEdit)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (s.error) {
                InlineNotice(
                    NoticeVariant.ERROR, "Não foi possível gerar o código.",
                    actionLabel = "Tentar de novo", onAction = vm::retry,
                )
            }

            // Talão grande: a perfuração (68%) cai na margem branca inferior do QR
            TalaoCard(
                barColor = IsptecAccent,
                modifier = Modifier.fillMaxWidth(),
                notchFraction = 0.68f,
                perforated = true,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            ) {
                Text("Para ${order?.requesterName.orEmpty()}", style = GesKitText.Item, color = IsptecTextPrimary)
                Text(OrderCodeMock.REQUESTER_DEPARTMENT, style = GesKitText.BodySmall, color = IsptecTextSecondary)
                Spacer(Modifier.height(12.dp))

                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (s.loading) {
                        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                            SkeletonBlock(Modifier.fillMaxSize(), GesKitShapes.Image)
                            Text("A gerar código…", style = GesKitText.BodySmall, color = IsptecTextSecondary)
                        }
                    } else {
                        QRCodeCanvas(
                            value = order?.code ?: "PED-0000",
                            modifier = Modifier
                                .alpha(if (s.error) 0.3f else 1f)
                                .clickable(enabled = ready, onClickLabel = "Simular leitura do solicitante", role = Role.Button, onClick = onPickedUp),
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(order?.code.orEmpty(), style = CodeLarge, color = IsptecTextPrimary)
                    Spacer(Modifier.height(4.dp))
                    val n = order?.equipment?.size ?: 0
                    Text(if (n == 1) "1 equipamento" else "$n equipamentos", style = GesKitText.BodySmall, color = IsptecTextSecondary)
                }
            }

            InlineNotice(NoticeVariant.INFO, "Peça ao solicitante para tocar em Ler código de pedido.")
        }

        // Rodapé fixo
        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PrimaryButton("Levantar em meu nome", onPickedUp, enabled = ready)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GesKitTextButton("Adicionar equipamentos", onBackToEdit, Modifier.weight(1f))
                    GesKitTextButton("Cancelar pedido", { showCancel = true }, Modifier.weight(1f), destructive = true)
                }
            }
        }
    }

    // BS5
    if (showCancel) {
        ConfirmActionSheet(
            title = "Cancelar este pedido?", message = "A lista de equipamentos será descartada.",
            confirmLabel = "Cancelar pedido", dismissLabel = "Continuar a editar",
            onConfirm = { showCancel = false; onCancelled() },
            onDismiss = { showCancel = false },
        )
    }
}

/* ------------------------------ QR Code (sem bibliotecas) ------------------------------ */

/**
 * QR Code com margem branca e módulos #141414.
 * Com size = 200.dp e margin = 16.dp cada módulo mede exactamente 8.dp (168 / 21).
 */
@Composable
fun QRCodeCanvas(value: String, modifier: Modifier = Modifier, size: Dp = 200.dp, margin: Dp = 16.dp) {
    val modules = remember(value) { QrV1.encode(value) }
    Canvas(modifier.size(size)) {
        drawRect(Color.White)
        val m = margin.toPx()
        val cell = (this.size.width - 2 * m) / modules.size
        for (y in modules.indices) {
            for (x in modules.indices) {
                if (modules[y][x]) {
                    drawRect(IsptecPrimary, Offset(m + x * cell, m + y * cell), Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
}

/**
 * Gerador de QR Code real: versão 1 (21x21), correcção de erros L, máscara 0, modo byte.
 * Suporta até 17 bytes (ex.: "PED-0137"). Algoritmo validado com um leitor de QR.
 */
private object QrV1 {
    private const val SIZE = 21
    private const val DATA_CODEWORDS = 19
    private const val ECC_CODEWORDS = 7

    private fun gfMul(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun rsDivisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        repeat(degree) {
            for (j in 0 until degree) {
                result[j] = gfMul(result[j], root)
                if (j + 1 < degree) result[j] = result[j] xor result[j + 1]
            }
            root = gfMul(root, 2)
        }
        return result
    }

    private fun rsRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in result.indices) result[i] = result[i] xor gfMul(divisor[i], factor)
        }
        return result
    }

    /** Devolve a matriz de módulos [linha][coluna]; true = módulo escuro. */
    fun encode(text: String): Array<BooleanArray> {
        val raw = text.toByteArray(Charsets.UTF_8)
        require(raw.size <= 17) { "QR versão 1 suporta no máximo 17 bytes" }

        // 1. bits de dados: modo byte (0100), contagem (8 bits), dados, terminador e preenchimento
        val bits = ArrayList<Int>()
        fun put(v: Int, n: Int) { for (i in n - 1 downTo 0) bits.add((v ushr i) and 1) }
        put(0b0100, 4)
        put(raw.size, 8)
        for (b in raw) put(b.toInt() and 0xFF, 8)
        val cap = DATA_CODEWORDS * 8
        put(0, minOf(4, cap - bits.size))
        while (bits.size % 8 != 0) bits.add(0)
        var pad = 0xEC
        while (bits.size < cap) { put(pad, 8); pad = pad xor 0xEC xor 0x11 }
        val data = IntArray(DATA_CODEWORDS) { i ->
            var v = 0
            for (k in 0 until 8) v = (v shl 1) or bits[i * 8 + k]
            v
        }

        // 2. correcção de erros Reed-Solomon
        val all = data + rsRemainder(data, rsDivisor(ECC_CODEWORDS))

        // 3. padrões de função
        val modules = Array(SIZE) { BooleanArray(SIZE) }
        val isFunc = Array(SIZE) { BooleanArray(SIZE) }
        fun setF(x: Int, y: Int, dark: Boolean) { modules[y][x] = dark; isFunc[y][x] = true }
        for (i in 0 until SIZE) { setF(6, i, i % 2 == 0); setF(i, 6, i % 2 == 0) }
        fun finder(cx: Int, cy: Int) {
            for (dy in -4..4) for (dx in -4..4) {
                val x = cx + dx
                val y = cy + dy
                if (x in 0 until SIZE && y in 0 until SIZE) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    setF(x, y, dist != 2 && dist != 4)
                }
            }
        }
        finder(3, 3); finder(SIZE - 4, 3); finder(3, SIZE - 4)
        fun formatBits() {
            val d = 1 shl 3 // correcção L (01) + máscara 0 (000)
            var rem = d
            repeat(10) { rem = (rem shl 1) xor ((rem ushr 9) * 0x537) }
            val f = ((d shl 10) or rem) xor 0x5412
            fun b(i: Int) = ((f ushr i) and 1) != 0
            for (i in 0..5) setF(8, i, b(i))
            setF(8, 7, b(6)); setF(8, 8, b(7)); setF(7, 8, b(8))
            for (i in 9..14) setF(14 - i, 8, b(i))
            for (i in 0..7) setF(SIZE - 1 - i, 8, b(i))
            for (i in 8..14) setF(8, SIZE - 15 + i, b(i))
            setF(8, SIZE - 8, true)
        }
        formatBits()

        // 4. colocar os bits em zigue-zague
        val total = all.size * 8
        var k = 0
        var right = SIZE - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until SIZE) {
                for (j in 0..1) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) SIZE - 1 - vert else vert
                    if (!isFunc[y][x] && k < total) {
                        modules[y][x] = ((all[k ushr 3] ushr (7 - (k and 7))) and 1) != 0
                        k++
                    }
                }
            }
            right -= 2
        }

        // 5. máscara 0: inverte módulos de dados onde (x + y) é par
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            if (!isFunc[y][x] && (x + y) % 2 == 0) modules[y][x] = !modules[y][x]
        }
        formatBits()
        return modules
    }
}

/* ------------------------------ peças do ecrã ------------------------------ */

/** Sobe o brilho do ecrã ao máximo enquanto o QR está visível e restaura ao sair. */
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