package com.example.nexora.ui.components

import android.content.ClipData
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalNexoraColors

private sealed interface MdBlock {
    data class TextBlock(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
}

/**
 * Lightweight, zero-dependency Markdown + fenced Code Block renderer
 * tailored for Gemini responses on mobile screens with 1-tap code copy.
 */
@Composable
fun MarkdownCodeText(
    markdown: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexoraColors.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.TextBlock -> {
                    if (block.text.isNotBlank()) {
                        Text(
                            text = formatInlineMarkdown(block.text, sem.cyan, textColor),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                            color = textColor
                        )
                    }
                }
                is MdBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sem.isDark) Color(0xFF060914) else Color(0xFFE8EEFF),
                        border = BorderStroke(1.dp, sem.electricBlue.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(sem.electricBlue.copy(alpha = 0.14f))
                                    .padding(start = 10.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = sem.cyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = block.language.ifBlank { "code" }.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = sem.cyan,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            clipboard.setClipEntry(
                                                ClipEntry(ClipData.newPlainText("code", block.code))
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy code",
                                        tint = sem.cyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                ),
                                color = if (sem.isDark) Color(0xFFE2E8FF) else Color(0xFF101936),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val result = mutableListOf<MdBlock>()
    val regex = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(input)) {
        if (match.range.first > cursor) {
            result.add(MdBlock.TextBlock(input.substring(cursor, match.range.first).trim()))
        }
        result.add(
            MdBlock.CodeBlock(
                language = match.groupValues[1].trim(),
                code = match.groupValues[2].trimEnd()
            )
        )
        cursor = match.range.last + 1
    }
    if (cursor < input.length) {
        result.add(MdBlock.TextBlock(input.substring(cursor).trim()))
    }
    return if (result.isEmpty()) listOf(MdBlock.TextBlock(input)) else result
}

private fun formatInlineMarkdown(text: String, accent: Color, base: Color): AnnotatedString {
    return buildAnnotatedString {
        val lines = text.lines()
        lines.forEachIndexed { idx, rawLine ->
            val line = when {
                rawLine.startsWith("### ") -> rawLine.removePrefix("### ")
                rawLine.startsWith("## ") -> rawLine.removePrefix("## ")
                rawLine.startsWith("# ") -> rawLine.removePrefix("# ")
                rawLine.startsWith("- ") || rawLine.startsWith("* ") -> "• " + rawLine.drop(2)
                else -> rawLine
            }
            val isHeading = rawLine.startsWith("#")
            if (isHeading) {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accent))
            }
            // Bold (**text**) and inline code (`code`) parsing
            var i = 0
            while (i < line.length) {
                when {
                    line.startsWith("**", i) -> {
                        val end = line.indexOf("**", i + 2)
                        if (end > i + 2) {
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = base))
                            append(line.substring(i + 2, end))
                            pop()
                            i = end + 2
                        } else {
                            append(line[i])
                            i++
                        }
                    }
                    line[i] == '`' -> {
                        val end = line.indexOf('`', i + 1)
                        if (end > i + 1) {
                            pushStyle(
                                SpanStyle(
                                    fontFamily = FontFamily.Monospace,
                                    color = accent,
                                    background = accent.copy(alpha = 0.14f)
                                )
                            )
                            append(" ${line.substring(i + 1, end)} ")
                            pop()
                            i = end + 1
                        } else {
                            append(line[i])
                            i++
                        }
                    }
                    else -> {
                        append(line[i])
                        i++
                    }
                }
            }
            if (isHeading) pop()
            if (idx < lines.lastIndex) append('\n')
        }
    }
}
