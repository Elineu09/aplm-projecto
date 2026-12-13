package ao.co.isptec.aplm.geskitinfo.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ao.co.isptec.aplm.geskitinfo.ui.components.GesKitTextButton
import ao.co.isptec.aplm.geskitinfo.ui.components.PrimaryButton
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

/* ------------------------------------------------------------------------------------------
 * E02: Introdução em 3 passos (rota onboarding)
 * ---------------------------------------------------------------------------------------- */

/** O MockRepository ainda não guarda este estado, por isso fica aqui, em memória. */
internal object OnboardingMock {
    var completed = false
}

private class OnboardingStep(
    val title: String,
    val body: String,
    val cta: String,
    val drawableName: String,       // R.drawable.<nome>, se existir no projecto
    val imageDescription: String,
    val fallbackIcon: ImageVector,  // usado enquanto a imagem não existir
)

private val Steps = listOf(
    OnboardingStep(
        "Peça no balcão do DTI",
        "O técnico regista os equipamentos e gera o código do seu pedido.",
        "Seguinte", "img_laptop",
        "Portátil fechado com carregador enrolado sobre superfície cinzenta", Icons.Outlined.Laptop,
    ),
    OnboardingStep(
        "Levante com o código",
        "Leia o QR do pedido, confira a lista e confirme. A responsabilidade fica registada em seu nome.",
        "Seguinte", "img_projector",
        "Projector com comando ao lado sobre superfície cinzenta", Icons.Outlined.Videocam,
    ),
    OnboardingStep(
        "Devolva no prazo",
        "A app avisa quando estiver no ISPTEC com equipamento por devolver. Se não puder vir, peça ajuda a um colega.",
        "Começar", "img_accessories_kit",
        "Caixa de adaptadores e cabos organizados sobre superfície cinzenta", Icons.Outlined.Cable,
    ),
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val current = Steps[step]
    val finish = { OnboardingMock.completed = true; onFinished() }

    Column(Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(Dimens.HeaderHeight).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GesKitTextButton("Saltar", finish)
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                StepImage(current.drawableName, current.imageDescription, current.fallbackIcon)
                Spacer(Modifier.height(24.dp))
                Text(current.title, style = GesKitText.Title, color = IsptecTextPrimary, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(
                    current.body, style = GesKitText.Body, color = IsptecTextSecondary,
                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
                )
                // Cada traço tem 24 dp de altura útil (alvo táctil); compensa-se no espaçamento.
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Steps.indices.forEach { i ->
                        Box(
                            Modifier.size(width = 24.dp, height = 24.dp)
                                .clickable(onClickLabel = "Passo ${i + 1} de ${Steps.size}", role = Role.Tab) { step = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(width = 24.dp, height = 4.dp)
                                    .background(if (i == step) IsptecAccent else IsptecLine, RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                }
            }

            PrimaryButton(
                text = current.cta,
                onClick = { if (step < Steps.lastIndex) step += 1 else finish() },
            )
        }
    }
}

/**
 * Usa R.drawable.<drawableName> se existir; caso contrário mostra o cinzento #EAEAE6 com um ícone.
 * Assim basta colar as imagens em res/drawable (img_laptop, img_projector, img_accessories_kit).
 */
@Composable
private fun StepImage(drawableName: String, description: String, fallback: ImageVector) {
    val context = LocalContext.current
    val resId = remember(drawableName) {
        context.resources.getIdentifier(drawableName, "drawable", context.packageName)
    }
    Box(
        Modifier.fillMaxWidth().height(280.dp).clip(GesKitShapes.Card).background(IsptecSurface2),
        contentAlignment = Alignment.Center,
    ) {
        if (resId != 0) {
            Image(painterResource(resId), description, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(fallback, description, Modifier.size(64.dp), tint = IsptecTextDisabled)
        }
    }
}

