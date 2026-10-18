package co.resume.ui.screen.interview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import co.resume.ui.viewmodel.InterviewPrepViewModel
import co.resumeai.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterviewPrepScreen(
    onBack: () -> Unit,
    viewModel: InterviewPrepViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val genericError = stringResource(R.string.interview_error)
    val notConfigured = stringResource(R.string.job_match_not_configured)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.interview_title)) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                stringResource(R.string.interview_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppTextField(
                value = state.role,
                onValueChange = viewModel::setRole,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.interview_role_label)) },
                singleLine = true
            )
            AppButton(
                text = stringResource(
                    when {
                        state.isGenerating -> R.string.interview_generating
                        state.questions.isEmpty() -> R.string.interview_generate
                        else -> R.string.interview_regenerate
                    }
                ),
                onClick = { viewModel.generate(genericError, notConfigured) },
                enabled = !state.isGenerating,
                modifier = Modifier.fillMaxWidth(),
                icon = {
                    if (state.isGenerating) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                }
            )
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            state.questions.forEachIndexed { index, question ->
                val expanded = state.expandedIndex == index
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleExpanded(index) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${index + 1}. ${question.text}",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                        }
                        if (expanded) {
                            AppTextField(
                                value = question.answer,
                                onValueChange = { viewModel.setAnswer(index, it) },
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                label = { Text(stringResource(R.string.interview_your_answer)) },
                                minLines = 4
                            )
                            AppButton(
                                text = stringResource(if (question.isEvaluating) R.string.interview_reviewing else R.string.interview_get_feedback),
                                onClick = { viewModel.getFeedback(index, genericError) },
                                enabled = question.answer.isNotBlank() && !question.isEvaluating,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                            )
                            question.feedback?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
