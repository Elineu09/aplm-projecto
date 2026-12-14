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
fun InternalHeader(
    title: String, onBack: () -> Unit, modifier: Modifier = Modifier,
    rightAction: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().height(Dimens.HeaderHeight).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(Dimens.MinTouchTarget)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Voltar", tint = IsptecTextPrimary)
        }
        Spacer(Modifier.width(4.dp))
        Text(title, style = GesKitText.Item, color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        rightAction?.invoke()
    }
}

@Composable
fun BrandHeader(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().height(Dimens.HeaderHeight).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(32.dp).background(IsptecAccent, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Laptop, null, Modifier.size(18.dp), tint = IsptecPrimary)
        }
        Text("GesKitInfo", style = GesKitText.Item, color = IsptecTextPrimary)
    }
}

enum class NavTab(val label: String, val icon: ImageVector) {
    INICIO("Início", Icons.Outlined.Home),
    PEDIDOS("Pedidos", Icons.Outlined.Assignment),
    LOCAIS("Locais", Icons.Outlined.LocationOn),
    PERFIL("Perfil", Icons.Outlined.Person);

    companion object {
        fun forRole(role: ProfileRole?): List<NavTab> = if (role == ProfileRole.TECNICO) NavTab.entries.toList() else NavTab.entries.filter { it != LOCAIS }
    }
}

@Composable
fun FloatingNavBar(activeTab: NavTab, onSelect: (NavTab) -> Unit, modifier: Modifier = Modifier, tabs: List<NavTab> = NavTab.entries,) {
    Row(
        modifier.navigationBarsPadding()
            .padding(horizontal = 12.dp).padding(bottom = 16.dp)
            .fillMaxWidth().height(Dimens.FloatingNavHeight)
            .shadow(8.dp, GesKitShapes.FloatingNav, ambientColor = ShadowColorNav, spotColor = ShadowColorNav)
            .background(IsptecSurface, GesKitShapes.FloatingNav),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val active = tab == activeTab   
            Column(
                Modifier.size(72.dp, 52.dp).clip(RoundedCornerShape(26.dp))
                    .background(if (active) IsptecPrimary else Color.Transparent)
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(tab.icon, null, Modifier.size(22.dp), tint = if (active) Color.White else IsptecTextSecondary)
                Spacer(Modifier.height(2.dp))
                Text(tab.label, style = GesKitText.Caption, color = if (active) Color.White else IsptecTextSecondary)
            }
        }
    }
}