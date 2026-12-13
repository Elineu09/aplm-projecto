package ao.co.isptec.aplm.geskitinfo.ui.screens.locations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import kotlin.math.roundToInt

/* ------------------------------------------------------------------------------------------
 * E23: Local, detalhe (location_detail/{locationId}) e novo local (location_new)
 * ---------------------------------------------------------------------------------------- */

/* ================================== DETALHE ================================== */

data class LocationDetailUiState(
    val loading: Boolean = true,
    val location: LocationItem? = null,
    val isTechnician: Boolean = false,
)

class LocationDetailViewModel(auth: AuthRepository = MockRepository) : ViewModel() {

    private data class Local(val id: String? = null, val loading: Boolean = true, val deleted: Boolean = false)

    private val local = MutableStateFlow(Local())
    private var lastSeen: LocationItem? = null

    fun load(id: String) {
        if (local.value.id == id) return
        local.value = Local(id = id)
        viewModelScope.launch {
            delay(350)
            local.update { it.copy(loading = false) }
        }
    }

    fun delete() {
        val id = local.value.id ?: return
        local.update { it.copy(deleted = true) }
        LocationsMock.remove(id)
    }

    val state: StateFlow<LocationDetailUiState> = combine(auth.currentUser, LocationsMock.items, local) { user, all, l ->
        val found = all.firstOrNull { it.id == l.id }
        if (found != null) lastSeen = found
        LocationDetailUiState(
            loading = l.loading || l.id == null,
            location = found ?: if (l.deleted) lastSeen else null,
            isTechnician = user?.role == ProfileRole.TECNICO,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocationDetailUiState())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationDetailScreen(
    locationId: String,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    vm: LocationDetailViewModel = viewModel(),
) {
    LaunchedEffect(locationId) { vm.load(locationId) }
    val s by vm.state.collectAsState()
    val loc = s.location
    var confirmDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding()) {
        InternalHeader(
            title = loc?.name ?: "Local",
            onBack = onBack,
            rightAction = if (s.isTechnician && loc != null) {
                {
                    IconButton({ confirmDelete = true }, Modifier.size(Dimens.MinTouchTarget)) {
                        Icon(Icons.Outlined.Delete, "Apagar local", tint = IsptecError)
                    }
                }
            } else null,
        )

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (s.loading) {
                SkeletonBox(Modifier.fillMaxWidth().height(180.dp))
                SkeletonBox(Modifier.fillMaxWidth().height(228.dp))
            } else if (loc == null) {
                EmptyStateBlock(Icons.Outlined.LocationOn, "Local não encontrado")
            } else {
                Box(
                    Modifier.fillMaxWidth().height(180.dp).clip(GesKitShapes.Card)
                        .border(1.dp, IsptecLine, GesKitShapes.Card),
                ) { CampusMapCanvas(singleLocation = loc, modifier = Modifier.fillMaxSize(), metersToDp = 0.6f) }

                Column(
                    Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface)
                        .padding(horizontal = 16.dp),
                ) {
                    InfoRow("Tipo") { Text(loc.type.label, style = GesKitText.Body, color = IsptecTextPrimary) }
                    if (loc.type == LocationType.GPS) {
                        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                        InfoRow("Coordenadas") {
                            Text(
                                "${loc.latitude.asCoord()}, ${loc.longitude.asCoord()}",
                                style = GesKitText.Code.copy(fontFeatureSettings = "tnum"), color = IsptecTextPrimary,
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                        InfoRow("Raio") {
                            Text(
                                "${loc.radiusM} m",
                                style = GesKitText.Body.copy(fontFeatureSettings = "tnum"), color = IsptecTextPrimary,
                            )
                        }
                    }
                    if (loc.type == LocationType.WIFI) {
                        HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                            Text("Redes WiFi (${loc.ssids.size})", style = GesKitText.Body, color = IsptecTextSecondary)
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) { loc.ssids.forEach { SsidChip(it) } }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                    InfoRow("Criado por") { Text(loc.createdBy, style = GesKitText.Body, color = IsptecTextPrimary) }
                }

                if (s.isTechnician) {
                    GesKitTextButton("Apagar local", { confirmDelete = true }, Modifier.offset(x = (-8).dp), destructive = true)
                }
            }
        }
    }

    // BS5: apagar local
    if (confirmDelete && loc != null) {
        ConfirmActionSheet(
            title = "Apagar ${loc.name}?",
            message = "Os lembretes deixam de usar este local.",
            confirmLabel = "Apagar local", dismissLabel = "Cancelar",
            onConfirm = { confirmDelete = false; vm.delete(); onDeleted() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = GesKitText.Body, color = IsptecTextSecondary)
        Spacer(Modifier.width(12.dp))
        value()
    }
}

@Composable
private fun SsidChip(ssid: String) {
    Row(
        Modifier.height(40.dp).background(IsptecPrimaryTint, GesKitShapes.Chip).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Wifi, null, Modifier.size(16.dp), tint = IsptecTextPrimary)
        Spacer(Modifier.width(8.dp))
        Text(ssid, style = GesKitText.BodySmall.copy(fontWeight = FontWeight.Medium), color = IsptecTextPrimary)
    }
}

/* ================================ NOVO LOCAL ================================ */

enum class NewLocationError { DUPLICATE, SAVE }

data class NewLocationUiState(
    val name: String = "",
    val type: LocationType = LocationType.GPS,
    val latitude: String = "",
    val longitude: String = "",
    val radius: String = "30",
    val ssidInput: String = "",
    val ssids: List<String> = emptyList(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: NewLocationError? = null,
) {
    val lat: Double? get() = latitude.toCoord(-90.0, 90.0)
    val lon: Double? get() = longitude.toCoord(-180.0, 180.0)
    val radiusValue: Int? get() = radius.toIntOrNull()?.takeIf { it in 10..200 }
    val canSave: Boolean
        get() = !saving && name.isNotBlank() && when (type) {
            LocationType.GPS -> lat != null && lon != null && radiusValue != null
            LocationType.WIFI -> ssids.isNotEmpty() || ssidInput.isNotBlank()
            LocationType.BEACON -> false
        }
}

private fun String.toCoord(min: Double, max: Double): Double? =
    trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in min..max }

class NewLocationViewModel(private val auth: AuthRepository = MockRepository) : ViewModel() {

    private val _state = MutableStateFlow(NewLocationUiState())
    val state: StateFlow<NewLocationUiState> = _state.asStateFlow()

    fun setName(v: String) = _state.update { it.copy(name = v, error = null) }
    fun setType(t: LocationType) = _state.update { it.copy(type = t, error = null) }
    fun setLatitude(v: String) = _state.update { it.copy(latitude = v, error = null) }
    fun setLongitude(v: String) = _state.update { it.copy(longitude = v, error = null) }

    /** "Usar a minha posição": simula o GPS com as coordenadas do Balcão do DTI. */
    fun useMyPosition() = _state.update { it.copy(latitude = CAMPUS_LAT.asCoord(), longitude = CAMPUS_LON.asCoord(), error = null) }

    fun setRadiusText(v: String) = _state.update { it.copy(radius = v.filter(Char::isDigit).take(3)) }
    fun setRadiusSlider(v: Float) = _state.update { it.copy(radius = ((v / 5f).roundToInt() * 5).toString()) }

    fun setSsidInput(v: String) = _state.update { it.copy(ssidInput = v, error = null) }
    fun addSsid() = _state.update {
        val v = it.ssidInput.trim()
        if (v.isEmpty() || v in it.ssids) it.copy(ssidInput = "") else it.copy(ssids = it.ssids + v, ssidInput = "")
    }
    fun removeSsid(index: Int) = _state.update { it.copy(ssids = it.ssids.filterIndexed { i, _ -> i != index }) }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            delay(350)
            val duplicate = LocationsMock.items.value.any { it.name.trim().equals(s.name.trim(), ignoreCase = true) }
            when {
                duplicate -> _state.update { it.copy(saving = false, error = NewLocationError.DUPLICATE) }
                LocationsMock.failNextSave -> {
                    LocationsMock.failNextSave = false
                    _state.update { it.copy(saving = false, error = NewLocationError.SAVE) }
                }
                else -> {
                    val allSsids = (s.ssids + s.ssidInput.trim()).filter { it.isNotEmpty() }.distinct()
                    LocationsMock.add(
                        name = s.name, type = s.type,
                        lat = if (s.type == LocationType.GPS) s.lat else null,
                        lon = if (s.type == LocationType.GPS) s.lon else null,
                        radius = if (s.type == LocationType.GPS) (s.radiusValue ?: 30) else 0,
                        ssids = if (s.type == LocationType.WIFI) allSsids else emptyList(),
                        createdBy = auth.currentUser.value?.name ?: "DTI",
                    )
                    _state.update { it.copy(saving = false, saved = true) }
                }
            }
        }
    }
}

@Composable
fun NewLocationScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    vm: NewLocationViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()
    LaunchedEffect(s.saved) { if (s.saved) onSaved() }

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas)
            .statusBarsPadding().navigationBarsPadding().imePadding(),
    ) {
        InternalHeader(title = "Novo local", onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (s.error) {
                NewLocationError.DUPLICATE -> InlineNotice(NoticeVariant.ERROR, "Já existe um local com este nome.")
                NewLocationError.SAVE -> InlineNotice(NoticeVariant.ERROR, "Não foi possível guardar. Tente de novo.")
                null -> {}
            }

            InputField("Nome do local", s.name, vm::setName, placeholder = "Sala dos Professores")

            Column {
                Text("Tipo de detecção", style = GesKitText.LabelField, color = IsptecTextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TypeChip("GPS", s.type == LocationType.GPS) { vm.setType(LocationType.GPS) }
                    TypeChip("WiFi", s.type == LocationType.WIFI) { vm.setType(LocationType.WIFI) }
                }
            }

            if (s.type == LocationType.GPS) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MonoInputField("Latitude", s.latitude, vm::setLatitude, Modifier.weight(1f))
                    MonoInputField("Longitude", s.longitude, vm::setLongitude, Modifier.weight(1f))
                }
                IconTextButton(Icons.Outlined.GpsFixed, "Usar a minha posição", vm::useMyPosition)

                Column {
                    MonoInputField("Raio em metros", s.radius, vm::setRadiusText, keyboardType = KeyboardType.Number)
                    Slider(
                        value = (s.radius.toFloatOrNull() ?: 30f).coerceIn(10f, 200f),
                        onValueChange = vm::setRadiusSlider,
                        valueRange = 10f..200f,
                        steps = 37,
                        colors = SliderDefaults.colors(
                            thumbColor = IsptecPrimary,
                            activeTrackColor = IsptecPrimary,
                            inactiveTrackColor = IsptecLine,
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent,
                        ),
                    )
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        listOf("10 m", "30 m", "200 m").forEach {
                            Text(it, style = GesKitText.CaptionTabular, color = IsptecTextSecondary)
                        }
                    }
                }

                val preview = LocationItem(
                    id = "preview", name = "", type = LocationType.GPS,
                    latitude = CAMPUS_LAT, longitude = CAMPUS_LON,
                    radiusM = s.radiusValue ?: 30, createdBy = "",
                )
                Box(
                    Modifier.fillMaxWidth().height(160.dp).clip(GesKitShapes.Card)
                        .border(1.dp, IsptecLine, GesKitShapes.Card),
                ) { CampusMapCanvas(singleLocation = preview, modifier = Modifier.fillMaxSize(), metersToDp = 0.4f) }
            } else {
                InputField(
                    "Nome da rede (SSID)", s.ssidInput, vm::setSsidInput,
                    placeholder = "Ex.: ISPTEC-Docentes",
                )
                IconTextButton(Icons.Outlined.Add, "Adicionar outra rede", vm::addSsid, enabled = s.ssidInput.isNotBlank())

                if (s.ssids.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().clip(GesKitShapes.Card).background(IsptecSurface).padding(horizontal = 16.dp)) {
                        s.ssids.forEachIndexed { i, ssid ->
                            if (i > 0) HorizontalDivider(thickness = 1.dp, color = IsptecLine)
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Wifi, null, Modifier.size(18.dp), tint = IsptecTextPrimary)
                                Spacer(Modifier.width(12.dp))
                                Text(ssid, style = GesKitText.Body, color = IsptecTextPrimary, modifier = Modifier.weight(1f))
                                IconButton({ vm.removeSsid(i) }, Modifier.size(Dimens.MinTouchTarget)) {
                                    Icon(Icons.Outlined.Close, "Remover $ssid", tint = IsptecTextSecondary)
                                }
                            }
                        }
                    }
                }
                InlineNotice(NoticeVariant.INFO, "Basta detectar uma das redes para reconhecer o local.")
            }
        }

        // Rodapé fixo
        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(thickness = 1.dp, color = IsptecLine)
            Column(Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp)) {
                PrimaryButton(
                    text = if (s.saving) "A guardar…" else "Guardar local",
                    onClick = vm::save, enabled = s.canSave,
                )
            }
        }
    }
}

/* ------------------------------- componentes privados ------------------------------- */

@Composable
private fun TypeChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(40.dp).clip(GesKitShapes.Chip)
            .background(if (active) IsptecPrimary else IsptecSurface)
            .then(if (active) Modifier else Modifier.border(1.dp, IsptecLine, GesKitShapes.Chip))
            .selectable(selected = active, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = GesKitText.LabelField, color = if (active) Color.White else IsptecTextPrimary)
    }
}

@Composable
private fun IconTextButton(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Row(
        Modifier.offset(x = (-8).dp).heightIn(min = Dimens.MinTouchTarget)
            .clip(GesKitShapes.Button)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = if (enabled) IsptecPrimary else IsptecTextDisabled)
        Spacer(Modifier.width(8.dp))
        Text(label, style = GesKitText.Button, color = if (enabled) IsptecPrimary else IsptecTextDisabled)
    }
}

/** Como o InputField, mas com IBM Plex Mono tabular (coordenadas e raio). */
@Composable
private fun MonoInputField(
    label: String, value: String, onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier, keyboardType: KeyboardType = KeyboardType.Text,
) {
    var focused by remember { mutableStateOf(false) }
    val mono = GesKitText.Code.copy(fontFeatureSettings = "tnum")
    Column(modifier) {
        Text(label, style = GesKitText.LabelField, color = IsptecTextPrimary)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth().height(Dimens.FieldHeight)
                .background(IsptecSurface, GesKitShapes.Field)
                .border(if (focused) 2.dp else 1.dp, if (focused) IsptecPrimary else IsptecLine, GesKitShapes.Field)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value, onValueChange = onValueChange, singleLine = true,
                textStyle = mono.copy(color = IsptecTextPrimary),
                cursorBrush = SolidColor(IsptecPrimary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            )
        }
    }
}

@Composable
private fun SkeletonBox(modifier: Modifier) {
    Box(modifier.background(IsptecSurface2, GesKitShapes.Card))
}

