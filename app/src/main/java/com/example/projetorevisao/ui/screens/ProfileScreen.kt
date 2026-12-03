package com.example.projetorevisao.ui.screens

import androidx.compose.runtime.LaunchedEffect
import com.example.projetorevisao.ui.viewmodel.timeAgoLabel
import com.example.projetorevisao.data.remote.TrustSummary
import android.content.res.Configuration
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.projetorevisao.data.remote.ExternalApiConnectionStatus
import com.example.projetorevisao.data.session.LocalProfileStore
import com.example.projetorevisao.data.session.SessionManager
import com.example.projetorevisao.data.session.ageFromBirthDate
import com.example.projetorevisao.ui.components.CitizenIcons
import com.example.projetorevisao.ui.components.LegalLinks
import com.example.projetorevisao.ui.designsystem.RcPrimaryButton
import com.example.projetorevisao.ui.designsystem.RcSecondaryButton
import com.example.projetorevisao.ui.designsystem.RcSource
import com.example.projetorevisao.ui.designsystem.RcSourceBadge
import com.example.projetorevisao.ui.theme.CitizenSPTheme
import com.example.projetorevisao.ui.theme.RcSpacing
import com.example.projetorevisao.ui.theme.RcTheme
import com.example.projetorevisao.ui.theme.RcTone
import com.example.projetorevisao.ui.viewmodel.AuthViewModel
import com.example.projetorevisao.ui.viewmodel.CitizenViewModel
import com.example.projetorevisao.ui.viewmodel.rememberCitizenViewModel

/** Faixas do score de confiabilidade (0 a 1000). */
internal data class TrustLevel(val label: String, val tone: RcTone, val explanation: String)

/**
 * Faixas do LEVANTAMENTO_V2 §A5 (as mesmas do servidor, `TrustScoreService.levelOf`).
 * As explicações dizem só o que o app faz de verdade com o score.
 */
internal fun trustLevelOf(score: Int): TrustLevel = when {
    score >= 850 -> TrustLevel("Referência", RcTone.SAFE, "Seus relatos ganham mais peso na ordem do Início e dos Vídeos.")
    score >= 600 -> TrustLevel("Confiável", RcTone.SAFE, "Seus relatos ganham um pouco mais de peso na ordem do Início e dos Vídeos.")
    score >= 300 -> TrustLevel("Novo", RcTone.INFO, "Relatos que outras pessoas confirmam aumentam seu score.")
    else -> TrustLevel("Em revisão", RcTone.WARNING, "Seus relatos pesam menos na ordem e não viram alerta vermelho no resumo do Início.")
}

/**
 * Perfil (docs/design/TELAS.md §2.8): quem sou, minha confiabilidade e o que o app sabe de mim.
 * Visitante vê o convite para entrar; com conta, editar perfil, score, preferências e conta.
 */
@Composable
fun CitizenProfileScreen(
    viewModel: CitizenViewModel = rememberCitizenViewModel(),
    authViewModel: AuthViewModel = remember { AuthViewModel() },
    onRequestLogin: () -> Unit = {},
    onLoggedOut: () -> Unit = {},
    onEditProfile: () -> Unit = {},
    onOpenGuardians: () -> Unit = {},
    onOpenMyReports: () -> Unit = {},
    onComingSoon: (String) -> Unit = {}
) {
    val context = LocalContext.current
    LocalProfileStore.init(context)
    val local by LocalProfileStore.profile.collectAsState()
    val session by SessionManager.session.collectAsState()
    val loggedIn = viewModel.isLoggedIn
    var showSources by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val name = local.displayName.ifBlank { viewModel.currentUserName?.ifBlank { null } ?: if (loggedIn) "Sua conta" else "Visitante" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = RcSpacing.md, end = RcSpacing.md, top = RcSpacing.xs, bottom = RcSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(RcSpacing.md)
    ) {
        // 1. Quem sou.
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Avatar(name = name, avatarPath = local.avatarPath, size = 72)
                Spacer(Modifier.width(RcSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val subtitle = when {
                        !loggedIn -> "Entre para relatar, confirmar relatos e ter guardiões."
                        else -> listOfNotNull(
                            ageFromBirthDate(local.birthDate)?.let { "$it anos" },
                            local.district.ifBlank { session?.neighborhood?.substringBefore(",") }?.ifBlank { null },
                            viewModel.currentUserEmail
                        ).joinToString(" · ")
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item(key = "account-action") {
            if (loggedIn) {
                RcSecondaryButton("Editar perfil", onClick = onEditProfile, modifier = Modifier.fillMaxWidth())
            } else {
                RcPrimaryButton("Entrar ou criar conta", onClick = onRequestLogin, modifier = Modifier.fillMaxWidth())
            }
        }

        // 2. Confiabilidade: número, faixa, por que mudou e como funciona (calculado no servidor).
        item(key = "trust") {
            LaunchedEffect(loggedIn) { viewModel.loadTrust() }
            TrustScoreCard(
                summary = viewModel.trustSummary,
                error = viewModel.trustError,
                loggedIn = loggedIn,
                onRequestLogin = onRequestLogin,
                onRetry = viewModel::loadTrust
            )
        }

        // 3. Atalhos.
        item(key = "shortcuts") {
            SectionCard {
                ProfileRow(CitizenIcons.Groups, "Guardiões", "Quem recebe seu aviso de SOS") { onOpenGuardians() }
                ProfileRow(CitizenIcons.LocationPin, "Meus relatos", "Os que você publicou nas últimas 24 h") {
                    if (loggedIn) onOpenMyReports() else onRequestLogin()
                }
            }
        }

        // 4. Preferências.
        item(key = "prefs") {
            SectionCard(title = "Preferências") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = RcSpacing.md, vertical = RcSpacing.sm)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Publicar como anônimo", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("Já vem marcado ao relatar. Seu nome não aparece para outras pessoas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(RcSpacing.sm))
                    Switch(checked = viewModel.anonymousReportingDefault, onCheckedChange = { viewModel.toggleAnonymousDefault(it) })
                }
            }
        }

        // 5. Privacidade e dados.
        item(key = "privacy") {
            SectionCard(title = "Privacidade e dados") {
                ProfileRow(CitizenIcons.CloudSync, "Fontes de dados", "De onde vêm as informações do app", trailing = if (showSources) "Ocultar" else "Ver") { showSources = !showSources }
            }
        }
        if (showSources) {
            items(viewModel.integratedApis, key = { it.id }) { api -> DataSourceRow(api) }
        }

        // 6. Conta.
        item(key = "account") {
            SectionCard(title = "Conta") {
                if (loggedIn) {
                    ProfileRow(CitizenIcons.ArrowBack, "Sair da conta", "Encerra a sessão neste aparelho") {
                        showLogoutDialog = true
                    }
                    RowDivider()
                    ProfileRow(CitizenIcons.Lock, "Excluir minha conta", "Apaga conta, guardiões e alertas SOS do servidor", danger = true) {
                        authViewModel.clearError()
                        showDeleteDialog = true
                    }
                } else {
                    ProfileRow(CitizenIcons.Person, "Entrar ou criar conta", "Você está usando o app sem conta") { onRequestLogin() }
                }
                Box(Modifier.padding(horizontal = RcSpacing.sm)) { LegalLinks(showDeletion = loggedIn) }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sair da conta?") },
            text = {
                Text(
                    "Sua sessão será encerrada e os dados de edição de perfil salvos só neste aparelho (foto, telefone e endereço) serão removidos."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    LocalProfileStore.clear(context)
                    authViewModel.logout(onLoggedOut)
                }) { Text("Sair") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            authViewModel = authViewModel,
            onDismiss = { showDeleteDialog = false },
            onDeleted = {
                showDeleteDialog = false
                LocalProfileStore.clear(context)
                onLoggedOut()
            }
        )
    }
}

/** Foto do perfil ou iniciais. */
@Composable
internal fun Avatar(name: String, avatarPath: String?, size: Int) {
    val bitmap = remember(avatarPath) {
        avatarPath?.let { path -> runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
    }
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = "Foto do perfil", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            val initials = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "?" }
            Text(initials, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun TrustScoreCard(
    summary: TrustSummary?,
    error: String?,
    loggedIn: Boolean,
    onRequestLogin: () -> Unit,
    onRetry: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(RcSpacing.md), verticalArrangement = Arrangement.spacedBy(RcSpacing.xs)) {
            Text(
                "Sua confiabilidade",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() }
            )
            when {
                !loggedIn -> {
                    Text(
                        "Entre para acompanhar como a comunidade confirma os relatos que você publica.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    RcSecondaryButton("Entrar", onClick = onRequestLogin)
                    return@Column
                }
                summary == null && error != null -> {
                    Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    RcSecondaryButton("Tentar de novo", onClick = onRetry)
                    return@Column
                }
                summary == null -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    return@Column
                }
            }
            val score = summary!!.score
            val level = trustLevelOf(score)
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text("$score", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSurface)
                Text(" de 1000", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                Spacer(Modifier.weight(1f))
                Surface(shape = CircleShape, color = level.tone.container, contentColor = level.tone.color) {
                    Text(level.label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            LinearProgressIndicator(
                progress = { (score / 1000f).coerceIn(0f, 1f) },
                color = level.tone.color,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
            )
            Text(level.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Por que mudou: os últimos acontecimentos, com os pontos.
            Text(
                "Por que mudou",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = RcSpacing.xs).semantics { heading() }
            )
            if (summary.events.isEmpty()) {
                Text(
                    "Nada ainda. Toda conta começa em 500. Quando outras pessoas confirmarem um relato seu, aparece aqui.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                summary.events.take(5).forEach { event ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(event.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(timeAgoLabel(event.createdAtEpochMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            if (event.points > 0) "+${event.points}" else "${event.points}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (event.points >= 0) RcTone.SAFE.color else RcTone.WARNING.color
                        )
                    }
                }
            }

            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (expanded) "Ocultar como funciona" else "Como funciona", style = MaterialTheme.typography.labelLarge)
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Toda conta começa em 500, numa escala de 0 a 1000. O cálculo é feito pelo servidor, com regras fixas.",
                        "+5 quando outra pessoa marca \"Também vi\" num relato seu (até 10 pessoas por relato).",
                        "+15 quando um relato seu chega a 3 confirmações.",
                        "−60 quando a moderação remove um relato seu que foi denunciado.",
                        "+10 quando a moderação dá razão a uma denúncia sua; −10 quando não dá.",
                        "Faixas: Em revisão (até 299), Novo (300 a 599), Confiável (600 a 849), Referência (850 ou mais)."
                    ).forEach { line ->
                        Row {
                            Text("•  ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(RcSpacing.xs)) {
        if (title != null) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.semantics { heading() })
        }
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) { Column { content() } }
    }
}

@Composable
private fun RowDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(start = 56.dp))

@Composable
private fun ProfileRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: RcSource? = null,
    trailing: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val color = if (danger) RcTheme.colors.critical else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = RcSpacing.md, vertical = RcSpacing.sm)
    ) {
        Icon(icon, contentDescription = null, tint = if (danger) color else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(RcSpacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = color)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (badge != null) RcSourceBadge(badge)
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun DataSourceRow(api: ExternalApiConnectionStatus) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(RcSpacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(api.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(api.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            RcSourceBadge(RcSource.Official(api.provider))
            Text(api.featuresProvided, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DeleteAccountDialog(authViewModel: AuthViewModel, onDismiss: () -> Unit, onDeleted: () -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!authViewModel.isLoading) onDismiss() },
        title = { Text("Excluir conta?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Sua conta, seus guardiões e seus alertas SOS serão apagados do servidor. Isso não pode ser desfeito. " +
                        "Relatos que você já publicou continuam visíveis, sem seu nome."
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Digite sua senha") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                authViewModel.errorMessage?.let {
                    Text(it, color = RcTheme.colors.critical, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !authViewModel.isLoading && password.isNotEmpty(),
                onClick = { authViewModel.deleteAccount(password, onDeleted) }
            ) {
                Text(if (authViewModel.isLoading) "Excluindo…" else "Excluir definitivamente", color = RcTheme.colors.critical)
            }
        },
        dismissButton = {
            TextButton(enabled = !authViewModel.isLoading, onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Preview(showBackground = true, name = "Perfil · claro")
@Composable
fun PreviewCitizenProfileLight() {
    CitizenSPTheme(darkTheme = false) { CitizenProfileScreen() }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Perfil · escuro")
@Composable
fun PreviewCitizenProfileDark() {
    CitizenSPTheme(darkTheme = true) { CitizenProfileScreen() }
}
