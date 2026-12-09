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


import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

@Composable
fun TalaoCard(
    barColor: Color,
    modifier: Modifier = Modifier,
    notchFraction: Float = 0.5f,
    perforated: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(GesKitShapes.Card)
            .background(IsptecSurface)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .drawWithContent {
                drawContent()
                drawRect(color = barColor, size = Size(Dimens.TalaoBarWidth.toPx(), size.height))
                val y = size.height * notchFraction
                val r = Dimens.TalaoNotchRadius.toPx()
                drawCircle(IsptecCanvas, r, Offset(0f, y))
                drawCircle(IsptecCanvas, r, Offset(size.width, y))
                if (perforated) {
                    drawLine(
                        IsptecLine, Offset(14.dp.toPx(), y), Offset(size.width - 14.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                    )
                }
            }
            .padding(contentPadding),
        content = content,
    )
}