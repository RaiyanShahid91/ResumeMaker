package co.resume.ui.screen.dashboard

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.resume.ui.component.AppBottomSheet
import co.resume.ui.viewmodel.UpdateUiState
import co.resume.ui.viewmodel.UpdateViewModel
import co.resume.utils.VersionCheckUtils
import co.resumeai.R

/**
 * Hosts everything the user sees for in-app updates, from the Dashboard: it kicks off the automatic
 * launch-time check, and shows a sheet when an update is available, a sheet when a background
 * download has finished (restart to install), and a sheet for a manual check that couldn't use
 * Play's API. The manual "Check for updates" row lives in Settings and shares the same ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateHost(viewModel: UpdateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        viewModel.onFlowResult(result.resultCode == android.app.Activity.RESULT_OK)
    }

    LaunchedEffect(Unit) { viewModel.checkAutomatically() }

    when (val s = state) {
        is UpdateUiState.Available -> AppBottomSheet(onDismissRequest = viewModel::dismiss) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(stringResource(R.string.update_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(if (s.immediate) R.string.update_body_required else R.string.update_body),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Button(
                    onClick = { viewModel.start(s, launcher) },
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                ) { Text(stringResource(R.string.update_btn)) }
                if (!s.immediate) {
                    OutlinedButton(
                        onClick = viewModel::dismiss,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp)
                    ) { Text(stringResource(R.string.update_later)) }
                } else {
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 24.dp))
                }
            }
        }
        UpdateUiState.Downloaded -> AppBottomSheet(onDismissRequest = viewModel::dismiss) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(stringResource(R.string.update_ready_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.update_ready_body),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Button(
                    onClick = viewModel::installDownloaded,
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                ) { Text(stringResource(R.string.update_restart)) }
                OutlinedButton(
                    onClick = viewModel::dismiss,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp)
                ) { Text(stringResource(R.string.update_later)) }
            }
        }
        UpdateUiState.Unavailable -> AppBottomSheet(onDismissRequest = viewModel::dismiss) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(stringResource(R.string.update_unavailable_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.update_unavailable_body),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Button(
                    onClick = { VersionCheckUtils.openPlayStore(context); viewModel.dismissUnavailable() },
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                ) { Text(stringResource(R.string.update_open_store)) }
                OutlinedButton(
                    onClick = viewModel::dismissUnavailable,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp)
                ) { Text(stringResource(R.string.btn_cancel)) }
            }
        }
        else -> Unit
    }
}
