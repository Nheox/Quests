package cl.nheox.quests.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.components.ChoiceChip
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.KeyCap
import cl.nheox.quests.ui.components.KeyLabels
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import kotlinx.coroutines.launch

/** One heading of the manual and what is under it. */
public data class ManualSection(val title: String, val blocks: List<ManualBlock>) {
    public val plainText: String by lazy { (listOf(title) + blocks.map { it.text }).joinToString("\n").lowercase() }
}

public sealed interface ManualBlock {
    public val text: String

    public data class Paragraph(override val text: String) : ManualBlock

    public data class Bullet(override val text: String) : ManualBlock
}

/**
 * The manual, read from the `MANUAL.md` bundled at build time from `docs/`.
 *
 * The Markdown is the small subset the manual uses — headings, paragraphs,
 * bullets, bold, italics and code — parsed here rather than by a library,
 * which would bring its own typography with it.
 */
public object Manual {
    public val sections: List<ManualSection> by lazy {
        val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream("MANUAL.md")
            ?: Manual::class.java.getResourceAsStream("/MANUAL.md")
        parse(stream?.bufferedReader()?.use { it.readText() }.orEmpty())
    }

    public fun parse(markdown: String): List<ManualSection> {
        val out = mutableListOf<ManualSection>()
        var title: String? = null
        var blocks = mutableListOf<ManualBlock>()
        val paragraph = StringBuilder()
        fun flushParagraph() {
            if (paragraph.isNotBlank()) blocks += ManualBlock.Paragraph(paragraph.toString().trim())
            paragraph.clear()
        }
        fun flushSection() {
            flushParagraph()
            if (title != null || blocks.isNotEmpty()) out += ManualSection(title.orEmpty(), blocks)
            blocks = mutableListOf()
        }
        markdown.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.startsWith("## ") -> {
                    flushSection()
                    title = line.removePrefix("## ").trim()
                }
                // The document's own title is the panel's; its intro becomes
                // an untitled first section.
                line.startsWith("# ") -> Unit
                line.startsWith("- ") -> {
                    flushParagraph()
                    blocks += ManualBlock.Bullet(line.removePrefix("- ").trim())
                }
                line.isBlank() -> flushParagraph()
                else -> paragraph.append(' ').append(line.trim())
            }
        }
        flushSection()
        return out
    }

    /** `**bold**`, `*italic*` and `` `code` ``, and `\\` for a literal backslash. */
    @Composable
    public fun inline(text: String): AnnotatedString {
        val code = theme.progression
        val strong = theme.text
        return buildAnnotatedString {
            var i = 0
            while (i < text.length) {
                when {
                    text.startsWith("\\\\", i) -> {
                        append('\\')
                        i += 2
                    }
                    text.startsWith("**", i) && text.indexOf("**", i + 2) > 0 -> {
                        val end = text.indexOf("**", i + 2)
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = strong)) { append(text.substring(i + 2, end)) }
                        i = end + 2
                    }
                    text[i] == '`' && text.indexOf('`', i + 1) > 0 -> {
                        val end = text.indexOf('`', i + 1)
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = code)) { append(text.substring(i + 1, end)) }
                        i = end + 1
                    }
                    text[i] == '*' && text.indexOf('*', i + 1) > 0 -> {
                        val end = text.indexOf('*', i + 1)
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }
                        i = end + 1
                    }
                    else -> {
                        append(text[i])
                        i++
                    }
                }
            }
        }
    }
}

/**
 * The manual beside the app, on F1 — a panel, not a screen, so the thing
 * being read about stays in view while it is read about. A search narrows
 * it to the sections that mention a word; the headings above jump to one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun ManualPanel(app: AppState, modifier: Modifier = Modifier) {
    val text = strings
    var query by remember { mutableStateOf("") }
    val keyboardTitle = text.manualKeyboard
    val all = remember { Manual.sections }
    val shown = remember(query, all) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) all else all.filter { q in it.plainText }
    }
    val showKeys = query.isBlank() || keyboardTitle.lowercase().contains(query.trim().lowercase()) ||
        Shortcuts.reference().any { (_, what) -> what.lowercase().contains(query.trim().lowercase()) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(
        modifier
            .width(ManualWidth)
            .fillMaxHeight()
            .background(theme.surface),
    ) {
        Row(
            Modifier.fillMaxWidth().height(Space.toolbarHeight).padding(start = Space.lg, end = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text.navManual, style = MaterialTheme.typography.titleMedium, color = theme.text, modifier = Modifier.weight(1f))
            IconAction(Glyph.CROSS, text.actionClose, shortcut = "F1", onClick = { app.toggleManual() })
        }
        HLine()
        Column(Modifier.padding(horizontal = Space.lg, vertical = Space.md)) {
            QuestTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = text.manualSearch,
                onFocusChange = { app.typing = it },
            )
            if (query.isBlank()) {
                Spacer(Modifier.height(Space.sm))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    shown.forEachIndexed { index, section ->
                        if (section.title.isNotEmpty()) {
                            ChoiceChip(section.title, selected = false, onClick = { scope.launch { listState.animateScrollToItem(index) } })
                        }
                    }
                    ChoiceChip(keyboardTitle, selected = false, onClick = { scope.launch { listState.animateScrollToItem(shown.size) } })
                }
            }
        }
        HLine()

        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            state = listState,
            contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.md),
        ) {
            itemsIndexed(shown, key = { _, section -> section.title }) { _, section ->
                Column(Modifier.padding(bottom = Space.lg)) {
                    if (section.title.isNotEmpty()) {
                        Text(
                            section.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.text,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = Space.sm),
                        )
                    }
                    section.blocks.forEach { block ->
                        when (block) {
                            is ManualBlock.Paragraph -> Text(
                                Manual.inline(block.text),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.15f),
                                color = theme.textMuted,
                                modifier = Modifier.padding(bottom = Space.sm),
                            )
                            is ManualBlock.Bullet -> Row(Modifier.padding(start = Space.xs, bottom = Space.xs)) {
                                Text("•", style = MaterialTheme.typography.bodyMedium, color = theme.textFaint, modifier = Modifier.width(14.dp))
                                Text(
                                    Manual.inline(block.text),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textMuted,
                                )
                            }
                        }
                    }
                }
            }
            if (showKeys) {
                item(key = "keyboard") {
                    Column {
                        Text(
                            keyboardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.text,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = Space.sm),
                        )
                        Shortcuts.reference().forEach { (keys, what) ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(what, style = MaterialTheme.typography.bodySmall, color = theme.textMuted, modifier = Modifier.weight(1f))
                                Box(
                                    Modifier.padding(start = Space.sm),
                                ) { KeyCap(KeyLabels.format(keys)) }
                            }
                        }
                    }
                }
            }
            if (shown.isEmpty() && !showKeys) {
                item(key = "none") {
                    Text(text.messageNoResults, style = MaterialTheme.typography.bodyMedium, color = theme.textFaint)
                }
            }
        }
    }
}

private val ManualWidth = 420.dp
