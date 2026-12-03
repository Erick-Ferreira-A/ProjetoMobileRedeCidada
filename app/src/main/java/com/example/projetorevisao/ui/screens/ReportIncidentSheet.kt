package com.example.projetorevisao.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.example.projetorevisao.ui.designsystem.RcAccentButton
import com.example.projetorevisao.ui.designsystem.RcSecondaryButton
import com.example.projetorevisao.ui.designsystem.RcTextButton
import com.example.projetorevisao.ui.components.ReportLocationPicker
import com.example.projetorevisao.ui.components.reverseGeocode
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import com.example.projetorevisao.ui.theme.RcTheme
import com.example.projetorevisao.ui.theme.RcTone
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.projetorevisao.data.media.CameraCapture
import com.example.projetorevisao.data.media.MediaAttachment
import com.example.projetorevisao.ui.components.LocalMediaThumbnail
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.projetorevisao.ui.components.CitizenIcons
import com.example.projetorevisao.ui.theme.BrandOrange
import com.example.projetorevisao.ui.theme.CitizenSPTheme
import com.example.projetorevisao.ui.theme.CitizenStatusColors
import com.example.projetorevisao.ui.viewmodel.IncidentCategory

/** Passos do Relatar (Fase 2): o que, onde, detalhes e revisão. */
private enum class ReportStep(val title: String) {
    CATEGORY("O que está acontecendo?"),
    PLACE("Onde aconteceu?"),
    DETAILS("Conte um pouco mais"),
    REVIEW("Revise antes de publicar")
}

/** Centro de São Paulo (Praça da Sé): ponto de partida quando o GPS ainda não respondeu. */
private const val FALLBACK_LAT = -23.5505
private const val FALLBACK_LON = -46.6333

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportIncidentModalSheet(
    currentNeighborhood: String,
    defaultAnonymous: Boolean,
    onDismiss: () -> Unit,
    onSubmitReport: (
        category: IncidentCategory,
        title: String,
        description: String,
        address: String,
        isAnonymous: Boolean,
        attachments: List<Uri>,
        latitude: Double,
        longitude: Double,
        neighborhood: String
    ) -> Unit,
    isLoggedIn: Boolean = true,
    onRequestLogin: () -> Unit = {},
    /** Enquanto envia, o sheet fica aberto com o botão carregando; o app fecha quando terminar. */
    isSubmitting: Boolean = false,
    startLatitude: Double? = null,
    startLongitude: Double? = null
) {
    // Durante o envio o sheet não fecha por gesto (o estado é lembrado, então lê o valor atual).
    val submittingNow by rememberUpdatedState(isSubmitting)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !submittingNow })
    var step by rememberSaveable { mutableStateOf(ReportStep.CATEGORY) }
    var selectedCategory by rememberSaveable { mutableStateOf<IncidentCategory?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    // true depois que a pessoa edita o local: o endereço automático não sobrescreve o que ela digitou.
    var addressEditedByHand by rememberSaveable { mutableStateOf(false) }
    var neighborhood by rememberSaveable { mutableStateOf(currentNeighborhood) }
    var pickedLat by rememberSaveable { mutableStateOf(startLatitude ?: FALLBACK_LAT) }
    var pickedLon by rememberSaveable { mutableStateOf(startLongitude ?: FALLBACK_LON) }
    var recenterKey by rememberSaveable { mutableIntStateOf(0) }
    var isLookingUpAddress by remember { mutableStateOf(false) }
    var isAnonymous by rememberSaveable { mutableStateOf(defaultAnonymous) }
    var triedNext by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var attachments by remember { mutableStateOf(listOf<Uri>()) }
    val hasDraft = selectedCategory != null || title.isNotBlank() || description.isNotBlank() || attachments.isNotEmpty()
    fun requestClose() {
        when {
            isSubmitting -> Unit
            hasDraft -> showDiscardDialog = true
            else -> onDismiss()
        }
    }

    // Endereço aproximado (rua e bairro) a cada parada do mapa, com uma pequena espera.
    LaunchedEffect(pickedLat, pickedLon) {
        if (addressEditedByHand) return@LaunchedEffect
        delay(600)
        isLookingUpAddress = true
        val place = reverseGeocode(context, pickedLat, pickedLon)
        isLookingUpAddress = false
        if (place != null && !addressEditedByHand) {
            // Só preenche com nome de rua; sem rua, a pessoa escreve um ponto de referência.
            place.street?.takeIf { it.isNotBlank() }?.let { address = it }
            place.neighborhood?.takeIf { it.isNotBlank() }?.let { neighborhood = it }
        }
    }

    // Seletor de fotos do Android: não precisa de permissão de armazenamento.
    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MediaAttachment.MAX_ATTACHMENTS)
    ) { picked ->
        attachments = (attachments + picked).distinct().take(MediaAttachment.MAX_ATTACHMENTS)
    }

    // --- Câmera do aparelho (foto ou vídeo), com permissão pedida na hora do uso ---
    var cameraMessage by remember { mutableStateOf<String?>(null) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraAction by remember { mutableStateOf<String?>(null) } // "photo" ou "video"

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCaptureUri
        if (saved && uri != null) attachments = (attachments + uri).take(MediaAttachment.MAX_ATTACHMENTS)
        pendingCaptureUri = null
    }
    val captureVideo = rememberLauncherForActivityResult(CameraCapture.LimitedVideoCapture()) { saved ->
        val uri = pendingCaptureUri
        if (saved && uri != null) attachments = (attachments + uri).take(MediaAttachment.MAX_ATTACHMENTS)
        pendingCaptureUri = null
    }

    fun openCamera(action: String) {
        cameraMessage = null
        try {
            if (action == "photo") {
                val uri = CameraCapture.newPhotoUri(context)
                pendingCaptureUri = uri
                takePicture.launch(uri)
            } else {
                val uri = CameraCapture.newVideoUri(context)
                pendingCaptureUri = uri
                captureVideo.launch(uri)
            }
        } catch (_: ActivityNotFoundException) {
            cameraMessage = "Este aparelho não tem um app de câmera disponível."
        }
    }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingCameraAction
        pendingCameraAction = null
        if (granted && action != null) {
            openCamera(action)
        } else if (!granted) {
            cameraMessage = "Sem acesso à câmera não dá para tirar foto pelo app. Você pode liberar nas configurações ou escolher da galeria."
        }
    }

    fun requestCamera(action: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera(action)
        } else {
            pendingCameraAction = action
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    val titleError = triedNext && step == ReportStep.DETAILS && title.isBlank()
    val addressError = triedNext && step == ReportStep.PLACE && address.isBlank()

    fun goNext() {
        triedNext = true
        when (step) {
            ReportStep.CATEGORY -> if (selectedCategory != null) { step = ReportStep.PLACE; triedNext = false }
            ReportStep.PLACE -> if (address.isNotBlank()) { step = ReportStep.DETAILS; triedNext = false }
            ReportStep.DETAILS -> if (title.isNotBlank()) { step = ReportStep.REVIEW; triedNext = false }
            ReportStep.REVIEW -> {
                val category = selectedCategory ?: return
                onSubmitReport(
                    category, title.trim(), description.trim(), address.trim(), isAnonymous, attachments,
                    pickedLat, pickedLon, neighborhood.trim()
                )
            }
        }
    }

    fun goBack() {
        triedNext = false
        step = ReportStep.entries[(step.ordinal - 1).coerceAtLeast(0)]
    }

    ModalBottomSheet(
        onDismissRequest = ::requestClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), enabled = step != ReportStep.PLACE)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!isLoggedIn) {
                // Login antes de começar: assim ninguém perde o que escreveu.
                LoginBeforeReporting(onRequestLogin = onRequestLogin, onDismiss = onDismiss)
                return@Column
            }

            Column {
                Text(
                    // 3 passos e a revisão (a revisão não conta como passo).
                    text = if (step == ReportStep.REVIEW) "Revisão" else "Passo ${step.ordinal + 1} de 3",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.semantics { heading() }
                )
            }

            when (step) {
                ReportStep.CATEGORY -> {
                    Text(
                        "O relato fica visível por 24 horas para quem usa o app na região. Não é enviado à polícia: em perigo, ligue 190.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CategoryGrid(selected = selectedCategory, onSelect = { selectedCategory = it; triedNext = false })
                    if (triedNext && selectedCategory == null) {
                        Text("Escolha o tipo de ocorrência.", color = RcTheme.colors.critical, style = MaterialTheme.typography.bodySmall)
                    }
                }

                ReportStep.PLACE -> {
                    Text(
                        "Arraste o mapa até o ponto onde aconteceu. Mostramos só a rua e o bairro, nunca o número.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().height(260.dp)
                    ) {
                        ReportLocationPicker(
                            startLatitude = startLatitude ?: FALLBACK_LAT,
                            startLongitude = startLongitude ?: FALLBACK_LON,
                            recenterKey = recenterKey,
                            onCenterChanged = { lat, lon -> pickedLat = lat; pickedLon = lon },
                            modifier = Modifier.fillMaxWidth().height(260.dp)
                        )
                    }
                    if (startLatitude == null || startLongitude == null) {
                        Text(
                            "Ainda não sabemos onde você está. O mapa abriu no centro de São Paulo: arraste até o lugar certo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        RcTextButton("Voltar para minha localização", onClick = { recenterKey++ })
                    }
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it.take(200); addressEditedByHand = true },
                        label = { Text("Rua ou ponto de referência") },
                        leadingIcon = { Icon(CitizenIcons.LocationPin, contentDescription = null, tint = RcTheme.colors.accentText) },
                        isError = addressError,
                        supportingText = {
                            Text(
                                when {
                                    addressError -> "Informe a rua ou um ponto de referência."
                                    isLookingUpAddress -> "Buscando o nome da rua…"
                                    neighborhood.isNotBlank() -> "Bairro: $neighborhood · sem número de casa."
                                    else -> "Sem número de casa. Ex.: Rua Direita, perto da estação."
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                ReportStep.DETAILS -> {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(120) },
                        label = { Text("Título curto") },
                        placeholder = { Text("Ex.: Semáforo apagado no cruzamento") },
                        isError = titleError,
                        supportingText = if (titleError) { { Text("Informe um título curto para o relato.") } } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(2000) },
                        label = { Text("Detalhes (opcional)") },
                        placeholder = { Text("Sentido da via, há quanto tempo, o que evitar…") },
                        supportingText = { Text("Não escreva nomes, placas nem números de casas.") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    AttachmentsSection(
                        attachments = attachments,
                        onRemove = { attachments = attachments - it },
                        onPhoto = { requestCamera("photo") },
                        onVideo = { requestCamera("video") },
                        onGallery = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }
                    )
                    cameraMessage?.let { Text(it, color = RcTheme.colors.critical, style = MaterialTheme.typography.bodySmall) }
                    AnonymousCard(isAnonymous = isAnonymous, onChange = { isAnonymous = it })
                }

                ReportStep.REVIEW -> ReviewSummary(
                    category = selectedCategory,
                    title = title,
                    description = description,
                    place = listOf(address, neighborhood).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                    attachments = attachments.size,
                    isAnonymous = isAnonymous,
                    onEdit = { target -> triedNext = false; step = target }
                )
            }

            // Navegação: voltar à esquerda; avançar/publicar à direita (laranja com texto escuro, guia §2.3).
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (step != ReportStep.CATEGORY) {
                    RcSecondaryButton("Voltar", onClick = ::goBack, enabled = !isSubmitting, modifier = Modifier.weight(1f))
                }
                RcAccentButton(
                    text = when {
                        step != ReportStep.REVIEW -> "Continuar"
                        isSubmitting -> "Publicando…"
                        else -> "Publicar relato"
                    },
                    onClick = ::goNext,
                    loading = isSubmitting,
                    modifier = Modifier.weight(if (step == ReportStep.CATEGORY) 1f else 1.4f).heightIn(min = 56.dp)
                )
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Descartar relato?") },
            text = { Text("Você já preencheu parte do relato. Se fechar agora, esse rascunho será perdido.") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onDismiss() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Descartar", color = RcTheme.colors.critical)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Continuar") }
            }
        )
    }
}

@Composable
private fun LoginBeforeReporting(onRequestLogin: () -> Unit, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Entre para relatar",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            "Para publicar, é preciso ter conta. Seu relato continua anônimo para as outras pessoas se você quiser.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        RcAccentButton("Entrar ou criar conta", onClick = onRequestLogin, modifier = Modifier.fillMaxWidth())
        RcTextButton("Agora não", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

private fun iconFor(category: IncidentCategory): ImageVector = when (category) {
    IncidentCategory.ROUBO_FURTO -> CitizenIcons.SosEmergency
    IncidentCategory.INCENDIO -> CitizenIcons.Fire
    IncidentCategory.ALAGAMENTO -> CitizenIcons.FloodWater
    IncidentCategory.TEMPESTADE -> CitizenIcons.Storm
    IncidentCategory.TRANSITO -> CitizenIcons.CarIncident
    IncidentCategory.OPERACAO_POLICIAL -> CitizenIcons.PoliceShield
    IncidentCategory.UTILIDADE_PUBLICA -> CitizenIcons.LocationPin
}

/** Grade 2 colunas com cartões grandes (≥ 64 dp): mais fácil acertar com o dedo do que chips. */
@Composable
private fun CategoryGrid(selected: IncidentCategory?, onSelect: (IncidentCategory) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IncidentCategory.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { category ->
                    val isSelected = category == selected
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) category.tone.container else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) category.tone.color else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(category) })
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(iconFor(category), contentDescription = null, tint = category.tone.color, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                category.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AttachmentsSection(
    attachments: List<Uri>,
    onRemove: (Uri) -> Unit,
    onPhoto: () -> Unit,
    onVideo: () -> Unit,
    onGallery: () -> Unit
) {
    val context = LocalContext.current
    Text(
        text = "Fotos e vídeos (${attachments.size}/${MediaAttachment.MAX_ATTACHMENTS})",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold
    )
    if (attachments.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(attachments, key = { it.toString() }) { uri ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LocalMediaThumbnail(uri = uri, isVideo = MediaAttachment.isVideo(context, uri), size = 76.dp)
                    TextButton(onClick = { onRemove(uri) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Remover") }
                }
            }
        }
    }
    val canAddMore = attachments.size < MediaAttachment.MAX_ATTACHMENTS
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        AttachButton("Foto", CitizenIcons.Camera, enabled = canAddMore, modifier = Modifier.weight(1f), onClick = onPhoto)
        AttachButton("Vídeo", CitizenIcons.Reels, enabled = canAddMore, modifier = Modifier.weight(1f), onClick = onVideo)
        AttachButton("Galeria", CitizenIcons.PhotoLibrary, enabled = canAddMore, modifier = Modifier.weight(1f), onClick = onGallery)
    }
}

@Composable
private fun AnonymousCard(isAnonymous: Boolean, onChange: (Boolean) -> Unit) {
    // Contraste: container suave + texto do tema (nunca cor de destaque sobre ela mesma).
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isAnonymous) RcTone.SAFE.container else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (isAnonymous) RcTone.SAFE.color.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isAnonymous, role = Role.Switch, onValueChange = onChange)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (isAnonymous) CitizenIcons.VisibilityOff else CitizenIcons.Person,
                contentDescription = null,
                tint = if (isAnonymous) RcTone.SAFE.color else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (isAnonymous) "Publicar como anônimo" else "Publicar com meu nome",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "No modo anônimo, seu nome não aparece para outras pessoas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Switch(
                checked = isAnonymous,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.surface, checkedTrackColor = RcTone.SAFE.color)
            )
        }
    }
}

@Composable
private fun ReviewSummary(
    category: IncidentCategory?,
    title: String,
    description: String,
    place: String,
    attachments: Int,
    isAnonymous: Boolean,
    onEdit: (ReportStep) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ReviewRow("Tipo", category?.label.orEmpty()) { onEdit(ReportStep.CATEGORY) }
            ReviewRow("Local", place) { onEdit(ReportStep.PLACE) }
            ReviewRow("Título", title) { onEdit(ReportStep.DETAILS) }
            if (description.isNotBlank()) ReviewRow("Detalhes", description) { onEdit(ReportStep.DETAILS) }
            ReviewRow("Anexos", if (attachments == 0) "Nenhum" else "$attachments foto(s) ou vídeo(s)") { onEdit(ReportStep.DETAILS) }
            ReviewRow("Autoria", if (isAnonymous) "Anônimo" else "Com seu nome") { onEdit(ReportStep.DETAILS) }
        }
    }
    Text(
        "Fica no mapa por 24 horas. Você pode excluir ou marcar como encerrado quando quiser.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ReviewRow(label: String, value: String, onEdit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Editar $label" }) { Text("Editar") }
    }
}

@Composable
private fun AttachButton(label: String, icon: ImageVector, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = RcTheme.colors.accentText, modifier = Modifier.size(20.dp))
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ReportIncidentModalSheetPreview() {
    CitizenSPTheme {
        ReportIncidentModalSheet(
            currentNeighborhood = "Vila Mariana",
            defaultAnonymous = true,
            onDismiss = {},
            onSubmitReport = { _, _, _, _, _, _, _, _, _ -> }
        )
    }
}
