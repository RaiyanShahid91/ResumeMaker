package co.resume.ui.screen.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import co.resume.data.local.entity.DEFAULT_SECTION_ORDER
import co.resume.data.local.entity.ResumeEntity
import co.resume.ui.component.AppBottomSheet
import co.resume.ui.component.AppTextField
import co.resume.ui.component.DragHandle
import co.resume.ui.component.DragReorderColumn
import co.resume.ui.component.OneTimeCoachMark
import co.resumeai.R
import kotlinx.coroutines.launch

/** Section keys the layout engine knows how to place, in the order they appear by default. */
private val reorderableKeys = DEFAULT_SECTION_ORDER.split(",")

/** Titles for the reorderable sections; every key in [reorderableKeys] has an [EditorSectionType]. */
private fun titleFor(key: String): Int = EditorSectionType.fromKey(key).titleRes

/**
 * "Layout & sections" sheet: reorder sections, hide the ones you don't want on the exported
 * resume, and shrink text so the whole thing fits on one page. Changes to order/visibility are
 * saved as they're made — there's no separate Save step to forget.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutSheet(
    resume: ResumeEntity,
    onDismiss: () -> Unit,
    onSectionLayoutChange: (order: List<String>, hidden: Set<String>) -> Unit,
    onFitToOnePage: suspend () -> Float?,
    onResetTextSize: () -> Unit,
    onQrLinkChange: (String) -> Unit
) {
    // Saved order first, then any known section the saved string doesn't mention yet.
    var order by remember(resume.id) {
        val saved = resume.sectionOrder.split(",").map { it.trim() }.filter { it in reorderableKeys }
        mutableStateOf(saved + reorderableKeys.filter { it !in saved })
    }
    var hidden by remember(resume.id) {
        mutableStateOf(resume.hiddenSections.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }
    var fitting by remember { mutableStateOf(false) }
    var fitResult by remember { mutableStateOf<FitResult?>(null) }
    val scope = rememberCoroutineScope()

    fun commit(newOrder: List<String> = order, newHidden: Set<String> = hidden) {
        order = newOrder
        hidden = newHidden
        onSectionLayoutChange(newOrder, newHidden)
    }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(stringResource(R.string.layout_title), style = MaterialTheme.typography.titleLarge)

            Text(
                stringResource(R.string.layout_fit_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 20.dp)
            )
            Text(
                stringResource(R.string.layout_fit_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        fitting = true
                        fitResult = null
                        scope.launch {
                            val scale = onFitToOnePage()
                            fitResult = if (scale == null) FitResult.TooLong else FitResult.Fit((scale * 100).toInt())
                            fitting = false
                        }
                    },
                    enabled = !fitting,
                    modifier = Modifier.weight(1f)
                ) {
                    if (fitting) CircularProgressIndicator(Modifier.padding(end = 8.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.layout_fit_button))
                }
                if (resume.fontSizeScale != null) {
                    OutlinedButton(onClick = { fitResult = null; onResetTextSize() }) {
                        Text(stringResource(R.string.layout_reset_size))
                    }
                }
            }
            when (val r = fitResult) {
                is FitResult.Fit -> Text(
                    if (r.percent >= 100) stringResource(R.string.layout_fit_already) else stringResource(R.string.layout_fit_done, r.percent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
                FitResult.TooLong -> Text(
                    stringResource(R.string.layout_fit_too_long),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
                null -> Unit
            }

            Text(
                stringResource(R.string.layout_qr_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 24.dp)
            )
            Text(
                stringResource(R.string.layout_qr_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )
            var qrText by remember(resume.id) { mutableStateOf(resume.qrLink) }
            val qrValid = qrText.isBlank() || (qrText.trim().contains('.') && qrText.none { it.isWhitespace() })
            AppTextField(
                value = qrText,
                onValueChange = { qrText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.layout_qr_label)) },
                placeholder = { Text("linkedin.com/in/yourname") },
                singleLine = true,
                isError = !qrValid,
                supportingText = if (!qrValid) ({ Text(stringResource(R.string.layout_qr_invalid)) }) else null
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Button(
                    onClick = { onQrLinkChange(qrText) },
                    enabled = qrValid && qrText.trim() != resume.qrLink,
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(if (resume.qrLink.isBlank()) R.string.layout_qr_add else R.string.layout_qr_update)) }
                if (resume.qrLink.isNotBlank()) {
                    OutlinedButton(onClick = { qrText = ""; onQrLinkChange("") }) { Text(stringResource(R.string.layout_qr_remove)) }
                }
            }

            Text(
                stringResource(R.string.layout_sections_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 24.dp)
            )
            Text(
                stringResource(R.string.layout_sections_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
            )
            OneTimeCoachMark(
                id = "layout_reorder",
                message = stringResource(R.string.layout_reorder_tip),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            DragReorderColumn(
                items = order,
                longPressToDrag = false,
                onMove = { from, to ->
                    commit(newOrder = order.toMutableList().also { it.add(to, it.removeAt(from)) })
                }
            ) { index, key, dragHandleModifier ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    DragHandle(modifier = dragHandleModifier.padding(end = 4.dp))
                    Text(
                        stringResource(titleFor(key)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (key in hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    )
                    Switch(
                        checked = key !in hidden,
                        onCheckedChange = { shown -> commit(newHidden = if (shown) hidden - key else hidden + key) }
                    )
                }
                if (index < order.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }
}

private sealed interface FitResult {
    data class Fit(val percent: Int) : FitResult
    data object TooLong : FitResult
}
