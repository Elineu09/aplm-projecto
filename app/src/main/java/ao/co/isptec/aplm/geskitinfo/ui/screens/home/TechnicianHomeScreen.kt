package ao.co.isptec.aplm.geskitinfo.ui.screens.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * E06: Início do técnico (rota home_technician)
 * ---------------------------------------------------------------------------------------- */

/** Presets enviados para o ecrã Pedidos (E13) quando se toca numa linha de "Hoje". */
object TechnicianPreset {
    const val PENDING = "pending"
    const val TODAY = "today"
    const val OVERDUE = "overdue"
}

/**
 * Dados do balcão que o zip ainda não modela (não existe estado "à espera de levantamento"
 * nem horas nos pedidos). Ficam aqui, num único sítio, com os valores do E06.
 */
private object DeskMock {
    const val AWAITING_PICKUP = 3
    const val RETURNS_TODAY = 5
    const val OVERDUE = 2
    const val TRANSFER_RECIPIENT = "Carlos Quissanga"

    /** Pedidos do zip que aparecem em "Últimos movimentos", com a hora de cada movimento. */
    val MOVEMENTS = listOf("PED-0137" to "09:42", "PED-0115" to "09:15", "PED-0121" to "08:50")
}

data class MovementRow(val orderId: String, val code: String, val description: String, val time: String)

data class TechnicianHomeUiState(
    val loading: Boolean = true,
    val firstName: String = "",
    val connection: ConnectionMode = ConnectionMode.ONLINE,
    val unread: Int = 0,
    val todayLabel: String = "",
    val location: String = "",
    val awaitingPickup: Int = 0,
    val returnsToday: Int = 0,
    val overdue: Int = 0,
    val movements: List<MovementRow> = emptyList(),
) {
    val isOffline: Boolean get() = connection != ConnectionMode.ONLINE
}

class TechnicianHomeViewModel(
    auth: AuthRepository = MockRepository,
    orders: OrderRepository = MockRepository,
    status: AppStatusRepository = MockRepository,
) : ViewModel() {

    /** Simula a latência do servidor para mostrar o estado "a carregar" (skeleton). */
    private val loading = MutableStateFlow(true)

    init {
        viewModelScope.launch {
            delay(350)
            loading.value = false
        }
    }

    val state: StateFlow<TechnicianHomeUiState> = combine(
        auth.currentUser, status.connection, status.unreadNotifications, orders.orders, loading,
    ) { user, conn, unread, all, isLoading ->
        // "Hoje" = a data do pedido mais recente do mock; o local vem do próprio pedido.
        val latest = all.maxByOrNull { it.registeredKey }
        TechnicianHomeUiState(
            loading = isLoading,
            firstName = user?.firstName.orEmpty(),
            connection = conn,
            unread = unread,
            todayLabel = latest?.let { "Hoje, ${it.registeredDate}" } ?: "Hoje",
            location = latest?.location ?: "Balcão do DTI, Reitoria",
            awaitingPickup = DeskMock.AWAITING_PICKUP,
            returnsToday = DeskMock.RETURNS_TODAY,
            overdue = DeskMock.OVERDUE,
            movements = DeskMock.MOVEMENTS.mapNotNull { (code, time) ->
                all.firstOrNull { it.code == code }?.let { MovementRow(it.id, it.code, movementText(it), time) }
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TechnicianHomeUiState())

    private fun movementText(o: Order): String = when (o.status) {
        OrderStatus.PENDENTE -> "Levantado por ${o.requesterName}"
        OrderStatus.DEVOLVIDO -> "Devolvido por ${o.requesterName}"
        OrderStatus.REPASSADO -> "Repassado a ${DeskMock.TRANSFER_RECIPIENT}"
        OrderStatus.ARQUIVADO -> "Arquivado"
    }
}

@Composable
fun TechnicianHomeScreen(
    onNavigateTab: (NavTab) -> Unit,
    onOpenNotifications: () -> Unit,
    onNewOrder: () -> Unit,
    onReceiveEquipment: () -> Unit,
    onOpenTodayRow: (preset: String) -> Unit,
    onSearch: (query: String) -> Unit,
    onApplyFilters: (OrderSort, DeliveryStatus?) -> Unit,
    onSeeAll: () -> Unit,
    onOpenMovement: (orderId: String) -> Unit,
    vm: TechnicianHomeViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()
    var query by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }

    // Mais de 2 caracteres: segue para Pedidos já filtrado (aguarda 700 ms sem escrita).
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length > 2) {
            delay(700)
            onSearch(q)
            query = ""
        }
    }

    Box(Modifier.fillMaxSize().background(IsptecCanvas)) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = Dimens.BottomPaddingWithNav),
        ) {
            // 1. Cabeçalho
            item {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Olá, ${s.firstName}", style = GesKitText.Title, color = IsptecTextPrimary)
                        Text("Técnico do DTI", style = GesKitText.Caption, color = IsptecTextSecondary)
                    }
                    DeskBellButton(s.unread, onOpenNotifications)
                }
            }
            // 2. Chip de ligação
            item { Spacer(Modifier.height(8.dp)); ConnectionChip(s.connection) }
            // 3. Aviso offline
            if (s.isOffline) {
                item {
                    Spacer(Modifier.height(16.dp))
                    InlineNotice(NoticeVariant.INFO, "Sem ligação ao servidor. Só pode registar pedidos com ligação.")
                }
            }
            // 4. Cartão de destaque
            item {
                Spacer(Modifier.height(20.dp))
                if (s.loading) SkeletonBlock(Modifier.fillMaxWidth().height(176.dp), GesKitShapes.HeroCard)
                else DeskHero(s.todayLabel, s.location, s.isOffline, onNewOrder, onReceiveEquipment)
            }
            // 5. Pesquisa
            item {
                Spacer(Modifier.height(16.dp))
                SearchPill(
                    value = query, onValueChange = { query = it },
                    placeholder = "Procurar pedido ou solicitante",
                    onFilterClick = { showFilters = true }, hasActiveFilters = false,
                )
            }
            // 6. Hoje
            item {
                Spacer(Modifier.height(24.dp))
                Text("Hoje", style = GesKitText.Section, color = IsptecTextPrimary)
                Spacer(Modifier.height(12.dp))
                DeskCard {
                    if (s.loading) {
                        repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp), GesKitShapes.Card) }
                    } else {
                        TodayRow("Pedidos à espera de levantamento", s.awaitingPickup, IsptecTextPrimary) { onOpenTodayRow(TechnicianPreset.PENDING) }
                        RowDivider()
                        TodayRow("Devoluções previstas hoje", s.returnsToday, IsptecTextPrimary) { onOpenTodayRow(TechnicianPreset.TODAY) }
                        RowDivider()
                        TodayRow("Pedidos em atraso", s.overdue, IsptecError) { onOpenTodayRow(TechnicianPreset.OVERDUE) }
                    }
                }
            }
            // 7. Últimos movimentos (título)
            item {
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Últimos movimentos", style = GesKitText.Section, color = IsptecTextPrimary)
                    GesKitTextButton("Ver todos", onSeeAll)
                }
            }
            // 8. Últimos movimentos (lista)
            item {
                Spacer(Modifier.height(8.dp))
                DeskCard {
                    when {
                        s.loading -> repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp), GesKitShapes.Card) }
                        s.movements.isEmpty() -> Box(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp), Alignment.CenterStart) {
                            Text("Sem movimentos hoje.", style = GesKitText.BodySmall, color = IsptecTextSecondary)
                        }
                        else -> s.movements.forEachIndexed { i, m ->
                            if (i > 0) RowDivider()
                            MovementItem(m) { onOpenMovement(m.orderId) }
                        }
                    }
                }
            }
        }
        FloatingNavBar(NavTab.INICIO, onNavigateTab, Modifier.align(Alignment.BottomCenter))
    }

    if (showFilters) {
        OrderFiltersSheet(
            sort = OrderSort.RECENTES, delivery = null,
            onApply = { sort, delivery -> showFilters = false; onApplyFilters(sort, delivery) },
            onDismiss = { showFilters = false },
        )
    }
}

/* ------------------------------ peças do ecrã ------------------------------ */

@Composable
private fun DeskBellButton(unread: Int, onClick: () -> Unit) {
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
private fun DeskHero(
    todayLabel: String, location: String, offline: Boolean,
    onNewOrder: () -> Unit, onReceive: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 176.dp)
            .background(IsptecPrimary, GesKitShapes.HeroCard).padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(todayLabel, style = GesKitText.CaptionTabular, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.LocationOn, null, Modifier.size(16.dp), tint = Color.White)
                Text(location, style = GesKitText.Item, color = Color.White)
            }
        }
        Column {
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroPill(
                    label = "Novo pedido", icon = Icons.Outlined.Add, iconSize = 18.dp,
                    textStyle = GesKitText.Button.copy(fontSize = 14.sp, lineHeight = 18.sp),
                    primary = true, enabled = !offline, onClick = onNewOrder, modifier = Modifier.weight(1f),
                )
                HeroPill(
                    label = "Receber equipamento", icon = Icons.Outlined.QrCodeScanner, iconSize = 17.dp,
                    textStyle = GesKitText.Button.copy(fontSize = 13.sp, lineHeight = 15.sp),
                    primary = false, enabled = !offline, onClick = onReceive, modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroPill(
    label: String, icon: ImageVector, iconSize: Dp, textStyle: TextStyle,
    primary: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = GesKitShapes.SearchPill // RoundedCornerShape(26.dp)

    val background = when {
        primary && !enabled -> Color.White.copy(alpha = 0.4f)
        primary && pressed -> Color(0xFFD9A300)
        primary -> IsptecAccent
        pressed && enabled -> Color.White.copy(alpha = 0.10f)
        else -> Color.Transparent
    }
    val content = when {
        primary -> IsptecPrimary
        enabled -> Color.White
        else -> Color.White.copy(alpha = 0.4f)
    }
    val borderColor = if (enabled) Color.White else Color.White.copy(alpha = 0.4f)

    Row(
        modifier.height(52.dp).clip(shape).background(background)
            .then(if (!primary) Modifier.border(1.5.dp, borderColor, shape) else Modifier)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(iconSize), tint = content)
        Spacer(Modifier.width(8.dp))
        Text(label, style = textStyle, color = content, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun DeskCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface), content = content)
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = IsptecLine)
}

@Composable
private fun TodayRow(label: String, count: Int, countColor: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label, style = GesKitText.Body.copy(fontSize = 15.sp, lineHeight = 20.sp), color = IsptecTextPrimary,
            maxLines = 2, modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "$count", style = GesKitText.Title.copy(fontFeatureSettings = "tnum"),
            color = if (count == 0) IsptecTextDisabled else countColor,
        )
    }
}

@Composable
private fun MovementItem(m: MovementRow, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(m.code, style = GesKitText.Code, color = IsptecTextPrimary)
            Text(m.description, style = GesKitText.BodySmall, color = IsptecTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        Text(m.time, style = GesKitText.CaptionTabular, color = IsptecTextSecondary)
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
