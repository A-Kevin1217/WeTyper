package com.kevcore.wetyper

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text as MarkdownText
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser

internal sealed interface UpdateMarkdownBlock {
    data class HeadingBlock(
        val level: Int,
        val content: List<UpdateMarkdownInline>
    ) : UpdateMarkdownBlock

    data class ParagraphBlock(
        val content: List<UpdateMarkdownInline>
    ) : UpdateMarkdownBlock

    data class ListBlock(
        val ordered: Boolean,
        val startNumber: Int,
        val items: List<List<UpdateMarkdownBlock>>
    ) : UpdateMarkdownBlock

    data class QuoteBlock(
        val content: List<UpdateMarkdownBlock>
    ) : UpdateMarkdownBlock

    data class CodeBlock(
        val code: String
    ) : UpdateMarkdownBlock

    data object Divider : UpdateMarkdownBlock
}

internal data class UpdateMarkdownInline(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val destination: String? = null
)

internal object UpdateMarkdownParser {
    private val parser = Parser.builder().build()

    fun parse(source: String): List<UpdateMarkdownBlock> =
        parseBlocks(parser.parse(source))

    private fun parseBlocks(parent: Node): List<UpdateMarkdownBlock> {
        val result = mutableListOf<UpdateMarkdownBlock>()
        var child = parent.firstChild
        while (child != null) {
            when (child) {
                is Heading -> result += UpdateMarkdownBlock.HeadingBlock(
                    level = child.level,
                    content = parseInline(child)
                )
                is Paragraph -> result += UpdateMarkdownBlock.ParagraphBlock(parseInline(child))
                is BulletList -> result += parseList(child, ordered = false, startNumber = 1)
                is OrderedList -> result += parseList(
                    child,
                    ordered = true,
                    startNumber = child.markerStartNumber ?: 1
                )
                is BlockQuote -> result += UpdateMarkdownBlock.QuoteBlock(parseBlocks(child))
                is FencedCodeBlock -> result += UpdateMarkdownBlock.CodeBlock(child.literal)
                is IndentedCodeBlock -> result += UpdateMarkdownBlock.CodeBlock(child.literal)
                is ThematicBreak -> result += UpdateMarkdownBlock.Divider
                is HtmlBlock -> {
                    if (child.literal.isNotBlank()) {
                        result += UpdateMarkdownBlock.ParagraphBlock(
                            listOf(UpdateMarkdownInline(child.literal))
                        )
                    }
                }
                else -> result += parseBlocks(child)
            }
            child = child.next
        }
        return result
    }

    private fun parseList(
        list: Node,
        ordered: Boolean,
        startNumber: Int
    ): UpdateMarkdownBlock.ListBlock {
        val items = mutableListOf<List<UpdateMarkdownBlock>>()
        var child = list.firstChild
        while (child != null) {
            if (child is ListItem) {
                items += parseBlocks(child)
            }
            child = child.next
        }
        return UpdateMarkdownBlock.ListBlock(
            ordered = ordered,
            startNumber = startNumber,
            items = items
        )
    }

    private data class InlineStyle(
        val bold: Boolean = false,
        val italic: Boolean = false,
        val code: Boolean = false,
        val destination: String? = null
    )

    private fun parseInline(parent: Node): List<UpdateMarkdownInline> {
        val result = mutableListOf<UpdateMarkdownInline>()
        appendInlineChildren(parent, InlineStyle(), result)
        return result
    }

    private fun appendInlineChildren(
        parent: Node,
        style: InlineStyle,
        destination: MutableList<UpdateMarkdownInline>
    ) {
        var child = parent.firstChild
        while (child != null) {
            when (child) {
                is MarkdownText -> destination.appendInline(child.literal, style)
                is SoftLineBreak, is HardLineBreak -> destination.appendInline("\n", style)
                is Code -> destination.appendInline(child.literal, style.copy(code = true))
                is Emphasis -> appendInlineChildren(child, style.copy(italic = true), destination)
                is StrongEmphasis -> appendInlineChildren(child, style.copy(bold = true), destination)
                is Link -> appendInlineChildren(
                    child,
                    style.copy(destination = child.destination),
                    destination
                )
                is Image -> {
                    val altText = collectPlainText(child).ifBlank { "图片" }
                    destination.appendInline(
                        text = altText,
                        style = style.copy(destination = child.destination)
                    )
                }
                is HtmlInline -> destination.appendInline(child.literal, style)
                else -> appendInlineChildren(child, style, destination)
            }
            child = child.next
        }
    }

    private fun collectPlainText(parent: Node): String = buildString {
        var child = parent.firstChild
        while (child != null) {
            when (child) {
                is MarkdownText -> append(child.literal)
                is Code -> append(child.literal)
                is SoftLineBreak, is HardLineBreak -> append(' ')
                else -> append(collectPlainText(child))
            }
            child = child.next
        }
    }

    private fun MutableList<UpdateMarkdownInline>.appendInline(
        text: String,
        style: InlineStyle
    ) {
        if (text.isEmpty()) return
        val inline = UpdateMarkdownInline(
            text = text,
            bold = style.bold,
            italic = style.italic,
            code = style.code,
            destination = style.destination
        )
        val last = lastOrNull()
        if (
            last != null &&
            last.bold == inline.bold &&
            last.italic == inline.italic &&
            last.code == inline.code &&
            last.destination == inline.destination
        ) {
            this[lastIndex] = last.copy(text = last.text + inline.text)
        } else {
            add(inline)
        }
    }
}

@Composable
internal fun UpdateMarkdown(
    markdown: String,
    textColor: Color,
    accentColor: Color,
    codeBackgroundColor: Color,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { UpdateMarkdownParser.parse(markdown) }
    SelectionContainer {
        UpdateMarkdownBlocks(
            blocks = blocks,
            textColor = textColor,
            accentColor = accentColor,
            codeBackgroundColor = codeBackgroundColor,
            modifier = modifier
        )
    }
}

@Composable
private fun UpdateMarkdownBlocks(
    blocks: List<UpdateMarkdownBlock>,
    textColor: Color,
    accentColor: Color,
    codeBackgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is UpdateMarkdownBlock.HeadingBlock -> UpdateMarkdownInlineText(
                    content = block.content,
                    textColor = textColor,
                    accentColor = accentColor,
                    codeBackgroundColor = codeBackgroundColor,
                    fontSizeSp = when (block.level) {
                        1 -> 18
                        2 -> 16
                        else -> 14
                    },
                    lineHeightSp = when (block.level) {
                        1 -> 24
                        2 -> 22
                        else -> 20
                    },
                    fontWeight = FontWeight.SemiBold
                )
                is UpdateMarkdownBlock.ParagraphBlock -> UpdateMarkdownInlineText(
                    content = block.content,
                    textColor = textColor,
                    accentColor = accentColor,
                    codeBackgroundColor = codeBackgroundColor
                )
                is UpdateMarkdownBlock.ListBlock -> {
                    block.items.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = if (block.ordered) {
                                    "${block.startNumber + index}."
                                } else {
                                    "\u2022"
                                },
                                modifier = Modifier.width(22.dp),
                                color = accentColor,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                            UpdateMarkdownBlocks(
                                blocks = item,
                                textColor = textColor,
                                accentColor = accentColor,
                                codeBackgroundColor = codeBackgroundColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                is UpdateMarkdownBlock.QuoteBlock -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(accentColor.copy(alpha = 0.55f))
                        )
                        Spacer(Modifier.width(10.dp))
                        UpdateMarkdownBlocks(
                            blocks = block.content,
                            textColor = textColor.copy(alpha = 0.86f),
                            accentColor = accentColor,
                            codeBackgroundColor = codeBackgroundColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is UpdateMarkdownBlock.CodeBlock -> {
                    Text(
                        text = block.code.trimEnd(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .background(codeBackgroundColor)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        color = textColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        letterSpacing = 0.sp
                    )
                }
                UpdateMarkdownBlock.Divider -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(textColor.copy(alpha = 0.14f))
                )
            }
        }
    }
}

@Composable
private fun UpdateMarkdownInlineText(
    content: List<UpdateMarkdownInline>,
    textColor: Color,
    accentColor: Color,
    codeBackgroundColor: Color,
    fontSizeSp: Int = 13,
    lineHeightSp: Int = 19,
    fontWeight: FontWeight = FontWeight.Normal
) {
    val annotated = remember(content, textColor, accentColor, codeBackgroundColor) {
        content.toAnnotatedString(
            textColor = textColor,
            accentColor = accentColor,
            codeBackgroundColor = codeBackgroundColor
        )
    }
    Text(
        text = annotated,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(
            color = textColor,
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeightSp.sp,
            fontWeight = fontWeight,
            letterSpacing = 0.sp
        )
    )
}

private fun List<UpdateMarkdownInline>.toAnnotatedString(
    textColor: Color,
    accentColor: Color,
    codeBackgroundColor: Color
): AnnotatedString = buildAnnotatedString {
    this@toAnnotatedString.forEach { inline ->
        val start = length
        append(inline.text)
        val end = length
        addStyle(
            SpanStyle(
                color = if (inline.destination.isNullOrBlank()) textColor else accentColor,
                fontWeight = if (inline.bold) FontWeight.SemiBold else null,
                fontStyle = if (inline.italic) FontStyle.Italic else null,
                fontFamily = if (inline.code) FontFamily.Monospace else null,
                background = if (inline.code) codeBackgroundColor else Color.Unspecified,
                textDecoration = if (inline.destination.isNullOrBlank()) {
                    TextDecoration.None
                } else {
                    TextDecoration.Underline
                }
            ),
            start = start,
            end = end
        )
        inline.destination
            ?.takeIf { it.isNotBlank() }
            ?.let { destination ->
                addLink(
                    LinkAnnotation.Url(
                        url = destination,
                        styles = TextLinkStyles(
                            style = SpanStyle(color = accentColor),
                            pressedStyle = SpanStyle(color = accentColor.copy(alpha = 0.72f))
                        )
                    ),
                    start = start,
                    end = end
                )
            }
    }
}
