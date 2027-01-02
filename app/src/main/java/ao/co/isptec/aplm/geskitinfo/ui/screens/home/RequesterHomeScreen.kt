package ao.co.isptec.aplm.geskitinfo.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

@Composable
fun RequesterHomeScreen(
    onNavigateTab: (NavTab) -> Unit,
    onOpenNotifications: () -> Unit,
    onScanCode: () -> Unit,
    onOpenHelpRequests: () -> Unit,
    onReturn: (orderId: String) -> Unit,
    onTransfer: (orderId: String) -> Unit,
    onOpenOrder: (orderId: String) -> Unit,
    vm: HomeViewModel = viewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose {}
    }
    val hero = s.hero
    val list = if (s.pending.isNotEmpty()) s.pending.take(3) else s.recent

    Box(Modifier.fillMaxSize().background(IsptecCanvas)) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = Dimens.BottomPaddingWithNav),
        ) {
            item {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${greeting()}, ${s.firstName}", style = GesKitText.Title, color = IsptecTextPrimary)
                        Text(s.department, style = GesKitText.Caption, color = IsptecTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    BellButton(s.unread, onOpenNotifications)
                }
            }
            item { Spacer(Modifier.height(8.dp)); ConnectionChip(s.connection) }
            if (s.connection == ConnectionMode.OFFLINE) {
                item {
                    Spacer(Modifier.height(16.dp))
                    InlineNotice(NoticeVariant.INFO, "Sem ligação ao servidor. Pode repassar por WiFi Direct.")
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                if (hero != null) HeroCard(hero, onScanCode, { onReturn(hero.id) }, { onTransfer(hero.id) })
                else EmptyHero(onScanCode)
            }
            item { Spacer(Modifier.height(12.dp)); HelpRequestsRow(onOpenHelpRequests) }
            item {
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(
                        if (s.pending.isNotEmpty()) "Pedidos pendentes (${s.pending.size})" else "Últimos pedidos",
                        style = GesKitText.Section, color = IsptecTextPrimary,
                    )
                    GesKitTextButton("Ver todos", { onNavigateTab(NavTab.PEDIDOS) })
                }
            }
            items(list, key = { it.id }) { order ->
                OrderSummaryCard(order, { onOpenOrder(order.id) }, Modifier.padding(top = 8.dp))
            }
        }
        FloatingNavBar(NavTab.INICIO, onNavigateTab, Modifier.align(Alignment.BottomCenter), tabs = NavTab.forRole(ProfileRole.SOLICITANTE))
    }
}

private fun greeting(): String = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
    in 0..11 -> "Bom dia"
    in 12..18 -> "Boa tarde"
    else -> "Boa noite"
}

@Composable
private fun BellButton(unread: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(GesKitShapes.IconButton).background(IsptecSurface)
            .clickable(onClickLabel = "Abrir notificações", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Notifications, "Notificações", Modifier.size(22.dp), tint = IsptecTextPrimary)
        if (unread > 0) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 11.dp, end = 12.dp).size(8.dp).background(IsptecError, CircleShape))
        }
    }
}

@Composable
private fun HeroCard(order: Order, onScan: () -> Unit, onReturn: () -> Unit, onTransfer: () -> Unit) {
    val overdue = order.delivery == DeliveryStatus.ATRASADA
    val white70 = Color.White.copy(alpha = 0.7f)
    Column(Modifier.fillMaxWidth().background(IsptecPrimary, GesKitShapes.HeroCard).padding(20.dp)) {
        Text("Equipamentos consigo", style = GesKitText.Caption, color = white70)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${order.equipment.size}", style = GesKitText.HeroNumber, color = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("equipamentos", style = GesKitText.Body, color = white70, modifier = Modifier.padding(bottom = 8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Schedule, null, Modifier.size(16.dp), tint = if (overdue) IsptecErrorTint else Color.White.copy(alpha = 0.8f))
                Spacer(Modifier.width(6.dp))
                Text(
                    order.dueLabel, style = GesKitText.BodySmallTabular,
                    color = if (overdue) IsptecErrorTint else Color.White,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (overdue) LateChip() else OrderStatusChip(order.status)
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroAction(Icons.Outlined.QrCodeScanner, "Ler código", IsptecAccent, onScan, Modifier.weight(1f))
            HeroAction(Icons.Outlined.Undo, "Devolver", Color.White, onReturn, Modifier.weight(1f))
            HeroAction(Icons.Outlined.Repeat, "Repassar", Color.White, onTransfer, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroAction(icon: ImageVector, label: String, container: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clickable(role = Role.Button, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(56.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(24.dp), tint = IsptecPrimary)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = GesKitText.Caption, color = Color.White)
    }
}

@Composable
private fun EmptyHero(onScan: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 200.dp)
            .background(IsptecSurface, GesKitShapes.HeroCard)
            .border(1.dp, IsptecLine, GesKitShapes.HeroCard)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Box(Modifier.size(48.dp).background(IsptecSuccessTint, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Check, null, Modifier.size(24.dp), tint = IsptecSuccess)
            }
            Spacer(Modifier.height(12.dp))
            Text("Não tem equipamentos por devolver.", style = GesKitText.Item, color = IsptecTextPrimary)
            Spacer(Modifier.height(4.dp))
            Text("Quando levantar um pedido, aparece aqui.", style = GesKitText.BodySmall, color = IsptecTextSecondary)
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.clickable(role = Role.Button, onClick = onScan), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(56.dp).background(IsptecPrimary, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.QrCodeScanner, null, Modifier.size(24.dp), tint = Color.White)
            }
            Spacer(Modifier.height(6.dp))
            Text("Ler código", style = GesKitText.Caption, color = IsptecTextPrimary)
        }
    }
}

/** Entrada do Ajudador: pedidos de ajuda que outros colegas lhe enviaram. */
@Composable
private fun HelpRequestsRow(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(GesKitShapes.Card).background(IsptecSurface)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Group, null, Modifier.size(22.dp), tint = IsptecTextPrimary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.help_requests_title), style = GesKitText.Item, color = IsptecTextPrimary)
            Text(stringResource(R.string.help_requests_subtitle), style = GesKitText.Caption, color = IsptecTextSecondary)
        }
        Icon(Icons.Outlined.ChevronRight, null, Modifier.size(22.dp), tint = IsptecTextSecondary)
    }
}

@Composable
private fun OrderSummaryCard(order: Order, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TalaoCard(statusBarColor(order.status, order.delivery), modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(order.code, style = GesKitText.Code, color = IsptecTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (order.delivery == DeliveryStatus.ATRASADA && order.status == OrderStatus.PENDENTE) LateChip()
                OrderStatusChip(order.status)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            EquipmentThumb(order.equipment.first().type)
            Spacer(Modifier.width(10.dp))
            Text(
                order.summary, style = GesKitText.Item.copy(fontSize = 15.sp, lineHeight = 20.sp),
                color = IsptecTextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.LocationOn, null, Modifier.size(15.dp), tint = IsptecTextSecondary)
            Spacer(Modifier.width(6.dp))
            Text(order.location, style = GesKitText.BodySmall, color = IsptecTextSecondary)
        }
    }
}