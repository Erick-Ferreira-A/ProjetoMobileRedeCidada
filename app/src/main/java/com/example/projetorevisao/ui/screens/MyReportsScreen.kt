package com.example.projetorevisao.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.projetorevisao.data.remote.MyIncident
import com.example.projetorevisao.ui.designsystem.RcSecondaryButton
import com.example.projetorevisao.ui.theme.RcTheme
import com.example.projetorevisao.ui.viewmodel.CitizenViewModel
import com.example.projetorevisao.ui.viewmodel.IncidentStatus
import com.example.projetorevisao.ui.viewmodel.toIncidentAlert

/**
 * "Meus relatos" (Perfil): só os relatos da pessoa nas últimas 24 h, como no mapa.
 * Junta o que antes seria "Avaliações": confirmações, comentários e denúncias recebidas.
 */
@Composable
fun MyReportsScreen(viewModel: CitizenViewModel, onShowOnMap: (String) -> Unit) {
    LaunchedEffect(viewModel.isLoggedIn) { viewModel.loadMyIncidents() }
    var confirmDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmCloseId by rememberSaveable { mutableStateOf<String?>(null) }
    val items = viewModel.myIncidents

    Box(Modifier.fillMaxSize()) {
        when {
            viewModel.myIncidentsLoading && items.isEmpty() ->
                CircularProgressIndicator(Modifier.align(Alignment.Center))

            viewModel.myIncidentsError != null && items.isEmpty() -> Column(
                Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(viewModel.myIncidentsError.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                RcSecondaryButton("Tentar de novo", onClick = viewModel::loadMyIncidents)
            }

            items.isEmpty() -> Column(
                Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Nenhum relato seu nas últimas 24 h.", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Os relatos ficam no mapa por 24 horas. Depois disso somem para todo mundo, inclusive daqui.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        "Últimas 24 h · depois disso o relato some para todos, inclusive para você.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(items, key = { it.incident.id }) { mine ->
                    MyReportCard(
                        mine = mine,
                        onShowOnMap = { onShowOnMap(mine.incident.id) },
                        onClose = { confirmCloseId = mine.incident.id },
                        onDelete = { confirmDeleteId = mine.incident.id }
                    )
                }
            }
        }
    }

    confirmDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text("Excluir seu relato?") },
            text = { Text("Ele some do mapa e dos vídeos para todo mundo, com fotos, vídeos e comentários. Não dá para desfazer.") },
            confirmButton = {
                TextButton(onClick = { confirmDeleteId = null; viewModel.deleteOwnIncident(id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Excluir", color = RcTheme.colors.critical)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteId = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") } }
        )
    }
    confirmCloseId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmCloseId = null },
            title = { Text("Não está mais acontecendo?") },
            text = { Text("O relato continua no mapa até completar 24 h, marcado como encerrado, para quem passar por lá saber.") },
            confirmButton = {
                TextButton(onClick = { confirmCloseId = null; viewModel.closeOwnIncident(id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Marcar como encerrado")
                }
            },
            dismissButton = { TextButton(onClick = { confirmCloseId = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun MyReportCard(mine: MyIncident, onShowOnMap: () -> Unit, onClose: () -> Unit, onDelete: () -> Unit) {
    val alert = mine.incident.toIncidentAlert()
    val closed = alert?.status == IncidentStatus.ENCERRADO
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                listOfNotNull(alert?.category?.label?.uppercase(), alert?.timeAgo).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                mine.incident.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            Text(mine.incident.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // O que antes seria "Avaliações": a resposta da comunidade ao relato.
            Text(
                "${mine.incident.confirmations} \"Também vi\" · ${mine.incident.commentsCount} comentário(s) · ${mine.reportsReceived} denúncia(s)",
                style = MaterialTheme.typography.bodyMedium
            )
            if (closed) {
                Text("Marcado como encerrado por você.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (mine.hiddenByReports) {
                Text(
                    "Oculto para os outros depois de várias denúncias. A equipe vai revisar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RcTheme.colors.critical
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                if (!mine.hiddenByReports) TextButton(onClick = onShowOnMap, modifier = Modifier.heightIn(min = 48.dp)) { Text("Ver no mapa") }
                if (!closed) TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) { Text("Encerrar") }
                TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) { Text("Excluir", color = RcTheme.colors.critical) }
            }
        }
    }
}
