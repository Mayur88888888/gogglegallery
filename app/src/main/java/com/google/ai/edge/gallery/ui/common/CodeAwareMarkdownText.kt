package com.google.ai.edge.gallery.ui.common

import android.content.ClipData
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.ai.edge.gallery.ui.theme.customColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface MarkdownSegment {
  data class Prose(val text: String) : MarkdownSegment

  data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

internal fun parseMarkdownSegments(markdown: String): List<MarkdownSegment> {
  if (!markdown.contains("```") && !markdown.contains("~~~")) {
    return listOf(MarkdownSegment.Prose(markdown))
  }

  val lines = markdown.lines()
  val segments = mutableListOf<MarkdownSegment>()
  val proseBuffer = StringBuilder()
  val codeBuffer = StringBuilder()
  var inCodeBlock = false
  var fenceChar = '`'
  var fenceLength = 3
  var codeLanguage = ""

  fun flushProse() {
    val content = proseBuffer.toString().trimEnd('\n')
    if (content.isNotBlank()) {
      segments.add(MarkdownSegment.Prose(content))
    }
    proseBuffer.clear()
  }

  fun flushCode() {
    segments.add(
      MarkdownSegment.CodeBlock(
        language = codeLanguage,
        code = codeBuffer.toString().trimEnd('\n'),
      )
    )
    codeBuffer.clear()
    codeLanguage = ""
  }

  for (line in lines) {
    val trimmed = line.trimStart()
    if (!inCodeBlock) {
      val leadingSpaces = line.length - trimmed.length
      if (leadingSpaces <= 3 && (trimmed.startsWith("```") || trimmed.startsWith("~~~"))) {
        val markerChar = trimmed.first()
        var count = 0
        while (count < trimmed.length && trimmed[count] == markerChar) {
          count++
        }
        val infoString = trimmed.substring(count).trim()
        // CommonMark rule: backtick fences cannot contain backticks in the info string.
        if (markerChar != '`' || !infoString.contains('`')) {
          flushProse()
          inCodeBlock = true
          fenceChar = markerChar
          fenceLength = count
          codeLanguage = infoString.substringBefore(' ').trim()
          continue
        }
      }
      if (proseBuffer.isNotEmpty()) {
        proseBuffer.append('\n')
      }
      proseBuffer.append(line)
    } else {
      val leadingSpaces = line.length - trimmed.length
      var closingCount = 0
      while (closingCount < trimmed.length && trimmed[closingCount] == fenceChar) {
        closingCount++
      }
      val isClosingFence =
        leadingSpaces <= 3 &&
          closingCount >= fenceLength &&
          trimmed.substring(closingCount).isBlank()
      if (isClosingFence) {
        flushCode()
        inCodeBlock = false
      } else {
        if (codeBuffer.isNotEmpty()) {
          codeBuffer.append('\n')
        }
        codeBuffer.append(line)
      }
    }
  }

  if (inCodeBlock) {
    flushCode()
  } else {
    flushProse()
  }

  return segments
}

internal fun buildDownloadableHtmlDocument(code: String, language: String): String {
  val trimmed = code.trimStart()
  if (
    trimmed.startsWith("<!doctype", ignoreCase = true) ||
      trimmed.startsWith("<html", ignoreCase = true)
  ) {
    return code
  }

  if (language.equals("html", ignoreCase = true) || language.equals("htm", ignoreCase = true)) {
    return """
      <!DOCTYPE html>
      <html lang="en">
      <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1.0" />
        <title>Edge Gallery Export</title>
      </head>
      <body>
      $code
      </body>
      </html>
    """.trimIndent()
  }

  val escapedCode =
    code
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
  val displayLang = language.ifBlank { "code" }
  return """
    <!DOCTYPE html>
    <html lang="en">
    <head>
      <meta charset="utf-8" />
      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
      <title>Edge Gallery - $displayLang</title>
      <style>
        :root { color-scheme: light dark; }
        body {
          font-family: system-ui, -apple-system, sans-serif;
          margin: 0;
          padding: 20px;
          background: #0f172a;
          color: #e2e8f0;
        }
        .card {
          max-width: 960px;
          margin: 0 auto;
          background: #1e293b;
          border: 1px solid #334155;
          border-radius: 12px;
          overflow: hidden;
        }
        .header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          padding: 12px 16px;
          background: #0f172a;
          border-bottom: 1px solid #334155;
          font-size: 13px;
          font-weight: 600;
          text-transform: uppercase;
          letter-spacing: 0.05em;
        }
        button {
          background: #2563eb;
          color: #fff;
          border: none;
          border-radius: 6px;
          padding: 6px 12px;
          cursor: pointer;
          font-size: 12px;
          font-weight: 600;
        }
        pre {
          margin: 0;
          padding: 16px;
          overflow-x: auto;
          font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
          font-size: 14px;
          line-height: 1.5;
        }
      </style>
    </head>
    <body>
      <div class="card">
        <div class="header">
          <span>$displayLang</span>
          <button onclick="navigator.clipboard?.writeText(document.getElementById('code').innerText)">Copy</button>
        </div>
        <pre><code id="code">$escapedCode</code></pre>
      </div>
    </body>
    </html>
  """.trimIndent()
}

private fun buildSuggestedHtmlFileName(language: String): String {
  val safeLang =
    language.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_-]"), "").ifBlank { "snippet" }
  val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
  return "edge_gallery_${safeLang}_$timestamp.html"
}

/**
 * Renders Markdown prose alongside interactive code blocks that let the user copy the code
 * or save it directly as an `.html` file in a user-chosen folder via Android SAF.
 */
@Composable
fun CodeAwareMarkdownText(
  text: String,
  modifier: Modifier = Modifier,
  smallFontSize: Boolean = false,
  textColor: Color = MaterialTheme.colorScheme.onSurface,
  linkColor: Color = MaterialTheme.customColors.linkColor,
  onCopyClicked: (String) -> Unit = {},
) {
  val segments = remember(text) { parseMarkdownSegments(text) }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    segments.forEach { segment ->
      when (segment) {
        is MarkdownSegment.Prose -> {
          SelectionContainer {
            MarkdownText(
              text = segment.text,
              smallFontSize = smallFontSize,
              textColor = textColor,
              linkColor = linkColor,
            )
          }
        }
        is MarkdownSegment.CodeBlock -> {
          InteractiveCodeBlockCard(
            language = segment.language,
            code = segment.code,
            onCopyClicked = onCopyClicked,
          )
        }
      }
    }
  }
}

@Composable
private fun InteractiveCodeBlockCard(
  language: String,
  code: String,
  onCopyClicked: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboard.current
  val scope = rememberCoroutineScope()
  var copied by remember(code) { mutableStateOf(false) }

  val saveHtmlLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
      if (uri != null) {
        scope.launch {
          val writeResult =
            withContext(Dispatchers.IO) {
              runCatching {
                val htmlContent = buildDownloadableHtmlDocument(code = code, language = language)
                val outputStream =
                  context.contentResolver.openOutputStream(uri)
                    ?: error("Could not open destination file")
                outputStream.use { stream ->
                  stream.write(htmlContent.toByteArray(Charsets.UTF_8))
                }
              }
            }
          if (writeResult.isSuccess) {
            Toast.makeText(context, "Saved HTML file", Toast.LENGTH_SHORT).show()
          } else {
            val errorMsg = writeResult.exceptionOrNull()?.message ?: "Failed to save HTML"
            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
          }
        }
      }
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = language.uppercase(Locale.ROOT).ifBlank { "CODE" },
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = {
              scope.launch {
                val clipData = ClipData.newPlainText("code", code)
                clipboard.setClipEntry(ClipEntry(clipData = clipData))
                onCopyClicked(code)
                copied = true
                delay(1600)
                copied = false
              }
            },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("code_copy_button"),
          ) {
            Icon(
              imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
              contentDescription = "Copy code",
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (copied) "Copied" else "Copy",
              style = MaterialTheme.typography.labelMedium,
            )
          }

          TextButton(
            onClick = { saveHtmlLauncher.launch(buildSuggestedHtmlFileName(language)) },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("code_save_html_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Download,
              contentDescription = "Save code as HTML file",
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Save .html",
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      SelectionContainer {
        Box(
          modifier =
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp)
        ) {
          Text(
            text = code,
            style =
              TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                lineHeight = MaterialTheme.typography.bodySmall.fontSize * 1.45f,
                color = MaterialTheme.colorScheme.onSurface,
              ),
          )
        }
      }
    }
  }
}
