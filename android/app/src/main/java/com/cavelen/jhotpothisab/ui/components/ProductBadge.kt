package com.cavelen.jhotpothisab.ui.components

import android.icu.text.BreakIterator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale

internal object ProductIcons {
    private val word = Regex("[\\p{L}\\p{M}\\p{N}]+")
    private fun words(text: String): List<String> {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT).replace("\u200c", "").replace("\u200d", "")
        return word.findAll(normalized).map { it.value }.toList()
    }

    private val aliases by lazy {
        val stream = requireNotNull(javaClass.getResourceAsStream("/product-icons.tsv"))
        stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            buildMap {
                lines.filterNot { it.startsWith('#') || it.isBlank() }.forEach { line ->
                    val columns = line.split('\t')
                    for (alias in columns.drop(1)) {
                        put(words(alias).joinToString(" "), columns.first())
                    }
                }
            }
        }
    }
    private val maxWords by lazy { aliases.keys.maxOf { alias -> 1 + alias.count { it == ' ' } } }

    fun find(name: String): String? {
        val tokens = words(name)
        // Prefer specific phrases. On a tie, the last noun often identifies the product (e.g. apple juice).
        for (length in minOf(maxWords, tokens.size) downTo 1) {
            for (start in tokens.size - length downTo 0) {
                val phrase = tokens.subList(start, start + length).joinToString(" ")
                aliases[phrase]?.let { return it }
                if (phrase.endsWith("ies")) aliases[phrase.dropLast(3) + "y"]?.let { return it }
                if (phrase.endsWith("es")) aliases[phrase.dropLast(2)]?.let { return it }
                if (phrase.endsWith("s")) aliases[phrase.dropLast(1)]?.let { return it }
            }
        }
        return null
    }
}

@Composable
internal fun ProductBadge(name: String) {
    key(name) {
        val badge by produceState(initialValue = "") {
            value = withContext(Dispatchers.Default) {
                ProductIcons.find(name) ?: name.trim().let { text ->
                    val boundary = BreakIterator.getCharacterInstance().apply { setText(text) }.next()
                    if (boundary == BreakIterator.DONE) "" else text.substring(0, boundary).uppercase(Locale.ROOT)
                }
            }
        }
        Text(badge, fontSize = 18.sp, maxLines = 1, modifier = Modifier.clearAndSetSemantics {})
    }
}
