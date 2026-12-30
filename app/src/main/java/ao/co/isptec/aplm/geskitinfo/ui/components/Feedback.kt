package ao.co.isptec.aplm.geskitinfo.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

enum class NoticeVariant { INFO, WARNING, ERROR, SUCCESS }

private class NoticeStyle(val bg: Color, val fg: Color, val tint: Color, val icon: ImageVector)

@Composable
fun InlineNotice(
    variant: NoticeVariant, message: String, modifier: Modifier = Modifier,
    actionLabel: String? = null, onAction: (() -> Unit)? = null,
) {
    val st = when (variant) {
        NoticeVariant.INFO -> NoticeStyle(IsptecInfoTint, IsptecTextPrimary, IsptecInfo, Icons.Outlined.Info)
        NoticeVariant.WARNING -> NoticeStyle(IsptecWarningTint, IsptecWarningText, IsptecWarning, Icons.Outlined.Warning)
        NoticeVariant.ERROR -> NoticeStyle(IsptecErrorTint, IsptecError, IsptecError, Icons.Outlined.Warning)
        NoticeVariant.SUCCESS -> NoticeStyle(IsptecSuccessTint, IsptecSuccessText, IsptecSuccess, Icons.Outlined.Check)
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .background(st.bg, GesKitShapes.Card)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Icon(st.icon, null, Modifier.size(20.dp), tint = st.tint)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(message, style = GesKitText.BodySmall, color = st.fg)
            if (actionLabel != null && onAction != null) {
                Text(
                    actionLabel,
                    style = GesKitText.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = st.fg,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onAction).padding(top = 8.dp, bottom = 4.dp),
                )
            }
        }
    }
}

/** Bloco cinzento com pulsação suave, para o estado "a carregar". */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, shape: Shape = GesKitShapes.Card) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(modifier.alpha(pulse).background(IsptecSurface2, shape))
}

@Composable
fun EmptyStateBlock(
    icon: ImageVector, title: String, modifier: Modifier = Modifier,
    description: String? = null, action: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().padding(vertical = 24.dp)) {
        Icon(icon, null, Modifier.size(32.dp), tint = IsptecTextDisabled)
        Spacer(Modifier.height(12.dp))
        Text(title, style = GesKitText.Item, color = IsptecTextPrimary)
        if (description != null) {
            Spacer(Modifier.height(4.dp))
            Text(description, style = GesKitText.BodySmall, color = IsptecTextSecondary)
        }
        if (action != null) { Spacer(Modifier.height(16.dp)); action() }
    }
}