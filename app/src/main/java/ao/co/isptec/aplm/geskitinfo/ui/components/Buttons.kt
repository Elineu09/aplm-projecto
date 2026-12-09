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

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().height(Dimens.ButtonHeight),
        shape = GesKitShapes.Button,
        colors = ButtonDefaults.buttonColors(
            containerColor = IsptecPrimary, contentColor = Color.White,
            disabledContainerColor = IsptecSurface2, disabledContentColor = IsptecTextDisabled,
        ),
    ) { Text(text, style = GesKitText.Button) }
}

@Composable
fun SecondaryButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, leading: (@Composable () -> Unit)? = null,
) {
    OutlinedButton(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().height(Dimens.ButtonHeight),
        shape = GesKitShapes.Button,
        border = BorderStroke(1.5.dp, if (enabled) IsptecPrimary else IsptecLine),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = IsptecSurface, contentColor = IsptecPrimary,
            disabledContainerColor = IsptecSurface, disabledContentColor = IsptecTextDisabled,
        ),
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(8.dp)) }
        Text(text, style = GesKitText.Button)
    }
}

@Composable
fun DestructiveButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(Dimens.ButtonHeight),
        shape = GesKitShapes.Button,
        border = BorderStroke(1.5.dp, IsptecError),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = IsptecSurface, contentColor = IsptecError),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = GesKitText.Button)
    }
}

@Composable
fun GesKitTextButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    destructive: Boolean = false, enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick, enabled = enabled,
        modifier = modifier.heightIn(min = Dimens.MinTouchTarget),
        shape = GesKitShapes.Button,
        contentPadding = PaddingValues(horizontal = 8.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (destructive) IsptecError else IsptecPrimary,
            disabledContentColor = IsptecTextDisabled,
        ),
    ) { Text(text, style = GesKitText.Button) }
}