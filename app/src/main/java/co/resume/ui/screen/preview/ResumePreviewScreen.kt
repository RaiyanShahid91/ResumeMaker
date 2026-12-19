package co.resume.ui.screen.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import co.resume.ai.AiClient
import co.resume.ai.ResumeTranslator
import co.resume.ui.viewmodel.TranslateState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.resumeai.R
import co.resume.ui.component.AppDialog
import co.resume.ui.component.ResumeWebPreview
import co.resume.ui.theme.ResumeBuilderTheme
import co.resume.ui.viewmodel.AdViewModel
import co.resume.ui.viewmodel.ResumePreviewViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumePreviewScreen(
    onBack: () -> Unit,
    onOpenResume: (Long) -> Unit = {},
    viewModel: ResumePreviewViewModel = hiltViewModel(),
    adViewModel: AdViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val localContext = LocalContext.current
    val activity = localContext as? android.app.Activity
    val shareChooserTitle = stringResource(R.string.preview_share_chooser_title)
    val estimatedPages = uiState.layout?.pages?.size ?: 1
    val adGate = co.resume.ui.component.rememberAdGate(adViewModel.adManager)

    val translation by viewModel.translation.collectAsStateWithLifecycle()
    var chooseLanguage by remember { mutableStateOf(false) }
    val translateFailed = stringResource(R.string.translate_failed)
    val translateSaved = stringResource(R.string.translate_saved)

    if (chooseLanguage) {
        AppDialog(
            onDismissRequest = { chooseLanguage = false },
            title = { Text(stringResource(R.string.translate_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ResumeTranslator.languages
                        .filter { it.first != uiState.details?.resume?.language }
                        .forEach { (code, _) ->
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    chooseLanguage = false
                                    val details = uiState.details ?: return@TextButton
                                    viewModel.translate(details, code, translateFailed)
                                }
                            ) { Text(co.resume.utils.LanguageManager.getLanguage(code).nativeName) }
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { chooseLanguage = false }) { Text(stringResource(R.string.translate_cancel)) }
            }
        )
    }

    when (val state = translation) {
        TranslateState.Working -> AppDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.translate_working)) },
            text = { CircularProgressIndicator() },
            confirmButton = {
                TextButton(onClick = viewModel::cancelTranslation) { Text(stringResource(R.string.translate_cancel)) }
            }
        )
        is TranslateState.Failed -> AppDialog(
            onDismissRequest = viewModel::cancelTranslation,
            title = { Text(stringResource(R.string.translate_title)) },
            text = { Text(state.message) },
            confirmButton = { TextButton(onClick = viewModel::cancelTranslation) { Text(stringResource(R.string.btn_ok)) } }
        )
        is TranslateState.Done -> LaunchedEffect(state) {
            viewModel.cancelTranslation()
            android.widget.Toast.makeText(localContext, translateSaved, android.widget.Toast.LENGTH_LONG).show()
            onOpenResume(state.resumeId)
        }
        TranslateState.Idle -> Unit
    }

    var chooseFormat by remember { mutableStateOf(false) }

    if (chooseFormat) {
        fun download(export: () -> Unit) {
            chooseFormat = false
            adGate.run(co.resume.ui.component.AdGateAction.DOWNLOAD, export)
        }
        AppDialog(
            onDismissRequest = { chooseFormat = false },
            title = { Text(stringResource(R.string.preview_export_title)) },
            text = { Text(stringResource(R.string.preview_export_subtitle)) },
            dismissButton = {
                TextButton(onClick = {
                    val details = uiState.details ?: return@TextButton
                    download { viewModel.exportDocx(details, uiState.fileTitle, localContext) }
                }) { Text(stringResource(R.string.preview_word_title)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    val layout = uiState.layout ?: return@TextButton
                    download { viewModel.exportPdf(layout, uiState.fileTitle, localContext) }
                }) { Text(stringResource(R.string.preview_pdf_title)) }
            }
        )
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                title = { Text(stringResource(R.string.preview_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    if (AiClient.isConfigured && uiState.details != null) {
                        IconButton(onClick = { chooseLanguage = true }) {
                            Icon(Icons.Filled.Translate, contentDescription = stringResource(R.string.translate_title))
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(
                    onClick = {
                        val layout = uiState.layout ?: return@FloatingActionButton
                        adGate.run(co.resume.ui.component.AdGateAction.SHARE) {
                            viewModel.sharePdf(layout, uiState.fileTitle, shareChooserTitle, localContext)
                        }
                    }
                ) {
                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.preview_cd_share))
                }
                FloatingActionButton(
                    onClick = {
                        if (uiState.details != null) chooseFormat = true
                    }
                ) {
                    Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.preview_cd_download))
                }
            }
        },
        bottomBar = { co.resume.ui.component.BannerAdView() }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (estimatedPages > 1) {
                    MultiPageNotice(pageCount = estimatedPages, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Constrained to real A4 proportions (595:842 pt) instead of an arbitrary
                    // phone-shaped box — a tall, narrow phone screen made a single on-screen
                    // "page" look deceptively short/long compared to the actual paper size the
                    // PDF export renders against, which is what made long resumes silently
                    // exporting as several pages so surprising.
                    ResumeWebPreview(
                        html = uiState.html,
                        modifier = Modifier.fillMaxHeight().aspectRatio(595f / 842f)
                    )
                }
            }
        }
    }

}

/** Warns the user upfront, before they export, that their content is long enough to span multiple A4 pages. */
@Composable
private fun MultiPageNotice(pageCount: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                stringResource(R.string.preview_multi_page_notice, pageCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}


