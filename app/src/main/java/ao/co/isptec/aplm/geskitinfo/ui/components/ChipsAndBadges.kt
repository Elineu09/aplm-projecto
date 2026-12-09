package ao.co.isptec.aplm.geskitinfo.ui.components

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
import androidx.compose.foundation.selection.selectable

@Composable
private fun ChipBase(label: String, bg: Color, fg: Color, dot: Color? = null, border: Color? = null) {
    Row(
        Modifier.height(24.dp)
            .background(bg, GesKitShapes.Chip)
            .then(if (border != null) Modifier.border(1.dp, border, GesKitShapes.Chip) else Modifier)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) { Box(Modifier.size(6.dp).background(dot, CircleShape)); Spacer(Modifier.width(6.dp)) }
        Text(label, style = GesKitText.Caption, color = fg)
    }
}

@Composable
fun OrderStatusChip(status: OrderStatus) = when (status) {
    OrderStatus.PENDENTE -> ChipBase(status.label, IsptecAccentTint, IsptecWarningChipText, dot = IsptecAccent)
    OrderStatus.DEVOLVIDO -> ChipBase(status.label, IsptecSuccessTint, IsptecSuccessText)
    OrderStatus.REPASSADO -> ChipBase(status.label, IsptecPrimaryTint, IsptecTextPrimary)
    OrderStatus.ARQUIVADO -> ChipBase(status.label, IsptecSurface2, IsptecTextSecondary)
}

@Composable
fun LateChip() = ChipBase("Atrasada", IsptecErrorTint, IsptecError)

@Composable
fun ConnectionChip(mode: ConnectionMode) = when (mode) {
    ConnectionMode.ONLINE -> ChipBase("Online", IsptecSurface, IsptecTextSecondary, dot = IsptecSuccess, border = IsptecLine)
    ConnectionMode.WIFI_DIRECT -> ChipBase("Sem servidor, WiFi Direct activo", IsptecWarningTint, IsptecWarningText, dot = IsptecWarning)
    ConnectionMode.OFFLINE -> ChipBase("Sem ligação", IsptecSurface2, IsptecTextSecondary, dot = IsptecTextDisabled)
}

fun statusBarColor(status: OrderStatus, delivery: DeliveryStatus): Color = when {
    status == OrderStatus.PENDENTE && delivery == DeliveryStatus.ATRASADA -> IsptecError
    status == OrderStatus.PENDENTE -> IsptecAccent
    status == OrderStatus.DEVOLVIDO -> IsptecSuccess
    status == OrderStatus.REPASSADO -> IsptecPrimary
    else -> IsptecTextDisabled
}

@Composable
fun SelectableChip(
    label: String, selected: Boolean, onClick: () -> Unit,
    modifier: Modifier = Modifier, inactiveColor: Color = IsptecSurface,
) {
    Box(
        modifier.height(40.dp)
            .clip(GesKitShapes.Chip)
            .background(if (selected) IsptecPrimary else inactiveColor)
            .then(if (!selected) Modifier.border(1.dp, IsptecLine, GesKitShapes.Chip) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, color = if (selected) Color.White else IsptecTextPrimary,
            style = GesKitText.BodySmallTabular.copy(fontWeight = FontWeight.Medium),
        )
    }
}