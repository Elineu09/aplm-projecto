package ao.co.isptec.aplm.geskitinfo.ui.screens.profile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

@Composable
fun ProfileScreen(
    onNavigateTab: (NavTab) -> Unit,
    onLoggedOut: () -> Unit,
    vm: ProfileViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()
    val offline = s.connection == ConnectionMode.OFFLINE

    Box(Modifier.fillMaxSize().background(IsptecCanvas)) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = Dimens.BottomPaddingWithNav),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth().height(Dimens.HeaderHeight), contentAlignment = Alignment.CenterStart) {
                    Text("Perfil", style = GesKitText.Title, color = IsptecTextPrimary)
                }
            }
            s.info?.let { msg ->
                item { InlineNotice(NoticeVariant.INFO, msg, actionLabel = "Fechar", onAction = vm::dismissInfo) }
            }
            s.user?.let { user -> item { AccountCard(user) } }

            item {
                SettingsGroup("Lembretes") {
                    ToggleRow("Lembretes no ISPTEC", "Avisa quando estiver na instituição com pedido pendente",
                        s.settings.remindersInOffice, vm::setRemindersInOffice)
                    HorizontalDivider(color = IsptecLine)
                    ToggleRow("Avisos de atraso", "Continua a avisar fora do ISPTEC",
                        s.settings.overdueAlerts, vm::setOverdueAlerts)
                    HorizontalDivider(color = IsptecLine)
                    SettingRow("Localização", "Permitida", IsptecSuccessText, chevron = true) {
                        vm.showInfo("A permissão de localização é gerida nas definições do Android.")
                    }
                }
            }
            item {
                SettingsGroup("Segurança", Icons.Outlined.VerifiedUser) {
                    SettingRow("Chaves do dispositivo", "Ativas", IsptecSuccess)
                    HorizontalDivider(color = IsptecLine)
                    SettingRow(
                        "Comunicação com o servidor",
                        if (offline) "Última verificação 03/12/2026, 09:12" else "Cifrada",
                        IsptecTextSecondary,
                    )
                }
            }
            item {
                SettingsGroup("Conta") {
                    SettingRow("Alterar palavra-passe", chevron = true) {
                        vm.showInfo("Para alterar a palavra-passe institucional, contacte o balcão do DTI.")
                    }
                    HorizontalDivider(color = IsptecLine)
                    SettingRow("Sobre o GesKitInfo", chevron = true) {
                        vm.showInfo("GesKitInfo 1.0 · DTI / ISPTEC")
                    }
                }
            }
            item {
                DestructiveButton(
                    "Terminar sessão", onClick = { vm.logout(); onLoggedOut() },
                    icon = Icons.AutoMirrored.Outlined.Logout,
                )
            }
        }
        FloatingNavBar(NavTab.PERFIL, onNavigateTab, Modifier.align(Alignment.BottomCenter), tabs = NavTab.forRole(s.user?.role))
    }
}

@Composable
private fun AccountCard(user: UserProfile) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 96.dp).background(IsptecSurface, GesKitShapes.Card).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(56.dp).background(IsptecPrimaryTint, GesKitShapes.Card), contentAlignment = Alignment.Center) {
            Text(user.initials, style = GesKitText.Section, color = IsptecTextPrimary)
        }
        Column(Modifier.weight(1f)) {
            Text(user.name, style = GesKitText.Item, color = IsptecTextPrimary)
            Text(user.email, style = GesKitText.BodySmall, color = IsptecTextSecondary)
            Text(user.department, style = GesKitText.Caption, color = IsptecTextSecondary)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.height(24.dp).background(IsptecAccentTint, GesKitShapes.Chip).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (user.role == ProfileRole.TECNICO) "Técnico do DTI" else "Solicitante",
                    style = GesKitText.Caption, color = IsptecTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, icon: ImageVector? = null, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = IsptecTextSecondary); Spacer(Modifier.width(6.dp)) }
            Text(title, style = GesKitText.Caption, color = IsptecTextSecondary)
        }
        Column(
            Modifier.fillMaxWidth().background(IsptecSurface, GesKitShapes.Card).padding(horizontal = 16.dp),
            content = content,
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = GesKitText.Item, color = IsptecTextPrimary)
            Text(subtitle, style = GesKitText.Caption, color = IsptecTextSecondary)
        }
        GesKitSwitch(checked)
    }
}

@Composable
private fun GesKitSwitch(checked: Boolean) {
    val bg by animateColorAsState(if (checked) IsptecPrimary else IsptecLine, label = "switchBg")
    val offset by animateDpAsState(if (checked) 20.dp else 0.dp, label = "switchThumb")
    Box(Modifier.size(48.dp, 28.dp).clip(RoundedCornerShape(14.dp)).background(bg).padding(3.dp)) {
        Box(Modifier.offset(x = offset).size(22.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
private fun SettingRow(
    label: String, value: String? = null, valueColor: Color = IsptecTextSecondary,
    chevron: Boolean = false, onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = GesKitText.Body, color = IsptecTextPrimary, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(
                value, style = GesKitText.BodySmall.copy(fontWeight = FontWeight.Medium), color = valueColor,
                textAlign = TextAlign.End, modifier = Modifier.padding(start = 12.dp),
            )
        }
        if (chevron) {
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = IsptecTextSecondary)
        }
    }
}