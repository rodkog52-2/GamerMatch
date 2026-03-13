package com.gamermatch.app.ui.matchdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.gamermatch.app.data.model.Match

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailScreen(
    onBack: () -> Unit,
    viewModel: MatchDetailViewModel = hiltViewModel()
) {
    val match by viewModel.match.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentUid = viewModel.uid

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Match Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val m = match
        if (m == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header card
                MatchHeaderCard(m)

                Spacer(modifier = Modifier.height(16.dp))

                // Status-dependent actions
                when {
                    // Pending — opponent can accept/decline
                    m.status == Match.STATUS_PENDING && m.opponentId == currentUid -> {
                        PendingActions(
                            isLoading = isLoading,
                            onAccept = viewModel::acceptMatch,
                            onDecline = viewModel::declineMatch
                        )
                    }
                    // Pending — challenger sees waiting message
                    m.status == Match.STATUS_PENDING && m.challengerId == currentUid -> {
                        InfoMessage("Waiting for ${m.opponentName} to respond...")
                    }
                    // Accepted, no score reported yet — either player can report
                    m.status == Match.STATUS_ACCEPTED && m.reportedBy == null -> {
                        ReportScoreSection(
                            match = m,
                            isLoading = isLoading,
                            onReport = viewModel::reportScore
                        )
                    }
                    // Score reported, waiting for other player to confirm
                    m.status == Match.STATUS_ACCEPTED && m.reportedBy != null && m.reportedBy != currentUid -> {
                        ScoreReportedSection(
                            match = m,
                            isLoading = isLoading,
                            onConfirm = viewModel::confirmResult,
                            onDispute = viewModel::disputeResult
                        )
                    }
                    // Score reported by this user, waiting for opponent
                    m.status == Match.STATUS_ACCEPTED && m.reportedBy == currentUid -> {
                        ScoreSummary(m)
                        Spacer(modifier = Modifier.height(12.dp))
                        InfoMessage("Waiting for the other player to confirm...")
                    }
                    // Completed
                    m.status == Match.STATUS_COMPLETED -> {
                        ScoreSummary(m)
                        Spacer(modifier = Modifier.height(12.dp))
                        InfoMessage("Match completed!")
                    }
                    // Declined
                    m.status == Match.STATUS_DECLINED -> {
                        InfoMessage("This match was declined.")
                    }
                    // Disputed
                    m.status == Match.STATUS_DISPUTED -> {
                        ScoreSummary(m)
                        Spacer(modifier = Modifier.height(12.dp))
                        InfoMessage("This result has been disputed.")
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchHeaderCard(match: Match) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = match.challengerName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "VS",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Text(
                text = match.opponentName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Status: ${match.status.replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PendingActions(
    isLoading: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onDecline,
            enabled = !isLoading,
            modifier = Modifier.weight(1f)
        ) {
            Text("Decline")
        }
        Button(
            onClick = onAccept,
            enabled = !isLoading,
            modifier = Modifier.weight(1f)
        ) {
            Text("Accept")
        }
    }
}

@Composable
private fun ReportScoreSection(
    match: Match,
    isLoading: Boolean,
    onReport: (winnerId: String, challengerScore: Int, opponentScore: Int) -> Unit
) {
    var challengerScore by rememberSaveable { mutableStateOf("") }
    var opponentScore by rememberSaveable { mutableStateOf("") }
    var selectedWinner by rememberSaveable { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Report Score",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text("Who won?", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = selectedWinner == match.challengerId,
                    onClick = { selectedWinner = match.challengerId }
                )
                Text(match.challengerName)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = selectedWinner == match.opponentId,
                    onClick = { selectedWinner = match.opponentId }
                )
                Text(match.opponentName)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = challengerScore,
                    onValueChange = { challengerScore = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text(match.challengerName) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = opponentScore,
                    onValueChange = { opponentScore = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text(match.opponentName) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val cScore = challengerScore.toIntOrNull() ?: 0
                    val oScore = opponentScore.toIntOrNull() ?: 0
                    onReport(selectedWinner, cScore, oScore)
                },
                enabled = selectedWinner.isNotBlank() && !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Submit Score")
                }
            }
        }
    }
}

@Composable
private fun ScoreReportedSection(
    match: Match,
    isLoading: Boolean,
    onConfirm: () -> Unit,
    onDispute: () -> Unit
) {
    ScoreSummary(match)
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = "Do you agree with this result?",
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onDispute,
            enabled = !isLoading,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            )
        ) {
            Text("Dispute")
        }
        Button(
            onClick = onConfirm,
            enabled = !isLoading,
            modifier = Modifier.weight(1f)
        ) {
            Text("Confirm")
        }
    }
}

@Composable
private fun ScoreSummary(match: Match) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Score",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = match.challengerName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (match.winnerId == match.challengerId) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = "${match.challengerScore ?: "-"}",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (match.winnerId == match.challengerId) {
                        Text("WINNER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Text(
                    text = "-",
                    style = MaterialTheme.typography.headlineLarge
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = match.opponentName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (match.winnerId == match.opponentId) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = "${match.opponentScore ?: "-"}",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (match.winnerId == match.opponentId) {
                        Text("WINNER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
