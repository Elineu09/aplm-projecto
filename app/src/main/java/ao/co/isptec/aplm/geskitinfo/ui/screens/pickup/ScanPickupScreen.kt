package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E09: Ler código (rota scan_code). Entrada única para levantar um pedido, receber um repasse
 * ou receber de volta de um Ajudador.
 * CodeScanScreen é a base reutilizável (o E16 só muda textos e a função resolve).
 * ---------------------------------------------------------------------------------------- */

sealed interface ScanResult {
    /** [value] é o id do pedido (ORDER) ou o próprio código lido (repasse e devolução do Ajudador). */
    data class Found(val value: String, val type: CodeType = CodeType.ORDER) : ScanResult
    data class Failure(val message: String) : ScanResult
}

@Composable
fun ScanPickupScreen(
    onBack: () -> Unit,
    onOrder: (orderId: String) -> Unit,
    onTransfer: (code: String) -> Unit,
    onHelpReturn: (code: String) -> Unit,
    initialType: CodeType? = null,
    vm: ScanPickupViewModel = viewModel(),
) {
    LaunchedEffect(initialType) { initialType?.let(vm::selectType) }
    val s by vm.state.collectAsStateWithLifecycle()

    CodeScanScreen(
        title = stringResource(R.string.scan_title),
        hint = stringResource(s.type.hint),
        openingText = stringResource(R.string.scan_opening),
        prefix = s.type.prefix,
        placeholder = "0137",
        submitLabel = stringResource(R.string.scan_submit),
        // Só os pedidos vêm do servidor; repasse e ajuda continuam simulados
        simulatedDigits = if (s.type == CodeType.ORDER) null else "0137",
        resolve = { digits -> vm.resolve(s.type.prefix + digits) },
        onFound = { found ->
            when (found.type) {
                CodeType.ORDER -> onOrder(found.value)
                CodeType.TRANSFER -> onTransfer(found.value)
                CodeType.HELP_RETURN -> onHelpReturn(found.value)
            }
        },
        onBack = onBack,
        infoNote = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CodeType.entries.forEach { type ->
                    SelectableChip(stringResource(type.label), type == s.type, { vm.selectType(type) })
                }
            }
        },
    )
}

private val CodeType.label: Int
    get() = when (this) {
        CodeType.ORDER -> R.string.scan_type_order
        CodeType.TRANSFER -> R.string.scan_type_transfer
        CodeType.HELP_RETURN -> R.string.scan_type_help
    }

private val CodeType.hint: Int
    get() = when (this) {
        CodeType.ORDER -> R.string.scan_hint_order
        CodeType.TRANSFER -> R.string.scan_hint_transfer
        CodeType.HELP_RETURN -> R.string.scan_hint_help
    }

/** Ecrã de leitura de código (câmara simulada + entrada manual). */
@Composable
fun CodeScanScreen(
    title: String,
    hint: String,
    openingText: String,
    prefix: String,
    placeholder: String,
    submitLabel: String,
    simulatedDigits: String?,   // null = sem simulação; o leitor de QR entra aqui quando for aprovado
    resolve: suspend (digits: String) -> ScanResult,
    onFound: (ScanResult.Found) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    infoNote: (@Composable () -> Unit)? = null,
    cameraDenied: Boolean = false,
) {
    var digits by remember { mutableStateOf("") }
    var torch by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var focused by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LightIconsOnStatusBar()
    LaunchedEffect(prefix) { error = null }

    fun search(code: String) {
        if (opening) return
        error = null
        opening = true
        scope.launch {
            when (val r = resolve(code)) {
                is ScanResult.Found -> { opening = false; onFound(r) }
                is ScanResult.Failure -> { error = r.message; opening = false }
            }
        }
    }

    Column(
        modifier.fillMaxSize().background(IsptecPrimary).statusBarsPadding().navigationBarsPadding().imePadding(),
    ) {
        DarkHeader(title, onBack) { TorchButton(torch) { torch = !torch } }

        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val message = if (cameraDenied) "Sem permissão de câmara. Abra as definições do Android." else error
            if (message != null) {
                Box(Modifier.fillMaxWidth().background(IsptecSurface, GesKitShapes.Card).padding(14.dp)) {
                    Text(message, style = GesKitText.BodySmall, color = IsptecError)
                }
                Spacer(Modifier.height(16.dp))
            }
            ScanWindow(active = opening, onClick = { simulatedDigits?.let { search(it) } })
            Spacer(Modifier.height(24.dp))
            Text(
                if (opening) openingText else hint,
                style = GesKitText.Body, color = Color.White, textAlign = TextAlign.Center,
            )
        }

        // Cartão inferior (zona do polegar)
        Column(
            Modifier.fillMaxWidth()
                .background(IsptecSurface, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Ou escreva o número", style = GesKitText.Item, color = IsptecTextPrimary)
            infoNote?.invoke()
            Row(
                Modifier.fillMaxWidth().height(56.dp)
                    .border(if (focused) 2.dp else 1.dp, if (focused) IsptecPrimary else IsptecLine, GesKitShapes.Field)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(prefix, style = GesKitText.Code, color = IsptecTextSecondary)
                Box(Modifier.weight(1f)) {
                    if (digits.isEmpty()) Text(placeholder, style = GesKitText.Code, color = IsptecTextDisabled)
                    BasicTextField(
                        value = digits,
                        onValueChange = { v -> digits = v.filter { it.isDigit() }.take(4); error = null },
                        singleLine = true,
                        textStyle = GesKitText.Code.copy(color = IsptecTextPrimary),
                        cursorBrush = SolidColor(IsptecPrimary),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (digits.length >= 4) search(digits) }),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                    )
                }
            }
            PrimaryButton(submitLabel, { search(digits) }, enabled = digits.length >= 4 && !opening)
        }
    }
}

/* ------------------------------ peças do ecrã ------------------------------ */

@Composable
private fun DarkHeader(title: String, onBack: () -> Unit, right: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = "Voltar", role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Voltar", tint = Color.White) }
        Spacer(Modifier.width(4.dp))
        Text(title, style = GesKitText.Item, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        right()
    }
}

/** Lanterna: só alterna o estado visual (desligada: ícone branco; ligada: fundo amarelo e ícone escuro). */
@Composable
private fun TorchButton(on: Boolean, onToggle: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
            .background(if (on) IsptecAccent else Color.Transparent)
            .clickable(onClickLabel = if (on) "Desligar lanterna" else "Ligar lanterna", role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Outlined.FlashlightOn, "Lanterna", Modifier.size(22.dp), tint = if (on) IsptecPrimary else Color.White) }
}

@Composable
private fun ScanWindow(active: Boolean, onClick: () -> Unit) {
    val color = if (active) IsptecSuccess else IsptecAccent
    Box(
        Modifier.size(240.dp).clip(GesKitShapes.Card).background(Color.White.copy(alpha = 0.05f))
            .clickable(onClickLabel = "Simular leitura do QR", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val arm = 28.dp.toPx()
            val sw = 4.dp.toPx()
            val inset = sw / 2
            corner(inset, inset, 1f, 1f, arm, sw, color)
            corner(size.width - inset, inset, -1f, 1f, arm, sw, color)
            corner(inset, size.height - inset, 1f, -1f, arm, sw, color)
            corner(size.width - inset, size.height - inset, -1f, -1f, arm, sw, color)
        }
        Icon(
            Icons.Outlined.QrCodeScanner, null, Modifier.size(40.dp),
            tint = if (active) IsptecSuccess else Color.White.copy(alpha = 0.4f),
        )
    }
}

private fun DrawScope.corner(x: Float, y: Float, sx: Float, sy: Float, arm: Float, strokeWidth: Float, color: Color) {
    val path = Path().apply {
        moveTo(x, y + sy * arm)
        lineTo(x, y)
        lineTo(x + sx * arm, y)
    }
    drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Butt, join = StrokeJoin.Miter))
}

/** Barra de estado com ícones brancos neste ecrã escuro; restaura o valor anterior ao sair. */
@Composable
private fun LightIconsOnStatusBar() {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (controller != null && previous != null) controller.isAppearanceLightStatusBars = previous
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}