package co.resume.ui.screen.tracker

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.resume.data.local.entity.CoverLetterEntity
import co.resume.data.local.entity.JobApplicationEntity
import co.resume.data.local.entity.JobStatus
import co.resume.data.local.entity.ResumeEntity
import co.resume.ui.component.AppBottomSheet
import co.resume.ui.component.AppCard
import co.resume.ui.component.AppTextField
import co.resume.ui.component.EmptyStateView
import co.resume.ui.viewmodel.JobTrackerViewModel
import co.resumeai.R
import java.text.DateFormat
import java.util.Date

private fun JobStatus.labelRes(): Int = when (this) {
    JobStatus.APPLIED -> R.string.tracker_status_applied
    JobStatus.INTERVIEW -> R.string.tracker_status_interview
    JobStatus.OFFER -> R.string.tracker_status_offer
    JobStatus.REJECTED -> R.string.tracker_status_rejected
}

@Composable
private fun JobStatus.color(): Color = when (this) {
    JobStatus.APPLIED -> MaterialTheme.colorScheme.secondary
    JobStatus.INTERVIEW -> MaterialTheme.colorScheme.tertiary
    JobStatus.OFFER -> co.resume.ui.theme.SuccessGreen
    JobStatus.REJECTED -> MaterialTheme.colorScheme.error
}

private fun formatDate(millis: Long): String = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobTrackerScreen(onBack: () -> Unit, viewModel: JobTrackerViewModel = hiltViewModel()) {
    val applications by viewModel.applications.collectAsStateWithLifecycle()
    val resumes by viewModel.resumes.collectAsStateWithLifecycle()
    val coverLetters by viewModel.coverLetters.collectAsStateWithLifecycle()

    var filter by remember { mutableStateOf<JobStatus?>(null) }
    // null = sheet closed; an entity with id 0 = adding a new one.
    var editing by remember { mutableStateOf<JobApplicationEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<JobApplicationEntity?>(null) }

    val visible = applications.filter { filter == null || it.statusEnum == filter }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.tracker_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = JobApplicationEntity() }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.tracker_add))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter == null,
                        onClick = { filter = null },
                        label = { Text(stringResource(R.string.tracker_filter_all, applications.size)) }
                    )
                }
                items(JobStatus.entries.toList()) { status ->
                    FilterChip(
                        selected = filter == status,
                        onClick = { filter = if (filter == status) null else status },
                        label = {
                            Text("${stringResource(status.labelRes())} ${applications.count { it.statusEnum == status }}")
                        }
                    )
                }
            }

            if (visible.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.WorkOutline,
                    text = stringResource(if (applications.isEmpty()) R.string.tracker_empty else R.string.tracker_empty_filter)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visible, key = { it.id }) { app ->
                        ApplicationCard(
                            app = app,
                            resumeName = resumes.firstOrNull { it.id == app.resumeId }?.name,
                            coverLetterName = coverLetters.firstOrNull { it.id == app.coverLetterId }?.label(),
                            onEdit = { editing = app },
                            onMove = { viewModel.moveTo(app, it) },
                            onDelete = { pendingDelete = app }
                        )
                    }
                }
            }
        }
    }

    editing?.let { app ->
        ApplicationSheet(
            initial = app,
            resumes = resumes,
            coverLetters = coverLetters,
            onDismiss = { editing = null },
            onSave = { viewModel.save(it); editing = null }
        )
    }

    pendingDelete?.let { app ->
        AppBottomSheet(onDismissRequest = { pendingDelete = null }) {
            Column(modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
                Text(stringResource(R.string.tracker_delete_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.tracker_delete_message, app.company.ifBlank { app.role }),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { pendingDelete = null }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                    Button(
                        onClick = { viewModel.delete(app); pendingDelete = null },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.btn_delete)) }
                }
            }
        }
    }
}

private fun CoverLetterEntity.label(): String =
    listOf(jobTitle, companyName).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { title }

@Composable
private fun ApplicationCard(
    app: JobApplicationEntity,
    resumeName: String?,
    coverLetterName: String?,
    onEdit: () -> Unit,
    onMove: (JobStatus) -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    AppCard(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.company.ifBlank { stringResource(R.string.tracker_untitled) }, style = MaterialTheme.typography.titleMedium)
                    if (app.role.isNotBlank()) {
                        Text(app.role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                StatusPill(app.statusEnum)
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.tracker_more))
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        JobStatus.entries.filter { it != app.statusEnum }.forEach { status ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.tracker_move_to, stringResource(status.labelRes()))) },
                                onClick = { menuOpen = false; onMove(status) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.btn_delete), color = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }
            Text(
                stringResource(R.string.tracker_applied_on, formatDate(app.appliedAt)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            val sentWith = listOfNotNull(resumeName, coverLetterName).joinToString(" + ")
            if (sentWith.isNotBlank()) {
                Text(
                    stringResource(R.string.tracker_sent_with, sentWith),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            app.followUpAt?.let {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Icon(Icons.Filled.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(end = 6.dp))
                    Text(
                        stringResource(R.string.tracker_follow_up_on, formatDate(it)),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            if (app.notes.isNotBlank()) {
                Text(app.notes, style = MaterialTheme.typography.bodyMedium, maxLines = 3, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun StatusPill(status: JobStatus) {
    val color = status.color()
    Text(
        stringResource(status.labelRes()),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier
            .padding(end = 4.dp)
            .background(color.copy(alpha = 0.16f), androidx.compose.foundation.shape.RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ApplicationSheet(
    initial: JobApplicationEntity,
    resumes: List<ResumeEntity>,
    coverLetters: List<CoverLetterEntity>,
    onDismiss: () -> Unit,
    onSave: (JobApplicationEntity) -> Unit
) {
    var company by remember { mutableStateOf(initial.company) }
    var role by remember { mutableStateOf(initial.role) }
    var status by remember { mutableStateOf(initial.statusEnum) }
    var resumeId by remember { mutableStateOf(initial.resumeId) }
    var coverLetterId by remember { mutableStateOf(initial.coverLetterId) }
    var notes by remember { mutableStateOf(initial.notes) }
    var followUpAt by remember { mutableStateOf(initial.followUpAt) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Android 13+ needs a runtime grant before a reminder notification can show. Asked only when
    // the user actually sets a follow-up date, not up front.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(if (initial.id == 0L) R.string.tracker_add else R.string.tracker_edit),
                style = MaterialTheme.typography.titleLarge
            )
            AppTextField(
                value = company, onValueChange = { company = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.tracker_company)) }, singleLine = true
            )
            AppTextField(
                value = role, onValueChange = { role = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.tracker_role)) }, singleLine = true
            )
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JobStatus.entries.forEach { s ->
                    FilterChip(selected = status == s, onClick = { status = s }, label = { Text(stringResource(s.labelRes())) })
                }
            }
            LinkPicker(
                label = stringResource(R.string.tracker_resume),
                selectedLabel = resumes.firstOrNull { it.id == resumeId }?.name,
                options = resumes.map { it.id to it.name.ifBlank { stringResource(R.string.editor_untitled) } },
                onSelect = { resumeId = it }
            )
            LinkPicker(
                label = stringResource(R.string.tracker_cover_letter),
                selectedLabel = coverLetters.firstOrNull { it.id == coverLetterId }?.label()?.ifBlank { null },
                options = coverLetters.map { it.id to it.label().ifBlank { stringResource(R.string.cover_letter_untitled) } },
                onSelect = { coverLetterId = it }
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text(
                        followUpAt?.let { stringResource(R.string.tracker_follow_up_on, formatDate(it)) }
                            ?: stringResource(R.string.tracker_set_follow_up)
                    )
                }
                if (followUpAt != null) {
                    TextButton(onClick = { followUpAt = null }) { Text(stringResource(R.string.tracker_clear)) }
                }
            }
            AppTextField(
                value = notes, onValueChange = { notes = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.tracker_notes)) }, minLines = 3
            )
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            company = company.trim(), role = role.trim(), status = status.name,
                            resumeId = resumeId, coverLetterId = coverLetterId,
                            notes = notes.trim(), followUpAt = followUpAt
                        )
                    )
                },
                enabled = company.isNotBlank() || role.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.tracker_save)) }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = followUpAt ?: (System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        // The picker returns UTC midnight; nudge to a sensible local morning hour.
                        followUpAt = it + 9L * 60 * 60 * 1000
                        ensureNotificationPermission()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.btn_ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.btn_cancel)) } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun LinkPicker(
    label: String,
    selectedLabel: String?,
    options: List<Pair<Long, String>>,
    onSelect: (Long?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Column {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                "$label: ${selectedLabel ?: stringResource(R.string.tracker_none)}",
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.tracker_none)) }, onClick = { open = false; onSelect(null) })
            options.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { open = false; onSelect(id) })
            }
        }
    }
}
