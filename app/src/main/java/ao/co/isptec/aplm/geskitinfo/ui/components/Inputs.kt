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

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

@Composable
fun InputField(
    label: String, value: String, onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier, placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text, isPassword: Boolean = false,
    error: String? = null, enabled: Boolean = true, onFocusLost: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val borderColor = when { error != null -> IsptecError; focused -> IsptecPrimary; else -> IsptecLine }
    val borderWidth = if (error != null || focused) 2.dp else 1.dp

    Column(modifier) {
        Text(label, style = GesKitText.LabelField, color = IsptecTextPrimary)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().height(Dimens.FieldHeight)
                .background(if (enabled) IsptecSurface else IsptecSurface2, GesKitShapes.Field)
                .border(borderWidth, borderColor, GesKitShapes.Field)
                .padding(start = 14.dp, end = if (isPassword) 4.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(placeholder, style = GesKitText.Body, color = IsptecTextDisabled)
                BasicTextField(
                    value = value, onValueChange = onValueChange, enabled = enabled, singleLine = true,
                    textStyle = GesKitText.Body.copy(color = IsptecTextPrimary),
                    cursorBrush = SolidColor(IsptecPrimary),
                    keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
                    visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { st ->
                        if (focused && !st.isFocused) onFocusLost?.invoke()
                        focused = st.isFocused
                    },
                )
            }
            if (isPassword) {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (visible) "Ocultar palavra-passe" else "Mostrar palavra-passe",
                        tint = IsptecTextSecondary, modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(error, style = GesKitText.BodySmall, color = IsptecError)
        }
    }
}

@Composable
fun SelectField(
    label: String, value: String?, placeholder: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, isError: Boolean = false,
) {
    val borderColor = when { isError -> IsptecError; value != null -> IsptecPrimary; else -> IsptecLine }
    Column(modifier) {
        Text(label, style = GesKitText.LabelField, color = IsptecTextPrimary)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().height(Dimens.FieldHeight)
                .clip(GesKitShapes.Field).background(IsptecSurface)
                .border(if (isError) 2.dp else 1.dp, borderColor, GesKitShapes.Field)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                value ?: placeholder, style = GesKitText.Body,
                color = if (value != null) IsptecTextPrimary else IsptecTextDisabled,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(20.dp), tint = IsptecTextSecondary)
        }
    }
}

@Composable
fun SearchPill(
    value: String, onValueChange: (String) -> Unit, placeholder: String,
    onFilterClick: () -> Unit, hasActiveFilters: Boolean, modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().height(52.dp)
            .background(IsptecSurface, GesKitShapes.SearchPill)
            .border(if (focused) 2.dp else 1.dp, if (focused) IsptecPrimary else IsptecLine, GesKitShapes.SearchPill)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, Modifier.size(20.dp), tint = IsptecTextSecondary)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = GesKitText.BodySmall, color = IsptecTextDisabled, maxLines = 1)
            BasicTextField(
                value = value, onValueChange = onValueChange, singleLine = true,
                textStyle = GesKitText.BodySmall.copy(color = IsptecTextPrimary),
                cursorBrush = SolidColor(IsptecPrimary),
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            )
        }
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(IsptecPrimary)
                .clickable(onClickLabel = "Filtros e ordenação", role = Role.Button, onClick = onFilterClick),
        ) {
            Icon(Icons.Outlined.Tune, "Filtros", Modifier.size(18.dp).align(Alignment.Center), tint = Color.White)
            if (hasActiveFilters) {
                Box(Modifier.align(Alignment.TopEnd).padding(top = 7.dp, end = 7.dp).size(7.dp).background(IsptecAccent, CircleShape))
            }
        }
    }
}