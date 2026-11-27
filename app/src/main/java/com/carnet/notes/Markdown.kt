package com.carnet.notes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface Block {
    data class Heading(val level: Int, val text: String) : Block
    data class Para(val lines: List<String>) : Block
    data class Quote(val lines: List<String>) : Block
    data class Code(val text: String) : Block
    data class Bullet(val text: String) : Block
    data class Numbered(val n: Int, val text: String) : Block
    data class Task(val line: Int, val done: Boolean, val text: String) : Block
    data class Image(val alt: String, val name: String) : Block
    data object Rule : Block
}

private val bulletRe = Regex("^\\s*[-*+]\\s+(.*)$")
private val numberedRe = Regex("^\\s*(\\d+)\\.\\s+(.*)$")
private val taskRe = Regex("^\\[([ xX])\\]\\s+(.*)$")
private val headingRe = Regex("^(#{1,4})\\s+(.*)$")
private val ruleRe = Regex("^\\s*(-{3,}|\\*{3,}|_{3,})\\s*$")
private val imageRe = Regex("^!\\[([^\\]]*)]\\(attachments/([^)\\s]+)\\)\\s*$")

private fun isBlockStart(l: String) =
    l.startsWith("```") || imageRe.matches(l) || headingRe.matches(l) || l.startsWith(">") ||
        bulletRe.matches(l) || numberedRe.matches(l) || ruleRe.matches(l)

private fun parse(md: String): List<Block> {
    val lines = md.replace("\r\n", "\n").split("\n")
    val out = mutableListOf<Block>()
    var i = 0
    while (i < lines.size) {
        val l = lines[i]
        when {
            l.startsWith("```") -> {
                val code = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].startsWith("```")) { code.add(lines[i]); i++ }
                i++
                out.add(Block.Code(code.joinToString("\n")))
            }
            headingRe.matches(l) -> {
                val m = headingRe.find(l)!!
                out.add(Block.Heading(m.groupValues[1].length, m.groupValues[2]))
                i++
            }
            imageRe.matches(l) -> {
                val m = imageRe.find(l)!!
                out.add(Block.Image(m.groupValues[1], m.groupValues[2]))
                i++
            }
            ruleRe.matches(l) -> { out.add(Block.Rule); i++ }
            l.startsWith(">") -> {
                val q = mutableListOf<String>()
                while (i < lines.size && lines[i].startsWith(">")) { q.add(lines[i].removePrefix(">").trim()); i++ }
                out.add(Block.Quote(q))
            }
            bulletRe.matches(l) -> {
                val text = bulletRe.find(l)!!.groupValues[1]
                val t = taskRe.find(text)
                out.add(
                    if (t != null) Block.Task(i, t.groupValues[1] != " ", t.groupValues[2])
                    else Block.Bullet(text)
                )
                i++
            }
            numberedRe.matches(l) -> {
                val m = numberedRe.find(l)!!
                out.add(Block.Numbered(m.groupValues[1].toInt(), m.groupValues[2]))
                i++
            }
            l.isBlank() -> i++
            else -> {
                val p = mutableListOf<String>()
                while (i < lines.size && lines[i].isNotBlank() && !isBlockStart(lines[i])) { p.add(lines[i]); i++ }
                if (p.isEmpty()) { p.add(lines[i]); i++ }
                out.add(Block.Para(p))
            }
        }
    }
    return out
}

private val inlineRe = Regex(
    "(`[^`]+`)|(\\*\\*.+?\\*\\*)|(\\*[^*\\s][^*]*?\\*)|(~~.+?~~)|(\\[[^\\]]+]\\((https?://[^)\\s]+)\\))"
)

private fun inline(text: String, linkColor: Color, codeBg: Color): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (m in inlineRe.findAll(text)) {
        append(text.substring(last, m.range.first))
        val s = m.value
        when {
            s.startsWith("`") -> withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg, fontSize = 0.9.em)
            ) { append(s.substring(1, s.length - 1)) }
            s.startsWith("**") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(s.substring(2, s.length - 2)) }
            s.startsWith("~~") -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(s.substring(2, s.length - 2)) }
            s.startsWith("*") -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(s.substring(1, s.length - 1)) }
            else -> {
                val label = s.substring(1, s.indexOf("]("))
                val url = m.groupValues[6]
                withLink(
                    LinkAnnotation.Url(
                        url,
                        TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                    )
                ) { append(label) }
            }
        }
        last = m.range.last + 1
    }
    append(text.substring(last))
}

@Composable
fun MarkdownView(body: String, onToggleTask: (line: Int, done: Boolean) -> Unit, modifier: Modifier = Modifier) {
    val blocks = remember(body) { parse(body) }
    val scheme = MaterialTheme.colorScheme
    val serif = FontFamily.Serif
    val base = MaterialTheme.typography.bodyLarge.copy(fontFamily = serif, fontSize = 18.sp, lineHeight = 29.sp, color = scheme.onBackground)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEach { b ->
            when (b) {
                is Block.Heading -> Text(
                    inline(b.text, scheme.primary, scheme.surfaceVariant),
                    style = base.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = when (b.level) { 1 -> 27.sp; 2 -> 23.sp; 3 -> 20.sp; else -> 17.sp },
                        lineHeight = 32.sp,
                    ),
                    modifier = Modifier.padding(top = 8.dp)
                )
                is Block.Para -> Text(inline(b.lines.joinToString("\n"), scheme.primary, scheme.surfaceVariant), style = base)
                is Block.Quote -> Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.width(3.dp).height(24.dp).background(scheme.primary))
                    Text(
                        inline(b.lines.joinToString("\n"), scheme.primary, scheme.surfaceVariant),
                        style = base.copy(color = scheme.onSurfaceVariant),
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
                is Block.Code -> Box(
                    Modifier.fillMaxWidth()
                        .background(scheme.surfaceVariant, RoundedCornerShape(10.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(b.text, style = base.copy(fontFamily = FontFamily.Monospace, fontSize = 14.sp, lineHeight = 20.sp))
                }
                is Block.Bullet -> Row(Modifier.padding(start = 4.dp)) {
                    Text("•", style = base, modifier = Modifier.width(22.dp))
                    Text(inline(b.text, scheme.primary, scheme.surfaceVariant), style = base)
                }
                is Block.Numbered -> Row(Modifier.padding(start = 4.dp)) {
                    Text("${b.n}.", style = base, modifier = Modifier.width(28.dp))
                    Text(inline(b.text, scheme.primary, scheme.surfaceVariant), style = base)
                }
                is Block.Task -> Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = b.done, onCheckedChange = { onToggleTask(b.line, it) })
                    Text(
                        inline(b.text, scheme.primary, scheme.surfaceVariant),
                        style = base.copy(
                            color = if (b.done) scheme.onSurfaceVariant else scheme.onBackground,
                            textDecoration = if (b.done) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                is Block.Image -> AttachmentImage(b.name, b.alt)
                Block.Rule -> Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))
            }
        }
    }
}

/** Image d'une note, lue dans files/attachments/ hors du thread principal. */
@Composable
private fun AttachmentImage(name: String, alt: String) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, name) {
        value = withContext(Dispatchers.IO) { Attachments.decode(ctx, name) }
    }
    val b = bmp
    if (b != null) {
        Image(
            bitmap = b,
            contentDescription = alt.ifBlank { "Image" },
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)),
            contentScale = ContentScale.FillWidth,
        )
    } else {
        Text(
            "[image introuvable : $name]",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
    }
}
