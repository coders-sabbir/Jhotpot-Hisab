package com.cavelen.jhotpothisab.ui.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.share.SummaryLabels
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

internal class PdfDownload(val busy: Boolean, val start: () -> Unit)

/**
 * Builds the PDF in app storage, asks the user where to save it (Downloads, Drive, …) and copies
 * it there. "Saved" is only reported after the copy succeeded; cancelling the picker says nothing.
 */
@Composable
internal fun rememberPdfDownload(filename: String, write: (Context, OutputStream) -> Unit): PdfDownload {
    val context = LocalContext.current
    val directory = remember(context) { File(context.cacheDir, "pdf-export") }
    val scope = rememberCoroutineScope()
    val currentWrite by rememberUpdatedState(write)
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun toast(id: Int) = Toast.makeText(context, context.getString(id), Toast.LENGTH_SHORT).show()

    val destination = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val source = pending?.let { File(directory, it) }
        pending = null
        if (source == null) return@rememberLauncherForActivityResult
        if (uri == null) {
            source.delete()
            return@rememberLauncherForActivityResult
        }
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { output ->
                        source.inputStream().use { it.copyTo(output) }
                    }
                }
                toast(R.string.pdf_saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(R.string.pdf_failed)
            } finally {
                source.delete()
                busy = false
            }
        }
    }

    val start: () -> Unit = start@{
        if (busy || pending != null) return@start
        busy = true
        scope.launch {
            var made: File? = null
            try {
                made = withContext(Dispatchers.IO) {
                    check(directory.isDirectory || directory.mkdirs() || directory.isDirectory)
                    val dayAgo = System.currentTimeMillis() - 24L * 60 * 60 * 1000
                    directory.listFiles()?.filter { it.lastModified() < dayAgo }?.forEach { it.delete() }
                    val temp = File.createTempFile("export-", ".pdf", directory)
                    try {
                        temp.outputStream().use { currentWrite(context, it) }
                    } catch (e: Exception) {
                        temp.delete()
                        throw e
                    }
                    temp
                }
                pending = made.name
                destination.launch("$filename.pdf")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                made?.delete()
                pending = null
                toast(R.string.pdf_failed)
            } finally {
                busy = false
            }
        }
    }
    return PdfDownload(busy = busy || pending != null, start = start)
}

/** Download-only icon for screen headers, such as the sales report. */
@Composable
internal fun PdfDownloadIconButton(
    filename: String,
    enabled: Boolean,
    write: (Context, OutputStream) -> Unit
) {
    val download = rememberPdfDownload(filename, write)
    IconButton(
        onClick = download.start,
        enabled = enabled && !download.busy,
        modifier = Modifier.testTag("download_pdf_button")
    ) {
        if (download.busy) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            Icon(Icons.Rounded.FileDownload, contentDescription = stringResource(R.string.download_pdf))
        }
    }
}

/**
 * The three ways to hand a bill to a customer. Only "Download PDF" builds a PDF; sharing and
 * copying send the short text summary and never touch a file.
 */
@Composable
internal fun BillDocumentActions(
    pdfFilename: String,
    writePdf: (Context, OutputStream) -> Unit,
    summary: () -> String,
    modifier: Modifier = Modifier,
    launchShare: ((Intent) -> Unit)? = null
) {
    val context = LocalContext.current
    val download = rememberPdfDownload(pdfFilename, writePdf)
    val chooserTitle = stringResource(R.string.share_summary)
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DocumentActionButton(
            icon = Icons.Rounded.PictureAsPdf,
            label = stringResource(R.string.download_pdf),
            busy = download.busy,
            tag = "download_pdf_button",
            onClick = download.start,
            modifier = Modifier.weight(1f)
        )
        DocumentActionButton(
            icon = Icons.Rounded.Share,
            label = stringResource(R.string.share_summary),
            tag = "share_summary_button",
            onClick = {
                val intent = summaryShareIntent(summary(), chooserTitle)
                if (launchShare != null) {
                    launchShare(intent)
                } else {
                    try {
                        context.startActivity(intent)
                    } catch (e: ActivityNotFoundException) {
                        Toast.makeText(context, context.getString(R.string.share_unavailable), Toast.LENGTH_SHORT).show()
                    }
                }
            },
            modifier = Modifier.weight(1f)
        )
        DocumentActionButton(
            icon = Icons.Rounded.ContentCopy,
            label = stringResource(R.string.copy_summary),
            tag = "copy_summary_button",
            onClick = { copySummary(context, summary()) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DocumentActionButton(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !busy,
        shape = JhotpotShapes.Button,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        modifier = modifier
            .heightIn(min = 60.dp)
            .testTag(tag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(JhotpotDimens.IconMedium), strokeWidth = 2.dp)
            } else {
                Icon(icon, contentDescription = null, modifier = Modifier.size(JhotpotDimens.IconMedium))
            }
            Text(label, fontSize = 11.5.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 14.sp)
        }
    }
}

/** A text/plain share sheet: no stream, no file URI, nothing but the summary text. */
internal fun summaryShareIntent(text: String, chooserTitle: String): Intent {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return Intent.createChooser(send, chooserTitle)
}

internal fun copySummary(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    if (clipboard == null) {
        Toast.makeText(context, context.getString(R.string.share_unavailable), Toast.LENGTH_SHORT).show()
        return
    }
    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.copy_summary), text))
    // Android 13+ shows its own "Copied" confirmation.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, context.getString(R.string.summary_copied), Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun summaryLabels() = SummaryLabels(
    bill = stringResource(R.string.summary_bill),
    customer = stringResource(R.string.col_customer),
    total = stringResource(R.string.summary_total),
    paid = stringResource(R.string.paid_label),
    due = stringResource(R.string.due_short),
    change = stringResource(R.string.change_label),
    totalDue = stringResource(R.string.total_due),
    thanks = stringResource(R.string.summary_thanks)
)
