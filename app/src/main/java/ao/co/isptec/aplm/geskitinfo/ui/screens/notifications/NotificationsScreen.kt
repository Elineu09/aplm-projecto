package ao.co.isptec.aplm.geskitinfo.ui.screens.notifications

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------------
 * E24: Notificações (rota notifications)
 * Lista de lembretes agrupada por data + pré-visualização da notificação nativa do Android.
 * ---------------------------------------------------------------------------------------- */

enum class NotifGroup(val label: String) { HOJE("Hoje"), ESTA_SEMANA("Esta semana") }

data class NotificationItem(
    val id: String,
    val group: NotifGroup,
    val title: String,
    val body: String,
    val time: String,
    val orderId: String,
    val unread: Boolean,
    val overdue: Boolean = false,
)

/**
 * O zip só tem um contador (unreadNotifications = 2) e o AppStatusRepository não tem escrita,
 * por isso a lista e o estado lida/não lida ficam aqui, em memória.
 */
internal object NotificationsMock {
    /** Pedido para onde vai o botão "Devolver" da pré-visualização Android. */
    const val PREVIEW_ORDER_ID = "ord-137"

    val items = MutableStateFlow(
        listOf(
            NotificationItem(
                "n-1", NotifGroup.HOJE, "Está no ISPTEC com equipamento por devolver",
                "PED-0137, entrega até 10/12/2026, 16:00.", "há 5 min", orderId = "ord-137", unread = true,
            ),
            NotificationItem(
                "n-2", NotifGroup.HOJE, "Pedido atrasado há 2 dias",
                "O DTI foi avisado por email.", "há 2 h", orderId = "ord-129", unread = true, overdue = true,
            ),
            NotificationItem(
                "n-3", NotifGroup.ESTA_SEMANA, "Levantamento confirmado",
                "PED-0137 registado em seu nome por Nelson Cassoma.", "03/12", orderId = "ord-137", unread = false,
            ),
            NotificationItem(
                "n-4", NotifGroup.ESTA_SEMANA, "Repasse concluído",
                "PED-0121 passou para Carlos Quissanga.", "22/11", orderId = "ord-121", unread = false,
            ),
        )
    )

    /** Põe a true para ver o erro "Não foi possível actualizar." (falha uma vez). */
    var failNextLoad = false

    /** Põe a true para ver o estado vazio (ao abrir o ecrã de novo). */
    var simulateEmpty = false

    /** Põe a true para ver a pré-visualização Android na variante "Pedido atrasado". */
    var previewOverdue = false
}

data class NotificationsUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val items: List<NotificationItem> = emptyList(),
    val previewOrder: Order? = null,
    val previewOverdue: Boolean = false,
    val previewDismissed: Boolean = false,
) {
    val showPreview: Boolean get() = !loading && !error && items.isNotEmpty() && !previewDismissed
}

class NotificationsViewModel(
    orders: OrderRepository = MockRepository,
) : ViewModel() {

    private data class Local(
        val loading: Boolean = true,
        val error: Boolean = false,
        val previewDismissed: Boolean = false,
    )

    private val local = MutableStateFlow(Local())

    init { load() }

    fun load() {
        local.update { it.copy(loading = true, error = false) }
        viewModelScope.launch {
            delay(350)
            if (NotificationsMock.failNextLoad) {
                NotificationsMock.failNextLoad = false
                local.update { it.copy(loading = false, error = true) }
            } else {
                local.update { it.copy(loading = false) }
            }
        }
    }

    fun markRead(id: String) =
        NotificationsMock.items.update { list -> list.map { if (it.id == id) it.copy(unread = false) else it } }

    fun markAllRead() =
        NotificationsMock.items.update { list -> list.map { it.copy(unread = false) } }

    fun dismissPreview() = local.update { it.copy(previewDismissed = true) }

    val state: StateFlow<NotificationsUiState> = combine(
        NotificationsMock.items, orders.orders, local,
    ) { items, all, l ->
        NotificationsUiState(
            loading = l.loading,
            error = l.error,
            items = if (NotificationsMock.simulateEmpty) emptyList() else items,
            previewOrder = all.firstOrNull { it.id == NotificationsMock.PREVIEW_ORDER_ID },
            previewOverdue = NotificationsMock.previewOverdue,
            previewDismissed = l.previewDismissed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState())
}

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onOpenOrder: (orderId: String) -> Unit,
    onReturn: (orderId: String) -> Unit,
    vm: NotificationsViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        InternalHeader(
            title = "Notificações",
            onBack = onBack,
            rightAction = { GesKitTextButton("Marcar como lidas", vm::markAllRead) },
        )

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (s.error) {
                item {
                    InlineNotice(
                        NoticeVariant.ERROR, "Não foi possível actualizar.",
                        actionLabel = "Tentar de novo", onAction = vm::load,
                    )
                }
            }

            if (s.loading) {
                items(4) { SkeletonBlock(Modifier.fillMaxWidth().height(80.dp)) }
            } else if (s.items.isEmpty() && !s.error) {
                item {
                    EmptyStateBlock(
                        Icons.Outlined.Notifications, "Sem notificações.",
                        description = "Os lembretes de devolução aparecem aqui.",
                    )
                }
            } else {
                NotifGroup.entries.forEach { group ->
                    val list = s.items.filter { it.group == group }
                    if (list.isNotEmpty()) {
                        item(key = group.name) {
                            Column {
                                Text(group.label, style = GesKitText.Caption, color = IsptecTextSecondary)
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    list.forEach { n ->
                                        NotificationCard(n) {
                                            vm.markRead(n.id)
                                            onOpenOrder(n.orderId)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (s.showPreview) {
                item {
                    AndroidPreview(
                        order = s.previewOrder,
                        overdue = s.previewOverdue,
                        onReturn = { onReturn(NotificationsMock.PREVIEW_ORDER_ID) },
                        onLater = vm::dismissPreview,
                    )
                }
            }
        }
    }
}

/* ------------------------------- componentes privados ------------------------------- */

@Composable
private fun NotificationCard(n: NotificationItem, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 80.dp)
            .clip(GesKitShapes.Card)
            .background(IsptecSurface)
            .drawBehind {
                if (n.overdue) drawRect(IsptecError, size = Size(4.dp.toPx(), size.height))
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            Modifier.padding(top = 8.dp).size(8.dp)
                .background(if (n.unread) IsptecAccent else Color.Transparent, CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(n.title, style = GesKitText.Item, color = IsptecTextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(n.body, style = GesKitText.BodySmall, color = IsptecTextSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Text(n.time, style = GesKitText.CaptionTabular, color = IsptecTextSecondary)
    }
}

@Composable
private fun AndroidPreview(order: Order?, overdue: Boolean, onReturn: () -> Unit, onLater: () -> Unit) {
    val code = order?.code ?: "PED-0137"
    val count = order?.equipment?.size ?: 3
    val title = if (overdue) "Pedido atrasado" else "Tem equipamentos por devolver"
    val body = if (overdue) {
        "Devolva hoje os $count equipamentos de $code."
    } else {
        "$code deve ser devolvido até ${order?.dueDate ?: "10/12/2026"}, ${order?.dueTime ?: "16:00"}. " +
                "O Balcão do DTI fica na Reitoria."
    }

    Column {
        Text("Pré-visualização · Notificação Android", style = GesKitText.Caption, color = IsptecTextSecondary)
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth()
                .background(IsptecSurface, RoundedCornerShape16)
                .border(1.dp, IsptecLine, RoundedCornerShape16)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Laptop, null, Modifier.size(15.dp), tint = IsptecTextSecondary)
                Spacer(Modifier.width(6.dp))
                Text("GesKitInfo · agora", style = GesKitText.Caption, color = IsptecTextSecondary)
            }
            Text(title, style = GesKitText.Item, color = IsptecTextPrimary)
            Text(body, style = GesKitText.BodySmall, color = IsptecTextSecondary)
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PreviewAction("Devolver", IsptecTextPrimary, onReturn)
                PreviewAction("Mais tarde", IsptecTextSecondary, onLater)
            }
        }
    }
}

private val RoundedCornerShape16 = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)

@Composable
private fun PreviewAction(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = Dimens.MinTouchTarget).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(label, style = GesKitText.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}

/** Bloco cinzento com pulsação suave, usado no estado "a carregar". */
@Composable
private fun SkeletonBlock(modifier: Modifier, shape: Shape = GesKitShapes.Card) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(modifier.alpha(pulse).background(IsptecSurface2, shape))
}

