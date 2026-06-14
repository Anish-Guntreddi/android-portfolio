package dev.anish.knowflow.ui.markdown

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Document
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text as CmText
import org.commonmark.parser.Parser

private val WIKILINK_REGEX = Regex("""\[\[([^\]|]+)(?:\|[^\]]+)?]]""")
private const val WIKILINK_ANNOTATION = "wikilink"
private const val LINK_ANNOTATION = "link"

// Placeholder prefix chosen to be uncommon in natural text
private const val PLACEHOLDER_PREFIX = "WIKILINK_"
private const val PLACEHOLDER_SUFFIX = "_"

private data class WikiLinkData(
    val placeholderToTarget: Map<String, String>,
    val processedText: String,
)

/**
 * Preprocesses markdown to replace [[wiki-links]] with unique placeholders
 * that survive commonmark parsing, returning the modified text and a mapping.
 */
private fun extractWikiLinks(markdown: String): WikiLinkData {
    val map = mutableMapOf<String, String>()
    var index = 0
    val result = WIKILINK_REGEX.replace(markdown) { matchResult ->
        val target = matchResult.groupValues[1].trim()
        val placeholder = "$PLACEHOLDER_PREFIX${index}$PLACEHOLDER_SUFFIX"
        map[placeholder] = target
        index++
        placeholder
    }
    return WikiLinkData(map, result)
}

@Composable
fun MarkdownBody(
    markdown: String,
    onWikiLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wikiData = extractWikiLinks(markdown)
    val parser = Parser.builder().build()
    val document = parser.parse(wikiData.processedText) as Document
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(modifier = modifier) {
        var child = document.firstChild
        while (child != null) {
            RenderBlock(
                node = child,
                wikiMap = wikiData.placeholderToTarget,
                onWikiLinkClick = onWikiLinkClick,
                primaryColor = primaryColor,
            )
            child = child.next
        }
    }
}

@Composable
private fun RenderBlock(
    node: Node,
    wikiMap: Map<String, String>,
    onWikiLinkClick: (String) -> Unit,
    primaryColor: Color,
) {
    when (node) {
        is Heading -> {
            val style = when (node.level) {
                1 -> MaterialTheme.typography.headlineLarge
                2 -> MaterialTheme.typography.headlineMedium
                else -> MaterialTheme.typography.headlineSmall
            }
            val text = buildInlineAnnotatedString(node, wikiMap, primaryColor)
            RenderClickableText(
                annotatedString = text,
                style = style,
                onWikiLinkClick = onWikiLinkClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            )
        }

        is Paragraph -> {
            val text = buildInlineAnnotatedString(node, wikiMap, primaryColor)
            RenderClickableText(
                annotatedString = text,
                style = MaterialTheme.typography.bodyMedium,
                onWikiLinkClick = onWikiLinkClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
            )
        }

        is FencedCodeBlock -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(8.dp),
                ) {
                    Text(
                        text = node.literal.trimEnd(),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        is IndentedCodeBlock -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(8.dp),
                ) {
                    Text(
                        text = node.literal.trimEnd(),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        is BulletList -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
            ) {
                var item = node.firstChild
                while (item != null) {
                    if (item is ListItem) {
                        RenderListItem(
                            listItem = item,
                            wikiMap = wikiMap,
                            onWikiLinkClick = onWikiLinkClick,
                            prefix = "• ",
                            primaryColor = primaryColor,
                        )
                    }
                    item = item.next
                }
            }
        }

        is OrderedList -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
            ) {
                var item = node.firstChild
                var counter = node.startNumber
                while (item != null) {
                    if (item is ListItem) {
                        RenderListItem(
                            listItem = item,
                            wikiMap = wikiMap,
                            onWikiLinkClick = onWikiLinkClick,
                            prefix = "$counter. ",
                            primaryColor = primaryColor,
                        )
                        counter++
                    }
                    item = item.next
                }
            }
        }

        else -> {
            var child = node.firstChild
            while (child != null) {
                RenderBlock(
                    node = child,
                    wikiMap = wikiMap,
                    onWikiLinkClick = onWikiLinkClick,
                    primaryColor = primaryColor,
                )
                child = child.next
            }
        }
    }
}

@Composable
private fun RenderListItem(
    listItem: ListItem,
    wikiMap: Map<String, String>,
    onWikiLinkClick: (String) -> Unit,
    prefix: String,
    primaryColor: Color,
) {
    val inlineText = buildInlineAnnotatedString(listItem, wikiMap, primaryColor)
    val prefixed = buildAnnotatedString {
        append(prefix)
        append(inlineText)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, bottom = 2.dp),
    ) {
        RenderClickableText(
            annotatedString = prefixed,
            style = MaterialTheme.typography.bodyMedium,
            onWikiLinkClick = onWikiLinkClick,
        )
    }
}

@Composable
private fun RenderClickableText(
    annotatedString: AnnotatedString,
    style: TextStyle,
    onWikiLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    ClickableText(
        text = annotatedString,
        style = style.copy(color = onSurface),
        modifier = modifier,
        onClick = { offset ->
            annotatedString
                .getStringAnnotations(WIKILINK_ANNOTATION, offset, offset)
                .firstOrNull()
                ?.let { onWikiLinkClick(it.item) }
        },
    )
}

/**
 * Builds an [AnnotatedString] from the inline children of [parent],
 * resolving wiki-link placeholders and applying inline styles.
 */
private fun buildInlineAnnotatedString(
    parent: Node,
    wikiMap: Map<String, String>,
    primaryColor: Color,
): AnnotatedString = buildAnnotatedString {
    appendInlineChildren(parent.firstChild, wikiMap, primaryColor)
}

private fun AnnotatedString.Builder.appendInlineChildren(
    node: Node?,
    wikiMap: Map<String, String>,
    primaryColor: Color,
) {
    var current = node
    while (current != null) {
        when (current) {
            is CmText -> {
                appendTextWithWikiLinks(current.literal, wikiMap, primaryColor)
            }

            is StrongEmphasis -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendInlineChildren(current.firstChild, wikiMap, primaryColor)
                }
            }

            is Emphasis -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendInlineChildren(current.firstChild, wikiMap, primaryColor)
                }
            }

            is Code -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = Color(0x22888888),
                    ),
                ) {
                    append(current.literal)
                }
            }

            is Link -> {
                val url = current.destination
                pushStringAnnotation(LINK_ANNOTATION, url)
                withStyle(
                    SpanStyle(
                        color = primaryColor,
                        textDecoration = TextDecoration.Underline,
                    ),
                ) {
                    appendInlineChildren(current.firstChild, wikiMap, primaryColor)
                }
                pop()
            }

            is SoftLineBreak -> {
                append(" ")
            }

            is HardLineBreak -> {
                append("\n")
            }

            else -> {
                appendInlineChildren(current.firstChild, wikiMap, primaryColor)
            }
        }
        current = current.next
    }
}

/**
 * Splits [raw] text on known wiki-link placeholders and renders each
 * placeholder as a primary-colored, annotated, clickable span.
 */
private fun AnnotatedString.Builder.appendTextWithWikiLinks(
    raw: String,
    wikiMap: Map<String, String>,
    primaryColor: Color,
) {
    if (wikiMap.isEmpty() || !raw.contains(PLACEHOLDER_PREFIX)) {
        append(raw)
        return
    }

    val sortedPlaceholders = wikiMap.keys.sortedByDescending { it.length }
    var remaining = raw

    while (remaining.isNotEmpty()) {
        var matchFound = false
        for (placeholder in sortedPlaceholders) {
            val idx = remaining.indexOf(placeholder)
            if (idx != -1) {
                // Append text before placeholder
                if (idx > 0) {
                    append(remaining.substring(0, idx))
                }
                // Append wiki-link as annotated span
                val target = wikiMap[placeholder] ?: placeholder
                pushStringAnnotation(WIKILINK_ANNOTATION, target)
                withStyle(
                    SpanStyle(
                        color = primaryColor,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.Medium,
                    ),
                ) {
                    append(target)
                }
                pop()
                remaining = remaining.substring(idx + placeholder.length)
                matchFound = true
                break
            }
        }
        if (!matchFound) {
            append(remaining)
            remaining = ""
        }
    }
}
