package ao.co.isptec.aplm.geskitinfo.ui.screens.locations

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.max
import kotlin.math.round

/* ------------------------------------------------------------------------------------------
 * E22: Locais (rota locations)
 * Mapa do campus de Talatona + lista de locais. Também define o modelo, o mock e o
 * CampusMapCanvas, que o E23 (mesmo package) reutiliza.
 * ---------------------------------------------------------------------------------------- */

enum class LocationType(val label: String) { GPS("GPS"), WIFI("WiFi"), BEACON("Beacon") }

data class LocationItem(
    val id: String,
    val name: String,
    val type: LocationType,
    val latitude: Double,
    val longitude: Double,
    val radiusM: Int = 0,                       // só GPS
    val ssids: List<String> = emptyList(),      // só WiFi
    val createdBy: String = "Nelson Cassoma",
    val isHere: Boolean = false,
)

enum class LocationFilter(val label: String, val type: LocationType?) {
    TODOS("Todos", null), GPS("GPS", LocationType.GPS), WIFI("WiFi", LocationType.WIFI), BEACON("Beacon", LocationType.BEACON),
}

internal val LocationType.icon: ImageVector
    get() = when (this) {
        LocationType.GPS -> Icons.Outlined.LocationOn
        LocationType.WIFI -> Icons.Outlined.Wifi
        LocationType.BEACON -> Icons.Outlined.Sensors
    }

internal val LocationItem.description: String
    get() = when (type) {
        LocationType.GPS -> "Raio de $radiusM m"
        LocationType.WIFI -> "${ssids.size} ${if (ssids.size == 1) "rede WiFi" else "redes WiFi"}"
        LocationType.BEACON -> "Beacon Bluetooth"
    }

/** "-8,9170" (vírgula decimal, 4 casas). */
internal fun Double.asCoord(): String = "%.4f".format(java.util.Locale.US, this).replace('.', ',')

/* --------- "mundo" do mapa: 360 x 800 dp, 1 dp = 1 m, origem no Balcão do DTI --------- */

internal const val CAMPUS_LAT = -8.9170
internal const val CAMPUS_LON = 13.1760
internal const val DP_PER_DEGREE = 111_000.0
internal const val WORLD_W = 360f
internal const val WORLD_H = 800f
internal const val ORIGIN_WX = 168f
internal const val ORIGIN_WY = 325f

internal fun LocationItem.worldX(): Float = ORIGIN_WX + ((longitude - CAMPUS_LON) * DP_PER_DEGREE).toFloat()
internal fun LocationItem.worldY(): Float = ORIGIN_WY - ((latitude - CAMPUS_LAT) * DP_PER_DEGREE).toFloat()

private fun r4(v: Double) = round(v * 10_000.0) / 10_000.0

internal fun latLonAt(wx: Float, wy: Float): Pair<Double, Double> =
    r4(CAMPUS_LAT - (wy - ORIGIN_WY) / DP_PER_DEGREE) to r4(CAMPUS_LON + (wx - ORIGIN_WX) / DP_PER_DEGREE)

private fun mockLoc(
    id: String, name: String, type: LocationType, wx: Float, wy: Float,
    radius: Int = 0, ssids: List<String> = emptyList(), here: Boolean = false,
): LocationItem {
    val (lat, lon) = latLonAt(wx, wy)
    return LocationItem(id, name, type, lat, lon, radiusM = radius, ssids = ssids, isHere = here)
}

/**
 * Os locais ainda não existem no MockRepository (e o OrderRepository/AppStatusRepository não têm escrita),
 * por isso ficam aqui, em memória. Partilhado com o E23 (mesmo package).
 */
internal object LocationsMock {
    val items = MutableStateFlow(
        listOf(
            mockLoc("loc-dti", "Balcão do DTI", LocationType.GPS, 168f, 325f, radius = 20, here = true),
            mockLoc("loc-reitoria", "Edifício da Reitoria", LocationType.WIFI, 125f, 215f, ssids = listOf("ISPTEC-Reitoria", "ISPTEC-Docentes")),
            mockLoc("loc-anfiteatro", "Anfiteatro Principal", LocationType.GPS, 96f, 435f, radius = 35),
            mockLoc("loc-biblioteca", "Biblioteca", LocationType.WIFI, 229f, 245f, ssids = listOf("ISPTEC-Biblioteca")),
            mockLoc("loc-engenharias", "Edifício de Engenharias", LocationType.BEACON, 250f, 450f),
        )
    )

    /** Põe a true para ver o erro "Não foi possível carregar os locais." (falha uma vez). */
    var failNextLoad = false
    /** Põe a true para ver o estado vazio (ao abrir o ecrã de novo). */
    var simulateEmpty = false
    /** Põe a true para ver o aviso de localização desactivada. */
    var permissionDenied = false
    /** Põe a true para ver o erro ao guardar um local novo (falha uma vez). */
    var failNextSave = false

    private var counter = 100
    private val spots = listOf(60f to 320f, 300f to 330f, 290f to 410f, 70f to 520f, 180f to 520f, 300f to 235f)

    fun add(
        name: String, type: LocationType, lat: Double?, lon: Double?,
        radius: Int, ssids: List<String>, createdBy: String,
    ) {
        val (la, lo) = if (lat != null && lon != null) lat to lon
        else spots[items.value.size % spots.size].let { latLonAt(it.first, it.second) }
        val item = LocationItem("loc-${++counter}", name.trim(), type, la, lo, radiusM = radius, ssids = ssids, createdBy = createdBy)
        items.update { it + item }
    }

    fun remove(id: String) = items.update { list -> list.filterNot { it.id == id } }
}

internal fun String.foldAccents(): String =
    java.text.Normalizer.normalize(trim(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/* ---------------------------------- ViewModel ---------------------------------- */

data class LocationsUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val locations: List<LocationItem> = emptyList(),
    val total: Int = 0,
    val query: String = "",
    val filter: LocationFilter = LocationFilter.TODOS,
    val selectedId: String? = null,
    val isTechnician: Boolean = false,
    val permissionDenied: Boolean = false,
)

class LocationsViewModel(auth: AuthRepository = ServiceLocator.auth) : ViewModel() {

    private data class Local(
        val loading: Boolean = true,
        val error: Boolean = false,
        val query: String = "",
        val filter: LocationFilter = LocationFilter.TODOS,
        val selectedId: String? = null,
    )

    private val local = MutableStateFlow(Local())

    init { load() }

    fun load() {
        local.update { it.copy(loading = true, error = false) }
        viewModelScope.launch {
            delay(350)
            if (LocationsMock.failNextLoad) {
                LocationsMock.failNextLoad = false
                local.update { it.copy(loading = false, error = true) }
            } else {
                local.update { it.copy(loading = false) }
            }
        }
    }

    fun onQuery(q: String) = local.update { it.copy(query = q) }
    fun setFilter(f: LocationFilter) = local.update { it.copy(filter = f) }

    /** Botão de filtros da pílula de pesquisa: percorre Todos, GPS, WiFi, Beacon. */
    fun cycleFilter() = local.update {
        val all = LocationFilter.entries
        it.copy(filter = all[(it.filter.ordinal + 1) % all.size])
    }

    /** Botão "localizar": realça o local onde o utilizador está. */
    fun selectHere() = local.update {
        it.copy(selectedId = LocationsMock.items.value.firstOrNull { l -> l.isHere }?.id)
    }

    val state: StateFlow<LocationsUiState> = combine(auth.currentUser, LocationsMock.items, local) { user, all, l ->
        val base = if (LocationsMock.simulateEmpty) emptyList() else all
        val q = l.query.foldAccents()
        LocationsUiState(
            loading = l.loading,
            error = l.error,
            locations = base.filter {
                (l.filter.type == null || it.type == l.filter.type) && (q.isEmpty() || it.name.foldAccents().contains(q))
            },
            total = base.size,
            query = l.query,
            filter = l.filter,
            selectedId = l.selectedId,
            isTechnician = user?.role == ProfileRole.TECNICO,
            permissionDenied = LocationsMock.permissionDenied,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocationsUiState())
}

/* ------------------------------------ Ecrã ------------------------------------ */

private val MapBackdrop = Color(0xFFECECE8)
private val SheetShadow = Color(0x1F141414)
private const val SHEET_REST_DP = 256
private const val SHEET_EXPANDED_DP = 480

@Composable
fun LocationsScreen(
    onNavigateTab: (NavTab) -> Unit,
    onOpenLocation: (locationId: String) -> Unit,
    onNewLocation: () -> Unit,
    vm: LocationsViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val sheetHeight by animateDpAsState(if (expanded) SHEET_EXPANDED_DP.dp else SHEET_REST_DP.dp, label = "sheetHeight")
    val context = LocalContext.current

    Box(Modifier.fillMaxSize().background(MapBackdrop)) {
        // Camada 0: mapa
        if (s.loading) {
            SkeletonBlock(Modifier.fillMaxSize(), RectangleShape)
        } else {
            CampusMapCanvas(
                locations = s.locations,
                modifier = Modifier.fillMaxSize(),
                selectedLocationId = s.selectedId,
                onSelectLocation = onOpenLocation,
            )
        }

        // Camada 1: pesquisa e chips
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
                SearchPill(
                    value = s.query, onValueChange = vm::onQuery, placeholder = "Procurar local",
                    onFilterClick = vm::cycleFilter, hasActiveFilters = s.filter != LocationFilter.TODOS,
                )
            }
            LazyRow(
                Modifier.padding(top = 12.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LocationFilter.entries) { f -> MapChip(f.label, s.filter == f) { vm.setFilter(f) } }
            }
        }

        // Camada 2: controlos + sheet
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(IsptecSurface)
                        .border(1.dp, IsptecLine, CircleShape)
                        .clickable(onClickLabel = "Centrar no local actual", role = Role.Button, onClick = vm::selectHere),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.GpsFixed, "Centrar no local actual", Modifier.size(22.dp), tint = IsptecTextPrimary) }

                if (s.isTechnician) {
                    NewLocationPill(onNewLocation)
                    Spacer(Modifier.size(48.dp))
                }
            }

            Column(
                Modifier.fillMaxWidth().height(sheetHeight)
                    .shadow(12.dp, GesKitShapes.BottomSheetTop, ambientColor = SheetShadow, spotColor = SheetShadow)
                    .background(IsptecSurface, GesKitShapes.BottomSheetTop),
            ) {
                // Cabeçalho clicável
                Column(
                    Modifier.fillMaxWidth()
                        .clickable(onClickLabel = if (expanded) "Reduzir lista" else "Ver lista", role = Role.Button) { expanded = !expanded }
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
                ) {
                    Box(
                        Modifier.align(Alignment.CenterHorizontally).size(width = 36.dp, height = 4.dp)
                            .background(IsptecLine, CircleShape),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        val n = s.locations.size
                        Text(
                            "$n ${if (n == 1) "local" else "locais"}",
                            style = GesKitText.Item.copy(fontFeatureSettings = "tnum"), color = IsptecTextPrimary,
                        )
                        Text(
                            if (expanded) "Reduzir" else "Ver lista",
                            style = GesKitText.Caption.copy(fontWeight = FontWeight.SemiBold), color = IsptecTextPrimary,
                        )
                    }
                }

                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 116.dp),
                ) {
                    if (s.error) {
                        item {
                            Box(Modifier.padding(bottom = 8.dp)) {
                                InlineNotice(
                                    NoticeVariant.ERROR, "Não foi possível carregar os locais.",
                                    actionLabel = "Tentar de novo", onAction = vm::load,
                                )
                            }
                        }
                    }
                    if (s.permissionDenied) {
                        item {
                            Box(Modifier.padding(bottom = 8.dp)) {
                                InlineNotice(
                                    NoticeVariant.WARNING, "Active a localização para receber lembretes no ISPTEC.",
                                    actionLabel = "Abrir definições",
                                    onAction = {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    },
                                )
                            }
                        }
                    }
                    when {
                        s.loading -> items(3) {
                            SkeletonBlock(Modifier.fillMaxWidth().padding(bottom = 8.dp).height(64.dp))
                        }
                        s.error -> {}
                        s.total == 0 -> item {
                            EmptyStateBlock(
                                Icons.Outlined.LocationOn, "Ainda não há locais registados.",
                                action = if (s.isTechnician) {
                                    { PrimaryButton("Registar o primeiro local", onNewLocation) }
                                } else null,
                            )
                        }
                        s.locations.isEmpty() -> item { EmptyStateBlock(Icons.Outlined.LocationOn, "Nenhum local encontrado.") }
                        else -> itemsIndexed(s.locations, key = { _, l -> l.id }) { i, loc ->
                            Column {
                                if (i > 0) HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                                LocationRow(loc) { onOpenLocation(loc.id) }
                            }
                        }
                    }
                }
            }
        }

        // Camada 3: navegação flutuante
        FloatingNavBar(NavTab.LOCAIS, onNavigateTab, Modifier.align(Alignment.BottomCenter))
    }
}

/* --------------------------- CampusMapCanvas (partilhado) --------------------------- */

private val MapRoad = Color(0xFFF5F5F2)
private val MapBlockLight = Color(0xFFE6E6E0)
private val MapBlockDark = Color(0xFFDFDFD9)
private val MapRadiusFill = Color(0x1A141414)

private class MapRect(val x: Float, val y: Float, val w: Float, val h: Float, val dark: Boolean)

private val MapBuildings = listOf(
    MapRect(0f, 172f, 72f, 78f, true),
    MapRect(96f, 180f, 106f, 76f, false),
    MapRect(233f, 155f, 127f, 115f, true),
    MapRect(0f, 342f, 75f, 52f, true),
    MapRect(0f, 358f, 72f, 62f, false),
    MapRect(226f, 378f, 134f, 105f, true),
)
private val MapRoads = listOf(
    MapRect(161f, 0f, 13f, WORLD_H, false),
    MapRect(0f, 292f, WORLD_W, 12f, false),
    MapRect(0f, 86f, WORLD_W, 14f, false),
)
private class MapLabel(val text: String, val x: Float, val y: Float)
private val MapLabels = listOf(
    MapLabel("Av. Luanda Sul · Talatona", 95f, 84f),
    MapLabel("Reitoria", 128f, 214f),
    MapLabel("Anfiteatro", 14f, 392f),
    MapLabel("Engenharias", 246f, 420f),
)

/**
 * Mapa neutro do campus (sem azuis). Sem [focusId] mostra o campus inteiro (E22);
 * com [focusId] centra o mapa nesse local à escala 1:1 (mini-mapas do E23).
 * [metersToDp] converte o raio (m) no círculo desenhado.
 */
@Composable
fun CampusMapCanvas(
    locations: List<LocationItem>,
    modifier: Modifier = Modifier,
    selectedLocationId: String? = null,
    onSelectLocation: ((String) -> Unit)? = null,
    focusId: String? = null,
    metersToDp: Float = 1f,
) {
    BoxWithConstraints(modifier.background(MapBackdrop)) {
        val w = maxWidth.value
        val h = maxHeight.value
        val focus = focusId?.let { id -> locations.firstOrNull { it.id == id } }
        val f: Float
        val ox: Float
        val oy: Float
        if (focus != null) {
            f = 1f
            ox = w / 2f - focus.worldX()
            oy = h / 2f - focus.worldY()
        } else {
            f = max(w / WORLD_W, h / WORLD_H)
            ox = (w - WORLD_W * f) / 2f
            oy = (h - WORLD_H * f) / 2f
        }

        Canvas(Modifier.fillMaxSize()) {
            fun px(v: Float) = v.dp.toPx()
            drawRect(MapBackdrop)
            MapBuildings.forEach { b ->
                drawRoundRect(
                    color = if (b.dark) MapBlockDark else MapBlockLight,
                    topLeft = Offset(px(ox + b.x * f), px(oy + b.y * f)),
                    size = Size(px(b.w * f), px(b.h * f)),
                    cornerRadius = CornerRadius(px(6f * f)),
                )
            }
            MapRoads.forEach { r ->
                drawRect(MapRoad, Offset(px(ox + r.x * f), px(oy + r.y * f)), Size(px(r.w * f), px(r.h * f)))
            }
            locations.forEach { loc ->
                val c = Offset(px(ox + loc.worldX() * f), px(oy + loc.worldY() * f))
                val radiusDp = if (loc.type == LocationType.GPS && loc.radiusM > 0) loc.radiusM * metersToDp else 28f
                drawCircle(MapRadiusFill, px(radiusDp * f), c)
                drawCircle(
                    IsptecPrimary, px(radiusDp * f), c,
                    style = Stroke(px(if (loc.id == selectedLocationId) 2.5f else 1.5f)),
                )
            }
        }

        MapLabels.forEach { l ->
            Text(
                l.text, style = GesKitText.Caption.copy(fontSize = 11.sp), color = IsptecTextDisabled,
                modifier = Modifier.offset(x = (ox + l.x * f).dp, y = (oy + l.y * f).dp),
            )
        }

        locations.forEach { loc ->
            val cx = ox + loc.worldX() * f
            val cy = oy + loc.worldY() * f
            Box(
                Modifier.offset(x = (cx - 24f).dp, y = (cy - 24f).dp).size(48.dp)
                    .then(
                        if (onSelectLocation != null) {
                            Modifier.clickable(onClickLabel = loc.name, role = Role.Button) { onSelectLocation(loc.id) }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center,
            ) { PinDot(loc) }
        }
    }
}

/** Atalho para um único local, centrado (detalhe do E23). */
@Composable
fun CampusMapCanvas(singleLocation: LocationItem, modifier: Modifier = Modifier, metersToDp: Float = 1f) {
    CampusMapCanvas(
        locations = listOf(singleLocation), modifier = modifier,
        focusId = singleLocation.id, metersToDp = metersToDp,
    )
}

@Composable
private fun PinDot(loc: LocationItem) {
    val ring = if (loc.isHere) Modifier.size(42.dp).border(3.dp, IsptecAccent, CircleShape).padding(3.dp)
    else Modifier.size(36.dp)
    Box(ring.background(IsptecPrimary, CircleShape), contentAlignment = Alignment.Center) {
        Icon(loc.type.icon, null, Modifier.size(16.dp), tint = Color.White)
    }
}

/* ------------------------------- componentes privados ------------------------------- */

@Composable
private fun MapChip(label: String, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.height(40.dp).clip(shape)
            .background(if (active) IsptecPrimary else IsptecSurface)
            .then(if (active) Modifier else Modifier.border(1.dp, IsptecLine, shape))
            .selectable(selected = active, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = GesKitText.LabelField, color = if (active) Color.White else IsptecTextPrimary)
    }
}

@Composable
private fun NewLocationPill(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier.height(48.dp).clip(RoundedCornerShape(24.dp))
            .background(if (pressed) Color.Black else IsptecPrimary)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Add, null, Modifier.size(18.dp), tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text("Novo local", style = GesKitText.LabelField, color = Color.White)
    }
}

@Composable
private fun LocationRow(loc: LocationItem, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp)
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(IsptecPrimaryTint, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(loc.type.icon, null, Modifier.size(20.dp), tint = IsptecTextPrimary) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(loc.name, style = GesKitText.Item, color = IsptecTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(loc.description, style = GesKitText.BodySmall, color = IsptecTextSecondary)
        }
        if (loc.isHere) {
            Spacer(Modifier.width(8.dp))
            Text("Aqui", style = GesKitText.Caption.copy(fontWeight = FontWeight.SemiBold), color = IsptecSuccess)
        }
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

