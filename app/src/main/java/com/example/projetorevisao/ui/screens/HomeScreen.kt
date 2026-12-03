package com.example.projetorevisao.ui.screens

import android.content.res.Configuration
import com.example.projetorevisao.ui.designsystem.weatherKindOf
import com.example.projetorevisao.ui.designsystem.RcWeatherGlyph
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.contentDescription
import com.example.projetorevisao.ui.designsystem.RcPrimaryButton
import com.example.projetorevisao.ui.designsystem.RcSecondaryButton
import com.example.projetorevisao.ui.theme.RcTheme
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.projetorevisao.ui.designsystem.RcAlertCard
import com.example.projetorevisao.ui.designsystem.RcFilterChip
import com.example.projetorevisao.ui.designsystem.RcSource
import com.example.projetorevisao.ui.designsystem.RcTextButton
import com.example.projetorevisao.ui.home.homeSummary
import com.example.projetorevisao.ui.home.relevanceScore
import com.example.projetorevisao.ui.home.streetOf
import com.example.projetorevisao.ui.theme.RcSpacing
import com.example.projetorevisao.ui.theme.RcTone
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.input.ImeAction
import com.example.projetorevisao.data.session.AlertRadiusOptionsKm
import com.example.projetorevisao.data.session.DEFAULT_ALERT_RADIUS_KM
import com.example.projetorevisao.ui.components.MapCameraCommand
import com.example.projetorevisao.ui.components.geocodeAddress
import kotlin.math.roundToInt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.projetorevisao.data.remote.WeatherSafetyTelemetry
import com.example.projetorevisao.ui.components.CitizenAppTopBar
import com.example.projetorevisao.ui.components.CitizenBottomNavBar
import com.example.projetorevisao.ui.components.CitizenIcons
import com.example.projetorevisao.ui.components.IncidentMediaViewer
import com.example.projetorevisao.ui.components.RemoteMediaTile
import com.example.projetorevisao.ui.components.CitizenInteractiveMapContainer
import com.example.projetorevisao.ui.theme.BrandBlue
import com.example.projetorevisao.ui.theme.BrandBlueHero
import com.example.projetorevisao.ui.theme.BrandOrange
import com.example.projetorevisao.ui.theme.CitizenSPTheme
import com.example.projetorevisao.ui.theme.CitizenStatusColors
import com.example.projetorevisao.ui.viewmodel.CitizenViewModel
import com.example.projetorevisao.ui.viewmodel.IncidentAlert
import com.example.projetorevisao.ui.viewmodel.NoticeTone
import com.example.projetorevisao.ui.viewmodel.ReportReason
import com.example.projetorevisao.ui.viewmodel.IncidentCategory
import com.example.projetorevisao.ui.viewmodel.IncidentStatus
import com.example.projetorevisao.ui.viewmodel.MAX_COMMENT_LENGTH
import com.example.projetorevisao.ui.viewmodel.timeAgoLabel
import com.example.projetorevisao.data.remote.IncidentComment
import com.example.projetorevisao.data.remote.IncidentTimeline
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.example.projetorevisao.ui.viewmodel.rememberCitizenViewModel


/** Altura do painel recolhido: alça + resumo + clima. O resto da tela é mapa. */
private val SheetPeekHeight = 124.dp

/**
 * Início (docs/design/TELAS.md §2.1, revisado em 23/11/2026 com o usuário).
 *
 * - O mapa ocupa quase a tela toda, entre o cabeçalho e a navegação, e pode ser explorado livremente.
 * - "Filtros" no topo do mapa abre um painel com categorias (várias ao mesmo tempo) e o raio.
 * - Painel de baixo: recolhido mostra só o resumo e o clima pequeno; ao puxar para cima, os relatos próximos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitizenHomeScreen(
    viewModel: CitizenViewModel = rememberCitizenViewModel(),
    onSosClick: () -> Unit = {},
    onOpenReportSheet: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onCenterOnUser: () -> Unit = {}
) {
    val context = LocalContext.current
    val selectedIncident = viewModel.selectedIncidentForDetail
    val snackbar = remember { SnackbarHostState() }

    // Raio único do app (Mapa e Vídeos), salvo no perfil: vale em qualquer aparelho com a mesma conta.
    val radiusKm = viewModel.alertRadiusKm
    val hasUserLocation = viewModel.hasUserLocation
    var selectedCategoryNames by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val selectedCategories = selectedCategoryNames.mapNotNull { name -> IncidentCategory.entries.find { it.name == name } }.toSet()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    // A busca tem dois usos separados: filtrar relatos por texto ou levar o mapa até um endereço.
    var searchAddressMode by rememberSaveable { mutableStateOf(false) }
    var addressQuery by rememberSaveable { mutableStateOf("") }
    var addressSearching by remember { mutableStateOf(false) }
    var mapFocus by remember { mutableStateOf<MapCameraCommand?>(null) }
    val scope = rememberCoroutineScope()

    val now = System.currentTimeMillis()
    // Sem GPS o raio conta do centro de São Paulo (antes, sem GPS, qualquer raio mostrava tudo).
    fun matches(alert: IncidentAlert, categories: Set<IncidentCategory>, radius: Int) =
        viewModel.isWithinRadius(alert, radius) &&
            (categories.isEmpty() || alert.category in categories)

    val visibleAlerts = viewModel.incidents
        .filter { matches(it, selectedCategories, radiusKm) }
        .sortedBy { relevanceScore(it, now) }
    val summary = homeSummary(
        visibleAlerts, emptyList(),
        loading = viewModel.isRefreshingApis && visibleAlerts.isEmpty(),
        alertsUnavailable = viewModel.incidentsSyncFailed,
        nowEpochMs = now,
        nearLabel = if (hasUserLocation) "perto de você" else "no centro de SP"
    )
    val activeFilterCount = selectedCategories.size + if (radiusKm != DEFAULT_ALERT_RADIUS_KM) 1 else 0
    val radiusPlace = if (hasUserLocation) "" else " do centro"

    // Avisos do app (relato enviado, erro...) aparecem como snackbar, sem empurrar o mapa.
    val notice = viewModel.incidentActionMessage ?: viewModel.userNotice
    LaunchedEffect(notice) {
        if (notice != null) {
            snackbar.showSnackbar(notice)
            if (viewModel.incidentActionMessage != null) viewModel.clearIncidentActionMessage()
        }
    }

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded,
            skipHiddenState = true
        )
    )

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = SheetPeekHeight,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetTonalElevation = 0.dp,
        sheetShadowElevation = 12.dp,
        sheetDragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
        sheetContent = {
          // Puxar para baixo no painel recolhido atualiza relatos e clima. Com o painel aberto,
          // o mesmo gesto recolhe o painel (comportamento esperado de um painel arrastável).
          val pullState = rememberPullToRefreshState()
          Box(
              Modifier.pullToRefresh(
                  isRefreshing = viewModel.isRefreshingApis,
                  state = pullState,
                  enabled = scaffoldState.bottomSheetState.currentValue == SheetValue.PartiallyExpanded,
                  onRefresh = viewModel::refreshPublicApis
              )
          ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(start = RcSpacing.md, end = RcSpacing.md, bottom = RcSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(RcSpacing.md)
            ) {
                // Visível com o painel recolhido: resumo e, logo abaixo, o clima com ícone.
                item(key = "peek") {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = summary.text,
                            style = MaterialTheme.typography.titleMedium,
                            color = summary.tone?.color ?: MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WeatherLine(viewModel.weatherTelemetry, viewModel.isRefreshingApis)
                            Text(
                                text = when (visibleAlerts.size) {
                                    0 -> "  ·  raio de $radiusKm km$radiusPlace"
                                    1 -> "  ·  1 relato em $radiusKm km$radiusPlace"
                                    else -> "  ·  ${visibleAlerts.size} relatos em $radiusKm km$radiusPlace"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                item(key = "disclaimer") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Relatos de moradores. Não são confirmados pela polícia.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (viewModel.incidentsSyncFailed) {
                            RcTextButton("Tentar de novo", onClick = viewModel::refreshPublicApis)
                        }
                    }
                }

                items(visibleAlerts, key = { it.id }) { incident ->
                    HomeAlertCard(
                        incident = incident,
                        onOpen = { viewModel.openIncidentDetail(incident) },
                        onConfirm = { viewModel.confirmIncident(incident.id) },
                        onShare = { context.shareIncident(incident) }
                    )
                }

                item(key = "end") {
                    HomeListEnd(
                        isEmpty = visibleAlerts.isEmpty(),
                        filtering = selectedCategories.isNotEmpty() || viewModel.searchQuery.isNotBlank(),
                        radiusKm = radiusKm,
                        canGrow = radiusKm < AlertRadiusOptionsKm.last(),
                        onGrowRadius = { viewModel.setAlertRadius(AlertRadiusOptionsKm.first { it > radiusKm }) },
                        onClearFilter = {
                            selectedCategoryNames = emptyList()
                            viewModel.updateSearchQuery("")
                        },
                        onReport = onOpenReportSheet
                    )
                }
            }
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = viewModel.isRefreshingApis,
                modifier = Modifier.align(Alignment.TopCenter)
            )
          }
        }
    ) {
        Box(Modifier.fillMaxSize()) {
            CitizenInteractiveMapContainer(
                neighborhood = viewModel.areaLabel,
                incidents = visibleAlerts,
                showHeatmap = false, // TELAS §2.2: sem mancha de calor (estigmatiza territórios)
                onToggleHeatmap = {},
                onPinClick = { viewModel.openIncidentDetail(it) },
                onCenterOnUser = onCenterOnUser,
                userLatitude = viewModel.userLatitude,
                userLongitude = viewModel.userLongitude,
                userAreaLabel = viewModel.userAreaLabel,
                userLocationVersion = viewModel.userLocationVersion,
                fullBleed = true,
                controlsBottomPadding = SheetPeekHeight,
                focus = mapFocus,
                modifier = Modifier.fillMaxSize()
            )

            // Topo do mapa: Filtros e busca.
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(RcSpacing.md),
                verticalArrangement = Arrangement.spacedBy(RcSpacing.xs)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(RcSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    MapOverlayButton(
                        label = if (activeFilterCount > 0) "Filtros · $activeFilterCount" else "Filtros",
                        icon = CitizenIcons.Layers,
                        highlighted = activeFilterCount > 0,
                        onClick = { showFilters = true }
                    )
                    MapOverlayButton(
                        label = null,
                        icon = CitizenIcons.Search,
                        highlighted = showSearch,
                        contentDescription = if (showSearch) "Fechar busca" else "Buscar relatos ou endereço",
                        onClick = {
                            showSearch = !showSearch
                            if (!showSearch) viewModel.updateSearchQuery("")
                        }
                    )
                }
                if (showSearch) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(RcSpacing.xs), verticalArrangement = Arrangement.spacedBy(RcSpacing.xs)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(RcSpacing.xs)) {
                                RcFilterChip("Nos relatos", selected = !searchAddressMode, onClick = { searchAddressMode = false })
                                RcFilterChip("Ir para endereço", selected = searchAddressMode, onClick = {
                                    searchAddressMode = true
                                    viewModel.updateSearchQuery("") // o endereço não filtra a lista
                                })
                            }
                            if (!searchAddressMode) {
                                OutlinedTextField(
                                    value = viewModel.searchQuery,
                                    onValueChange = { viewModel.updateSearchQuery(it) },
                                    placeholder = { Text("Palavra do relato (ex.: alagamento)") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                val goToAddress: () -> Unit = {
                                    val query = addressQuery.trim()
                                    if (query.length >= 3 && !addressSearching) {
                                        addressSearching = true
                                        scope.launch {
                                            val found = geocodeAddress(context, query)
                                            addressSearching = false
                                            if (found != null) {
                                                mapFocus = MapCameraCommand(found.first, found.second, zoom = 16)
                                                showSearch = false
                                            } else {
                                                snackbar.showSnackbar("Não achei esse endereço. Tente com rua e bairro.")
                                            }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = addressQuery,
                                    onValueChange = { addressQuery = it },
                                    placeholder = { Text("Rua e bairro, ou estação") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { goToAddress() }),
                                    trailingIcon = {
                                        if (addressSearching) {
                                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                                        } else {
                                            IconButton(onClick = goToAddress) {
                                                Icon(CitizenIcons.Search, contentDescription = "Ir para o endereço")
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        HomeFiltersSheet(
            initialCategories = selectedCategories,
            initialRadiusKm = radiusKm,
            hasUserLocation = hasUserLocation,
            isLoggedIn = viewModel.isLoggedIn,
            previewCount = { categories, radius -> viewModel.incidents.count { matches(it, categories, radius) } },
            onApply = { categories, radius ->
                selectedCategoryNames = categories.map { it.name }
                if (radius != radiusKm) viewModel.setAlertRadius(radius)
                showFilters = false
            },
            onDismiss = { showFilters = false }
        )
    }

    if (selectedIncident != null) {
        IncidentDetailBottomSheet(
            incident = selectedIncident,
            onDismiss = { viewModel.openIncidentDetail(null) },
            onConfirm = { viewModel.confirmIncident(selectedIncident.id) },
            onShare = { context.shareIncident(selectedIncident) },
            actionMessage = viewModel.incidentActionMessage,
            onReport = { reason, details, done -> viewModel.reportIncident(selectedIncident.id, reason, details, done) },
            onBlockAuthor = { viewModel.blockAuthor(selectedIncident.id) },
            onDeleteOwn = { viewModel.deleteOwnIncident(selectedIncident.id) },
            timeline = viewModel.detailTimeline,
            comments = viewModel.detailComments,
            commentsLoading = viewModel.detailCommentsLoading,
            commentsError = viewModel.detailCommentsError,
            canComment = viewModel.isLoggedIn,
            isSendingComment = viewModel.isSendingComment,
            defaultAnonymous = viewModel.anonymousReportingDefault,
            onSendComment = { text, anonymous, onSent -> viewModel.sendComment(selectedIncident.id, text, anonymous, onSent) },
            onCloseOwn = { viewModel.closeOwnIncident(selectedIncident.id) }
        )
    }

    // "Ver no mapa" (Vídeos, Meus relatos): abre aqui o relato pedido.
    LaunchedEffect(viewModel.focusIncidentOnHome) {
        viewModel.consumeHomeFocus()?.let { incident ->
            // Centraliza o pino um pouco acima do meio: o detalhe cobre a parte de baixo da tela.
            mapFocus = MapCameraCommand(incident.latitude, incident.longitude, zoom = 16, upShift = 0.22)
            viewModel.openIncidentDetail(incident)
        }
    }
}

/** Botão flutuante sobre o mapa (Filtros, busca). Fundo de superfície para ler sobre qualquer mapa. */
@Composable
private fun MapOverlayButton(
    label: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    contentDescription: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (highlighted) scheme.onSurface else scheme.surface,
        contentColor = if (highlighted) scheme.surface else scheme.onSurface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .heightIn(min = RcSpacing.minTouch)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (label == null) 12.dp else 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RcSpacing.xs)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            if (label != null) Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Clima numa linha: ícone + temperatura + condição (ensolarado, nublado, chuva, tempestade). */
@Composable
private fun WeatherLine(weather: WeatherSafetyTelemetry, refreshing: Boolean) {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {}
    ) {
        if (weather.conditionLabel.isNotBlank()) {
            val kind = weatherKindOf(weather.conditionLabel, hour)
            RcWeatherGlyph(kind)
            Text(
                "${weather.temperatureCelsius.roundToInt()}° · ${kind.label}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (!weather.isLiveNetworkData) {
                Text("(${weather.lastUpdatedTime})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Text(
                if (refreshing) "Consultando o clima…" else "Clima indisponível",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Painel de filtros: o que mostrar (várias categorias) e o raio. Só aplica ao confirmar. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HomeFiltersSheet(
    initialCategories: Set<IncidentCategory>,
    initialRadiusKm: Int,
    hasUserLocation: Boolean,
    isLoggedIn: Boolean,
    previewCount: (Set<IncidentCategory>, Int) -> Int,
    onApply: (Set<IncidentCategory>, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var categories by remember { mutableStateOf(initialCategories) }
    var radius by remember { mutableIntStateOf(initialRadiusKm) }
    val count = previewCount(categories, radius)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = RcSpacing.md).padding(bottom = RcSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(RcSpacing.md)
        ) {
            Text("Filtros", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })

            Text("O que mostrar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(RcSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(RcSpacing.xs)
            ) {
                RcFilterChip("Tudo", selected = categories.isEmpty(), onClick = { categories = emptySet() })
                IncidentCategory.entries.forEach { category ->
                    RcFilterChip(
                        label = category.label,
                        selected = category in categories,
                        onClick = { categories = if (category in categories) categories - category else categories + category }
                    )
                }
            }

            Text(
                if (hasUserLocation) "Raio a partir de você" else "Raio a partir do centro de SP (sem localização)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(RcSpacing.xs)) {
                AlertRadiusOptionsKm.forEach { km -> RcFilterChip("$km km", selected = radius == km, onClick = { radius = km }) }
            }

            Text(
                if (isLoggedIn) "O raio vale também para os Vídeos e fica salvo na sua conta."
                else "O raio vale também para os Vídeos. Com conta, ele fica salvo para outros aparelhos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = RcSpacing.xs)) {
                RcTextButton("Limpar", onClick = {
                    categories = emptySet()
                    radius = DEFAULT_ALERT_RADIUS_KM
                })
                Spacer(Modifier.width(RcSpacing.xs))
                RcPrimaryButton(
                    text = when (count) {
                        0 -> "Nenhum relato com esses filtros"
                        1 -> "Mostrar 1 relato"
                        else -> "Mostrar $count relatos"
                    },
                    onClick = { onApply(categories, radius) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HomeAlertCard(incident: IncidentAlert, onOpen: () -> Unit, onConfirm: () -> Unit, onShare: () -> Unit) {
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    RcAlertCard(
        category = incident.category.label,
        tone = incident.category.tone,
        distance = incident.distanceLabel,
        title = incident.title,
        whereWhen = "${streetOf(incident.address)} · ${incident.timeAgo}",
        sources = buildList {
            add(RcSource.Resident)
            if (incident.confirmations > 0) add(RcSource.Confirmations(incident.confirmations))
        },
        onClick = onOpen,
        primaryAction = (if (incident.userConfirmed) "✓ Você viu" else "Também vi") to onConfirm,
        secondaryAction = "Compartilhar" to onShare,
        media = if (incident.media.isEmpty()) null else {
            {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(RcSpacing.xs)) {
                    itemsIndexed(incident.media) { index, media ->
                        RemoteMediaTile(url = media.url, isVideo = media.isVideo, size = 88.dp) { viewerIndex = index }
                    }
                }
            }
        }
    )
    viewerIndex?.let { start -> IncidentMediaViewer(media = incident.media, startIndex = start) { viewerIndex = null } }
}

@Composable
private fun HomeListEnd(
    isEmpty: Boolean,
    filtering: Boolean,
    radiusKm: Int,
    canGrow: Boolean,
    onGrowRadius: () -> Unit,
    onClearFilter: () -> Unit,
    onReport: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = RcSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(RcSpacing.xs)
    ) {
        Text(
            text = when {
                isEmpty && filtering -> "Nada com esse filtro nas últimas 24 h, num raio de $radiusKm km."
                isEmpty -> "Nenhum alerta nas últimas 24 h num raio de $radiusKm km. Viu algo? Avise a vizinhança."
                else -> "Isso é tudo das últimas 24 h num raio de $radiusKm km."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(RcSpacing.xs)) {
            if (isEmpty && filtering) RcTextButton("Limpar filtro", onClick = onClearFilter)
            if (canGrow) RcTextButton("Aumentar o raio", onClick = onGrowRadius)
            if (isEmpty && !filtering) RcTextButton("Relatar", onClick = onReport)
        }
    }
}

/** Compartilhar um alerta pelo seletor do Android (a pessoa escolhe o app e confirma o envio). */
private fun android.content.Context.shareIncident(incident: IncidentAlert) {
    val text = "${incident.title} — ${streetOf(incident.address)} (${incident.timeAgo}). " +
        "Relato de morador no app Rede Cidadã, não confirmado pela polícia."
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(send, "Compartilhar alerta"))
}

@Composable
private fun ReportIncidentDialog(onDismiss: () -> Unit, onSubmit: (ReportReason, String) -> Unit) {
    var reason by remember { mutableStateOf<ReportReason?>(null) }
    var details by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Denunciar relato") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    "O relato some para você na hora e a equipe analisa. Com várias denúncias, ele sai do ar para todos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ReportReason.entries.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { reason = option }
                    ) {
                        androidx.compose.material3.RadioButton(selected = reason == option, onClick = { reason = option })
                        Text(option.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(500) },
                    label = { Text("Detalhes (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                enabled = reason != null,
                onClick = { reason?.let { onSubmit(it, details.trim()) } }
            ) { Text("Enviar denúncia") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun InteractiveIncidentMapCard(
    neighborhood: String,
    incidents: List<IncidentAlert>,
    showHeatmap: Boolean,
    onToggleHeatmap: () -> Unit,
    onPinClick: (IncidentAlert) -> Unit,
    onCenterOnUser: () -> Unit,
    userLatitude: Double?,
    userLongitude: Double?,
    userAreaLabel: String?,
    userLocationVersion: Int,
    height: androidx.compose.ui.unit.Dp = 210.dp
) {
    CitizenInteractiveMapContainer(
        neighborhood = neighborhood,
        incidents = incidents,
        showHeatmap = showHeatmap,
        onToggleHeatmap = onToggleHeatmap,
        onPinClick = onPinClick,
        onCenterOnUser = onCenterOnUser,
        userLatitude = userLatitude,
        userLongitude = userLongitude,
        userAreaLabel = userAreaLabel,
        userLocationVersion = userLocationVersion,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(MaterialTheme.shapes.medium)
    )
}

/** "14:02" no fuso do aparelho (SimpleDateFormat: o app ainda roda no Android 7, sem java.time). */
private fun clock(epochMs: Long): String =
    java.text.SimpleDateFormat("HH:mm", java.util.Locale.forLanguageTag("pt-BR")).format(java.util.Date(epochMs))

/**
 * Linha do tempo do relato (Fase 2): quando foi relatado, quantas pessoas confirmaram e quando
 * foi a última, e se quem publicou avisou que acabou. Nenhum órgão público atualiza isso.
 */
@Composable
private fun IncidentTimelineCard(incident: IncidentAlert, timeline: IncidentTimeline?) {
    val confirmations = timeline?.confirmations ?: incident.confirmations
    val closed = incident.status == IncidentStatus.ENCERRADO || timeline?.status == IncidentStatus.ENCERRADO.name
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "RELATADO POR MORADOR",
                style = MaterialTheme.typography.labelSmall,
                color = RcTheme.colors.accentText,
                fontWeight = FontWeight.ExtraBold
            )
            if (incident.createdAtEpochMs > 0) {
                TimelineLine("Relatado às ${clock(incident.createdAtEpochMs)}")
            }
            TimelineLine(
                when {
                    confirmations == 0 -> "Ninguém confirmou ainda"
                    timeline?.lastConfirmedAtEpochMs != null ->
                        "$confirmations ${if (confirmations == 1) "pessoa também viu" else "pessoas também viram"} · última às ${clock(timeline.lastConfirmedAtEpochMs)}"
                    else -> "$confirmations ${if (confirmations == 1) "pessoa também viu" else "pessoas também viram"}"
                }
            )
            if (closed) {
                TimelineLine("Quem publicou avisou: não está mais acontecendo", strong = true)
            }
            Text(
                text = incident.authorityAssigned.ifBlank { "Não é enviado à polícia. Em perigo, ligue 190." },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TimelineLine(text: String, strong: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .background(if (strong) RcTheme.colors.accentText else MaterialTheme.colorScheme.outline, androidx.compose.foundation.shape.CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** Comentários reais do servidor; comentar pede login e pode ser anônimo. */
@Composable
private fun IncidentCommentsSection(
    comments: List<IncidentComment>,
    loading: Boolean,
    error: String?,
    canComment: Boolean,
    isSending: Boolean,
    defaultAnonymous: Boolean,
    onSend: (text: String, anonymous: Boolean, onSent: () -> Unit) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var anonymous by rememberSaveable { mutableStateOf(defaultAnonymous) }
    Text(
        text = if (comments.isEmpty()) "Comentários" else "Comentários (${comments.size})",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() }
    )
    when {
        loading -> Text("Carregando comentários…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        error != null -> Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        comments.isEmpty() -> Text(
            "Ninguém comentou ainda. Conte se ainda está acontecendo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        else -> comments.forEach { comment ->
            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(
                    listOfNotNull(comment.authorName, comment.createdAtEpochMs.takeIf { it > 0 }?.let { timeAgoLabel(it) }).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(comment.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
    if (canComment && error == null) {
        androidx.compose.material3.OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.take(MAX_COMMENT_LENGTH) },
            label = { Text("Escreva um comentário") },
            supportingText = { Text("Sem nomes, placas ou números de casas.") },
            minLines = 1,
            maxLines = 4,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .toggleable(value = anonymous, role = Role.Checkbox, onValueChange = { anonymous = it })
            ) {
                androidx.compose.material3.Checkbox(checked = anonymous, onCheckedChange = null)
                Spacer(Modifier.width(8.dp))
                Text("Comentar como anônimo", style = MaterialTheme.typography.bodyMedium)
            }
            RcSecondaryButton(
                text = if (isSending) "Enviando…" else "Enviar",
                onClick = { onSend(draft, anonymous) { draft = "" } },
                enabled = draft.isNotBlank() && !isSending
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IncidentDetailBottomSheet(
    incident: IncidentAlert,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onShare: () -> Unit,
    actionMessage: String?,
    onReport: (ReportReason, String, () -> Unit) -> Unit,
    onBlockAuthor: () -> Unit,
    onDeleteOwn: () -> Unit = {},
    timeline: IncidentTimeline? = null,
    comments: List<IncidentComment> = emptyList(),
    commentsLoading: Boolean = false,
    commentsError: String? = null,
    canComment: Boolean = false,
    isSendingComment: Boolean = false,
    defaultAnonymous: Boolean = true,
    onSendComment: (text: String, anonymous: Boolean, onSent: () -> Unit) -> Unit = { _, _, _ -> },
    onCloseOwn: () -> Unit = {},
    /** Só fora do Início (ex.: Vídeos): leva ao mapa com este relato aberto. */
    onShowOnMap: (() -> Unit)? = null
) {
    var showReportDialog by remember { mutableStateOf(false) }
    var showCloseDialog by remember { mutableStateOf(false) }
    if (showCloseDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text("Não está mais acontecendo?") },
            text = { Text("O relato continua no mapa até completar 24 h, marcado como encerrado, para quem passar por lá saber.") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showCloseDialog = false; onCloseOwn() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Marcar como encerrado") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showCloseDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") }
            }
        )
    }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Excluir seu relato?") },
            text = { Text("Ele some do mapa e dos vídeos para todo mundo, com fotos, vídeos e comentários. Não dá para desfazer.") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showDeleteDialog = false; onDeleteOwn() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Excluir", color = RcTheme.colors.critical) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancelar") }
            }
        )
    }
    if (showReportDialog) {
        ReportIncidentDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details -> onReport(reason, details) { showReportDialog = false } }
        )
    }
    if (showBlockDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("Bloquear quem publicou?") },
            text = { Text("Você deixa de ver todos os relatos desta pessoa. Ela não fica sabendo.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showBlockDialog = false; onBlockAuthor() }) { Text("Bloquear") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showBlockDialog = false }) { Text("Cancelar") }
            }
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = incident.category.tone.container,
                    contentColor = incident.category.tone.color
                ) {
                    Text(
                        text = incident.effectiveBadgeTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "${incident.timeAgo} • ${incident.distanceLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = incident.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold
            )

            // Detalhes são opcionais no Relatar; relatos antigos trazem "Sem descrição." do app anterior.
            if (incident.description.isNotBlank() && incident.description != "Sem descrição.") Text(
                text = incident.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            IncidentTimelineCard(incident = incident, timeline = timeline)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RcTone.INFO.container,
                border = BorderStroke(1.dp, RcTone.INFO.color.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = CitizenIcons.Shield,
                        contentDescription = null,
                        tint = RcTone.INFO.color,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Orientação de segurança",
                            style = MaterialTheme.typography.labelLarge,
                            color = RcTone.INFO.color,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = incident.aiSafetyRecommendation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (incident.media.isNotEmpty()) {
                Text(
                    text = "Fotos e vídeos (${incident.media.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                var viewerIndex by remember { mutableStateOf<Int?>(null) }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    incident.media.forEachIndexed { index, media ->
                        RemoteMediaTile(url = media.url, isVideo = media.isVideo, size = 110.dp) { viewerIndex = index }
                    }
                }
                viewerIndex?.let { start ->
                    IncidentMediaViewer(media = incident.media, startIndex = start) { viewerIndex = null }
                }
            }

            // Ações principais (TELAS §2.4): sem botão SOS colado aqui para evitar toque acidental (H5).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RcPrimaryButton(
                    text = if (incident.userConfirmed) "✓ Você viu (${incident.confirmations})" else "Também vi (${incident.confirmations})",
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f)
                )
                RcSecondaryButton(
                    text = "Compartilhar",
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                )
            }

            onShowOnMap?.let { show ->
                RcSecondaryButton(text = "Ver no mapa", onClick = show, modifier = Modifier.fillMaxWidth())
            }

            actionMessage?.let {
                Text(it, color = RcTheme.colors.critical, style = MaterialTheme.typography.bodySmall)
            }

            IncidentCommentsSection(
                comments = comments,
                loading = commentsLoading,
                error = commentsError,
                canComment = canComment,
                isSending = isSendingComment,
                defaultAnonymous = defaultAnonymous,
                onSend = onSendComment
            )

            if (incident.isOwn) {
                // Relato da própria pessoa: não faz sentido denunciar nem bloquear a si mesmo.
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (incident.fromServer && incident.status != IncidentStatus.ENCERRADO) {
                        androidx.compose.material3.TextButton(
                            onClick = { showCloseDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Não está mais acontecendo")
                        }
                    }
                    androidx.compose.material3.TextButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Excluir meu relato", color = RcTheme.colors.critical)
                    }
                }
            } else Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                androidx.compose.material3.TextButton(
                    onClick = { showReportDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Denunciar relato", color = RcTheme.colors.critical)
                }
                androidx.compose.material3.TextButton(
                    onClick = { showBlockDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Bloquear quem publicou", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

fun categoryIcon(category: IncidentCategory): androidx.compose.ui.graphics.vector.ImageVector {
    return when (category) {
        IncidentCategory.ROUBO_FURTO -> CitizenIcons.SosEmergency
        IncidentCategory.INCENDIO -> CitizenIcons.Fire
        IncidentCategory.ALAGAMENTO -> CitizenIcons.FloodWater
        IncidentCategory.TEMPESTADE -> CitizenIcons.Storm
        IncidentCategory.TRANSITO -> CitizenIcons.CarIncident
        IncidentCategory.OPERACAO_POLICIAL -> CitizenIcons.PoliceShield
        IncidentCategory.UTILIDADE_PUBLICA -> CitizenIcons.LocationPin
    }
}

@Preview(showBackground = true, heightDp = 820, name = "Home Screen - Light")
@Composable
fun PreviewCitizenHomeLight() {
    CitizenSPTheme(darkTheme = false) {
        Scaffold(
            topBar = { CitizenAppTopBar(currentScreen = "home") },
            bottomBar = {
                CitizenBottomNavBar(
                    currentScreen = "home",
                    onSelectScreen = {},
                    onOpenReportSheet = {}
                )
            }
        ) { innerPadding ->
            Surface(modifier = Modifier.padding(innerPadding)) {
                CitizenHomeScreen()
            }
        }
    }
}

@Preview(
    showBackground = true,
    heightDp = 820,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Home Screen - Dark"
)
@Composable
fun PreviewCitizenHomeDark() {
    CitizenSPTheme(darkTheme = true) {
        Scaffold(
            topBar = { CitizenAppTopBar(currentScreen = "home") },
            bottomBar = {
                CitizenBottomNavBar(
                    currentScreen = "home",
                    onSelectScreen = {},
                    onOpenReportSheet = {}
                )
            }
        ) { innerPadding ->
            Surface(modifier = Modifier.padding(innerPadding)) {
                CitizenHomeScreen()
            }
        }
    }
}
