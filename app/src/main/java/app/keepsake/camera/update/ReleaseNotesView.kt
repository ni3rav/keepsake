package app.keepsake.camera.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

sealed interface ReleaseNoteBlock {
    data class Heading(val level: Int, val spans: List<InlineSpan>) : ReleaseNoteBlock
    data class Bullet(val spans: List<InlineSpan>) : ReleaseNoteBlock
    data class Paragraph(val spans: List<InlineSpan>) : ReleaseNoteBlock
    data object Spacer : ReleaseNoteBlock
}

sealed interface InlineSpan {
    val text: String

    data class Plain(override val text: String) : InlineSpan
    data class Bold(override val text: String) : InlineSpan
    data class Italic(override val text: String) : InlineSpan
    data class Code(override val text: String) : InlineSpan
}

/**
 * Pure JVM Markdown subset parser for GitHub release changelogs.
 * Supports headings (`#`, `##`, `###`), bullets (`-`, `*`, `•`), `**bold**`, `*italic*`, and `` `code` ``.
 */
object ReleaseNotesParser {
    private val bulletRegex = Regex("""^\s*[-*\u2022]\s+(.*)$""")
    private val headingRegex = Regex("""^\s*(#{1,3})\s+(.*)$""")

    fun parse(markdown: String): List<ReleaseNoteBlock> {
        val blocks = mutableListOf<ReleaseNoteBlock>()
        val lines = markdown.replace("\r\n", "\n").split('\n')
        for (raw in lines) {
            val line = raw.trimEnd()
            if (line.isBlank()) {
                if (blocks.isNotEmpty() && blocks.last() !is ReleaseNoteBlock.Spacer) {
                    blocks.add(ReleaseNoteBlock.Spacer)
                }
                continue
            }
            val heading = headingRegex.matchEntire(line)
            if (heading != null) {
                blocks.add(
                    ReleaseNoteBlock.Heading(
                        level = heading.groupValues[1].length,
                        spans = parseInline(heading.groupValues[2].trim()),
                    ),
                )
                continue
            }
            val bullet = bulletRegex.matchEntire(line)
            if (bullet != null) {
                blocks.add(ReleaseNoteBlock.Bullet(parseInline(bullet.groupValues[1].trim())))
                continue
            }
            blocks.add(ReleaseNoteBlock.Paragraph(parseInline(line.trim())))
        }
        while (blocks.lastOrNull() is ReleaseNoteBlock.Spacer) {
            blocks.removeAt(blocks.lastIndex)
        }
        return blocks
    }

    fun parseInline(input: String): List<InlineSpan> {
        val out = mutableListOf<InlineSpan>()
        val plainBuf = StringBuilder()
        var i = 0

        fun flushPlain() {
            if (plainBuf.isNotEmpty()) {
                out.add(InlineSpan.Plain(plainBuf.toString()))
                plainBuf.setLength(0)
            }
        }

        while (i < input.length) {
            when {
                input.startsWith("**", i) -> {
                    val end = input.indexOf("**", i + 2)
                    if (end > i + 2) {
                        flushPlain()
                        out.add(InlineSpan.Bold(input.substring(i + 2, end)))
                        i = end + 2
                    } else {
                        plainBuf.append(input[i])
                        i++
                    }
                }
                input[i] == '`' -> {
                    val end = input.indexOf('`', i + 1)
                    if (end > i + 1) {
                        flushPlain()
                        out.add(InlineSpan.Code(input.substring(i + 1, end)))
                        i = end + 1
                    } else {
                        plainBuf.append(input[i])
                        i++
                    }
                }
                input[i] == '*' && !input.startsWith("**", i) -> {
                    val end = input.indexOf('*', i + 1)
                    if (end > i + 1) {
                        flushPlain()
                        out.add(InlineSpan.Italic(input.substring(i + 1, end)))
                        i = end + 1
                    } else {
                        plainBuf.append(input[i])
                        i++
                    }
                }
                else -> {
                    plainBuf.append(input[i])
                    i++
                }
            }
        }
        flushPlain()
        return out
    }
}

private fun List<InlineSpan>.toAnnotatedString(): AnnotatedString = buildAnnotatedString {
    for (span in this@toAnnotatedString) {
        when (span) {
            is InlineSpan.Plain -> append(span.text)
            is InlineSpan.Bold -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFFFFF4E2)))
                append(span.text)
                pop()
            }
            is InlineSpan.Italic -> {
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                append(span.text)
                pop()
            }
            is InlineSpan.Code -> {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = Color(0xFFF3C88B),
                        background = Color(0x33FFFFFF),
                    ),
                )
                append(" ${span.text} ")
                pop()
            }
        }
    }
}

@Composable
fun ReleaseNotesView(
    markdown: String,
    accentColor: Color = Color(0xFFD98A3E),
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { ReleaseNotesParser.parse(markdown) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is ReleaseNoteBlock.Heading -> {
                    Text(
                        text = block.spans.toAnnotatedString(),
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = when (block.level) {
                            1 -> 15.sp
                            2 -> 14.sp
                            else -> 13.sp
                        },
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                is ReleaseNoteBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(5.dp)
                                .background(accentColor, CircleShape),
                        )
                        Text(
                            text = block.spans.toAnnotatedString(),
                            color = Color(0xFFE6D9C7),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is ReleaseNoteBlock.Paragraph -> {
                    Text(
                        text = block.spans.toAnnotatedString(),
                        color = Color(0xFFE6D9C7),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }
                ReleaseNoteBlock.Spacer -> {
                    Box(modifier = Modifier.padding(vertical = 1.dp))
                }
            }
        }
    }
}

/**
 * Custom update prompt dialog with:
 * - Guaranteed scrollable changelog area + visible scrollbar thumb indicator.
 * - Formatted Markdown release notes (`**bold**`, `*italic*`, `` `code` ``, bullets, headings).
 * - Clear version jump indicator (`vCurrent -> vLatest`).
 */
@Composable
fun UpdateAvailableDialog(
    currentVersion: String,
    release: ReleaseInfo,
    isDownloading: Boolean,
    downloadProgress: Float,
    downloadError: String?,
    hasCachedApk: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val accent = Color(0xFFD98A3E)

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !isDownloading, dismissOnClickOutside = !isDownloading),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF2B221B),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Update available: v${release.versionName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFFF4E2),
                    )
                    Text(
                        text = "Installed v$currentVersion \u2192 Latest v${release.versionName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD9B27E),
                    )
                }

                if (scrollState.canScrollBackward) {
                    HorizontalDivider(color = Color(0x2EF5EBDD))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .drawWithContent {
                            drawContent()
                            val maxScroll = scrollState.maxValue
                            if (maxScroll > 0) {
                                val trackH = size.height
                                val thumbH = (trackH * (trackH / (trackH + maxScroll))).coerceAtLeast(24.dp.toPx())
                                val frac = scrollState.value.toFloat() / maxScroll.toFloat()
                                val top = frac * (trackH - thumbH)
                                drawRoundRect(
                                    color = accent.copy(alpha = 0.55f),
                                    topLeft = Offset(size.width - 3.dp.toPx(), top),
                                    size = Size(3.dp.toPx(), thumbH),
                                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                                )
                            }
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(end = 10.dp),
                    ) {
                        ReleaseNotesView(markdown = release.notes, accentColor = accent)
                    }
                }

                if (scrollState.canScrollForward) {
                    HorizontalDivider(color = Color(0x2EF5EBDD))
                }

                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = accent,
                    )
                }
                downloadError?.let { err ->
                    Text(
                        text = err,
                        color = Color(0xFFE05E4E),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        enabled = !isDownloading,
                        onClick = onDismiss,
                    ) {
                        Text("Later")
                    }
                    Box(modifier = Modifier.width(10.dp))
                    Button(
                        enabled = !isDownloading,
                        onClick = onConfirm,
                    ) {
                        Text(
                            when {
                                isDownloading -> "Downloading..."
                                hasCachedApk -> "Install update"
                                else -> "Download & install"
                            },
                        )
                    }
                }
            }
        }
    }
}
