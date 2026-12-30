package ao.co.isptec.aplm.geskitinfo.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.delay

/* ------------------------------------------------------------------------------------------
 * E01: Arranque (rota splash)
 * ---------------------------------------------------------------------------------------- */

internal object SplashMock {
    /** Põe a true para simular a falha de ligação ao servidor (vai para o login com aviso, ao fim de 1000 ms). */
    var simulateServerError = false
}

@Composable
fun SplashScreen(
    hasSession: Boolean,
    onHome: () -> Unit,
    onOnboarding: () -> Unit,
    onLogin: (banner: String?) -> Unit,
) {
    LightIconsOnSystemBars()

    var done by remember { mutableStateOf(false) }
    // 1.ª utilização: introdução. Se já a concluiu, vai direto ao login.
    val next = {
        if (hasSession) onHome() else if (OnboardingMock.completed) onLogin(null) else onOnboarding()
    }

    LaunchedEffect(Unit) {
        if (SplashMock.simulateServerError) {
            delay(1000)
            if (!done) { done = true; onLogin("Sem ligação ao servidor") }
        } else {
            delay(1200)
            if (!done) { done = true; next() }
        }
    }

    Column(
        Modifier.fillMaxSize().background(IsptecPrimary)
            .clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClickLabel = "Continuar", role = Role.Button,
            ) { if (!done) { done = true; next() } }
            .statusBarsPadding().navigationBarsPadding(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(40.dp).background(IsptecAccent, GesKitShapes.Image), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Laptop, null, Modifier.size(22.dp), tint = IsptecPrimary)
            }
            Text("GesKitInfo", style = GesKitText.Title, color = Color.White)
        }

        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp), horizontalAlignment = Alignment.Start) {
            Text(
                "Empréstimo de equipamentos do DTI",
                style = GesKitText.Body, color = Color.White.copy(alpha = 0.80f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Instituto Superior Politécnico de Tecnologias e Ciências",
                style = GesKitText.Caption, color = Color.White.copy(alpha = 0.60f),
            )
        }
    }
}

/** Ícones brancos nas barras do sistema neste ecrã escuro; restaura o valor anterior ao sair. */
@Composable
private fun LightIconsOnSystemBars() {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (controller != null && prevStatus != null) controller.isAppearanceLightStatusBars = prevStatus
            if (controller != null && prevNav != null) controller.isAppearanceLightNavigationBars = prevNav
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

