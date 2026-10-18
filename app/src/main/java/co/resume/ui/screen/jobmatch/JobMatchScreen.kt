package co.resume.ui.screen.jobmatch

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.resume.ui.component.AppButton
import co.resume.ui.component.AppCard
import co.resume.ui.component.AppTextField
import co.resume.ui.component.GradientProgressBar
import co.resume.ui.viewmodel.JobMatchViewModel
import co.resumeai.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JobMatchScreen(
    onBack: () -> Unit,
    onApplied: (resumeId: Long) -> Unit,
    viewModel: JobMatchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val genericError = stringResource(R.string.job_match_error)
    val notConfigured = stringResource(R.string.job_match_not_configured)
    val copySuffix = stringResource(R.string.job_match_copy_suffix)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.job_match_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                stringResource(R.string.job_match_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppTextField(
                value = state.jobDescription,
                onValueChange = viewModel::setJobDescription,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.job_match_jd_label)) },
                minLines = 6
            )
            AppButton(
                text = stringResource(if (state.isAnalyzing) R.string.job_match_analyzing else R.string.job_match_analyze),
                onClick = { viewModel.analyze(genericError, notConfigured) },
                enabled = state.jobDescription.isNotBlank() && !state.isAnalyzing,
                modifier = Modifier.fillMaxWidth(),
                icon = {
                    if (state.isAnalyzing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                }
            )
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            state.result?.let { result ->
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.job_match_score_title), style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GradientProgressBar(progress = result.score / 100f, modifier = Modifier.weight(1f))
                            Text(
                                stringResource(R.string.editor_ats_score_percent, result.score),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }

                if (result.matchedKeywords.isNotEmpty()) {
                    Text(stringResource(R.string.job_match_matched), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.matchedKeywords.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
                    }
                }

                if (result.missingKeywords.isNotEmpty()) {
                    Text(stringResource(R.string.job_match_missing), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.job_match_missing_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.missingKeywords.forEach { keyword ->
                            FilterChip(
                                selected = keyword in state.selectedKeywords,
                                onClick = { viewModel.toggleKeyword(keyword) },
                                label = { Text(keyword) }
                            )
                        }
                    }
                }

                if (result.tailoredObjective.isNotBlank()) {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.job_match_objective), style = MaterialTheme.typography.titleMedium)
                            Text(result.tailoredObjective, style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = state.applyObjective, onCheckedChange = viewModel::setApplyObjective)
                                Text(stringResource(R.string.job_match_use_objective), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                AppButton(
                    text = stringResource(R.string.job_match_apply_copy),
                    onClick = { viewModel.apply(asCopy = true, copySuffix = copySuffix, onDone = onApplied) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { viewModel.apply(asCopy = false, copySuffix = copySuffix, onDone = onApplied) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.job_match_apply_here)) }
            }
        }
    }
}
