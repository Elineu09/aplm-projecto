package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

@Composable
fun OrdersScreen(
    onNavigateTab: (NavTab) -> Unit,
    onOpenOrder: (orderId: String) -> Unit,
    vm: OrdersViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()

    Box(Modifier.fillMaxSize().background(IsptecCanvas)) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = Dimens.BottomPaddingWithNav),
        ) {
            item {
                Box(Modifier.fillMaxWidth().height(Dimens.HeaderHeight).padding(horizontal = 20.dp), contentAlignment = Alignment.CenterStart) {
                    Text("Pedidos", style = GesKitText.Title, color = IsptecTextPrimary)
                }
            }
            item {
                SearchPill(
                    value = s.filter.query, onValueChange = vm::onQuery,
                    placeholder = "Procurar por código ou equipamento",
                    onFilterClick = vm::openFilters, hasActiveFilters = s.filter.hasActiveFilters,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            item {
                LazyRow(
                    Modifier.padding(top = 12.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { SelectableChip("Todos ${s.total}", s.filter.status == null, { vm.onStatus(null) }) }
                    items(OrderStatus.entries) { st ->
                        SelectableChip("${st.label} ${s.counts[st] ?: 0}", s.filter.status == st, { vm.onStatus(st) })
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().height(48.dp).padding(start = 12.dp, end = 20.dp, top = 4.dp),
                    Arrangement.SpaceBetween, Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = vm::openFilters,
                        colors = ButtonDefaults.textButtonColors(contentColor = IsptecPrimary),
                    ) {
                        Text(s.filter.sort.label, style = GesKitText.BodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
                        Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(18.dp))
                    }
                    Text(
                        "${s.orders.size} ${if (s.orders.size == 1) "pedido" else "pedidos"}",
                        style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
                    )
                }
            }

            if (s.orders.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        if (s.total == 0) {
                            EmptyStateBlock(Icons.Outlined.Assignment, "Ainda não tem pedidos.", description = "Peça equipamentos no balcão do DTI.")
                        } else {
                            EmptyStateBlock(
                                Icons.Outlined.Assignment, "Nenhum pedido com estes filtros.",
                                action = { GesKitTextButton("Limpar filtros", vm::clearFilters, Modifier.offset(x = (-8).dp)) },
                            )
                        }
                    }
                }
            } else {
                items(s.orders, key = { it.id }) { order ->
                    OrderListItem(order, s.isTechnician, { onOpenOrder(order.id) }, Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp))
                }
            }
        }
        FloatingNavBar(NavTab.PEDIDOS, onNavigateTab, Modifier.align(Alignment.BottomCenter), tabs = NavTab.forRole(if (s.isTechnician) ProfileRole.TECNICO else ProfileRole.SOLICITANTE))
    }

    if (s.showFilters) {
        OrderFiltersSheet(s.filter.sort, s.filter.delivery, vm::applyFilters, vm::closeFilters)
    }
}

@Composable
private fun OrderListItem(order: Order, isTechnician: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TalaoCard(statusBarColor(order.status, order.delivery), modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(order.code, style = GesKitText.Code, color = IsptecTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (order.status == OrderStatus.PENDENTE && order.delivery == DeliveryStatus.ATRASADA) LateChip()
                OrderStatusChip(order.status)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            order.summary,
            style = GesKitText.BodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
            color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(order.registeredDate, style = GesKitText.CaptionTabular, color = IsptecTextSecondary)
            Text(
                if (isTechnician) order.requesterName else "Entrega ${order.dueDate}",
                style = GesKitText.CaptionTabular, color = IsptecTextSecondary,
            )
        }
    }
}