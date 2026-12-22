package cl.nheox.quests.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.components.EdgeScrollbar
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.KeyCap
import cl.nheox.quests.ui.components.KeyLabels
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.focusRing
import cl.nheox.quests.ui.screens.PaneBar
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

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
 * which would bring its own typography with it. A quotation is a note for
 * whoever reads the file outside the app, and is left out here.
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
                line.isBlank() || line.startsWith("> ") -> flushParagraph()
                else -> paragraph.append(' ').append(line.trim())
            }
        }
        flushSection()
        return out
    }

    /** `**bold**`, `*italic*` and `` `code` ``. A key in code is shown the way this computer writes it. */
    @Composable
    public fun inline(text: String): AnnotatedString {
        val typed = SpanStyle(fontFamily = FontFamily.Monospace, color = theme.progression)
        val strong = SpanStyle(fontWeight = FontWeight.SemiBold, color = theme.text)
        return buildAnnotatedString {
            var i = 0
            while (i < text.length) {
                when {
                    text.startsWith("**", i) && text.indexOf("**", i + 2) > 0 -> {
                        val end = text.indexOf("**", i + 2)
                        withStyle(strong) { append(text.substring(i + 2, end)) }
                        i = end + 2
                    }
                    text[i] == '`' && text.indexOf('`', i + 1) > 0 -> {
                        val end = text.indexOf('`', i + 1)
                        val code = text.substring(i + 1, end)
                        val isKey = KeyLabels.isKey(code)
                        withStyle(if (isKey) strong else typed) { append(if (isKey) KeyLabels.format(code) else code) }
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
 * The manual beside the app, on F1 — a column, not a screen, so what is being
 * read about stays in view while it is read about.
 *
 * It opens as its own table of contents. A topic unfolds where it stands, and
 * a search unfolds every topic that mentions the word.
 */
@Composable
internal fun ManualPane(app: AppState, commands: Commands, modifier: Modifier = Modifier) {
    val text = strings
    var query by remember { mutableStateOf("") }
    val term = query.trim().lowercase()
    var opened by remember { mutableStateOf<String?>(null) }
    // What a search found, and was folded again.
    var folded by remember(term) { mutableStateOf(emptySet<String>()) }
    val sections = remember(term) { Manual.sections.filter { term.isEmpty() || term in it.plainText } }
    val keys = remember(commands, term) {
        Shortcuts.reference(commands, text).mapNotNull { group ->
            val rows = group.rows.filter { (_, does) -> term.isEmpty() || term in does.lowercase() || term in text.manualKeyboard.lowercase() }
            group.copy(rows = rows).takeIf { rows.isNotEmpty() }
        }
    }
    fun isOpen(topic: String) = if (term.isEmpty()) topic == opened else topic !in folded
    fun toggle(topic: String) {
        when {
            term.isEmpty() -> opened = topic.takeIf { it != opened }
            topic in folded -> folded -= topic
            else -> folded += topic
        }
    }

    Column(modifier.fillMaxSize()) {
        PaneBar {
            Text(text.navManual, style = MaterialTheme.typography.titleMedium, color = theme.text, modifier = Modifier.weight(1f))
            IconAction(Glyph.CROSS, text.actionClose, shortcut = "F1", onClick = { app.toggleManual() })
        }
        QuestTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = text.manualSearch,
            leading = Glyph.SEARCH,
            modifier = Modifier.padding(horizontal = Space.lg).padding(bottom = Space.md),
        )
        val list = rememberLazyListState()
        Box(Modifier.weight(1f)) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = list,
                contentPadding = PaddingValues(start = Space.sm, end = Space.sm, bottom = Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.xxs),
            ) {
                items(sections, key = { it.title }) { section ->
                    if (section.title.isEmpty()) {
                        ManualText(section, Modifier.padding(start = Space.sm, end = Space.sm, bottom = Space.md))
                    } else {
                        Topic(section.title, open = isOpen(section.title), onToggle = { toggle(section.title) }) {
                            ManualText(section)
                        }
                    }
                }
                if (keys.isNotEmpty()) {
                    item(key = "keys") {
                        val title = text.manualKeyboard
                        Topic(title, open = isOpen(title), onToggle = { toggle(title) }) {
                            keys.forEach { KeyTable(it) }
                        }
                    }
                }
                if (sections.isEmpty() && keys.isEmpty()) {
                    item(key = "none") {
                        Text(
                            text.messageNoResults,
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textFaint,
                            modifier = Modifier.padding(Space.sm),
                        )
                    }
                }
            }
            EdgeScrollbar(list)
        }
    }
}

@Composable
private fun Topic(title: String, open: Boolean, onToggle: () -> Unit, content: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.md)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .background(if (hovered) theme.track else Color.Transparent, shape)
            .focusRing(shape)
            .clickableRow(interaction = interaction, onClick = onToggle)
            .padding(horizontal = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        QuestIcon(if (open) Glyph.CHEVRON_DOWN else Glyph.CHEVRON_RIGHT, size = 10.dp, tint = theme.textFaint)
        Text(title, style = MaterialTheme.typography.titleSmall, color = theme.text)
    }
    if (open) Column(Modifier.padding(start = TopicIndent, end = Space.sm, top = Space.xs, bottom = Space.md)) { content() }
}

/** What a topic unfolds lines up with its title, past the arrow. */
private val TopicIndent = 26.dp

@Composable
private fun ManualText(section: ManualSection, modifier: Modifier = Modifier) {
    val prose = MaterialTheme.typography.bodyMedium.copy(lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.12f)
    Column(modifier) {
        section.blocks.forEachIndexed { index, block ->
            val before = section.blocks.getOrNull(index - 1)
            if (before != null) {
                // The items of a list stand closer together than paragraphs do.
                Spacer(Modifier.height(if (block is ManualBlock.Bullet && before is ManualBlock.Bullet) Space.xs else Space.sm + Space.xxs))
            }
            when (block) {
                is ManualBlock.Paragraph -> Text(Manual.inline(block.text), style = prose, color = theme.textMuted)
                is ManualBlock.Bullet -> Row {
                    Text("•", style = prose, color = theme.textFaint, modifier = Modifier.width(14.dp))
                    Text(Manual.inline(block.text), style = prose, color = theme.textMuted)
                }
            }
        }
    }
}

@Composable
private fun KeyTable(group: KeyGroup) {
    Text(
        group.name,
        style = MaterialTheme.typography.labelMedium,
        color = theme.textFaint,
        modifier = Modifier.padding(top = Space.sm, bottom = Space.xs),
    )
    group.rows.forEach { (keys, does) ->
        Row(Modifier.fillMaxWidth().heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(does, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted, modifier = Modifier.weight(1f).padding(end = Space.sm))
            KeyCap(keys)
        }
    }
}
