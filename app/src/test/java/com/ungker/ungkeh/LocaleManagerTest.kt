package com.ungker.ungkeh

import java.io.File
import java.util.regex.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Guard: no translation tag (e.g. "notif_prayer_title", "example_example") may
 * ever reach the UI or notifications.
 *
 * Two layers:
 *  1. Static source scan - every literal key passed to L()/LF()/safeL()/safeLF()
 *     must exist in the LocaleManager strings map.
 *  2. Value quality - every map value must be non-blank, not equal to its own
 *     key, and not snake_case-shaped (a tag that was left unresolved).
 */
class LocaleManagerTest {

    private fun sourceRoot(): File {
        // Unit tests run with the module dir (app/) as CWD.
        val cwd = File("").absoluteFile
        val direct = File(cwd, "src/main/java")
        if (direct.isDirectory) return direct
        val viaApp = File(cwd, "app/src/main/java")
        if (viaApp.isDirectory) return viaApp
        fail("Cannot locate src/main/java from ${cwd.absolutePath}")
        throw IllegalStateException("unreachable")
    }

    private fun definedKeys(root: File): Set<String> {
        val file = File(root, "com/ungker/ungkeh/LocaleManager.kt")
        val text = file.readText()
        val pattern = Pattern.compile("(?m)^\\s*\"([a-z0-9_]+)\"\\s*to\\s*Pair\\s*\\(")
        return pattern.matcher(text).let { m ->
            buildSet { while (m.find()) add(m.group(1)!!) }
        }
    }

    private fun usedKeys(root: File): Set<String> {
        val pattern = Pattern.compile("(?<![A-Za-z])(L|LF|safeL|safeLF)\\(\\s*\"([a-z0-9_]+)\"")
        val result = mutableSetOf<String>()
        root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                pattern.matcher(file.readText()).let { m ->
                    while (m.find()) result.add(m.group(2)!!)
                }
            }
        return result
    }

    @Test
    fun allUsedKeysAreDefined() {
        val root = sourceRoot()
        val defined = definedKeys(root)
        val used = usedKeys(root)
        val missing = used - defined
        assertTrue(
            "Translation keys used in code but MISSING from LocaleManager. " +
                "These would render as raw tags in UI/notifications: ${missing.sorted()}",
            missing.isEmpty()
        )
        assertTrue("No keys found - scan is broken", defined.isNotEmpty())
    }

    @Test
    fun noValueLooksLikeATag() {
        val stringsField = LocaleManager::class.java.getDeclaredField("strings")
        stringsField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val strings = stringsField.get(LocaleManager) as Map<String, Pair<String, String>>

        assertTrue("LocaleManager map is empty", strings.isNotEmpty())

        val snakeCase = Pattern.compile("^[a-z]+_[a-z0-9_]+$")
        val problems = mutableListOf<String>()
        for ((key, pair) in strings) {
            for ((lang, value) in listOf("en" to pair.first, "id" to pair.second)) {
                if (value.isBlank()) {
                    problems += "[$key] $lang value is blank"
                } else if (value == key) {
                    problems += "[$key] $lang value equals the key (tag not resolved)"
                } else if (snakeCase.matcher(value).matches()) {
                    problems += "[$key] $lang value looks like a tag: \"$value\""
                }
            }
        }
        assertTrue(
            "LocaleManager values that would leak as tags:\n" + problems.joinToString("\n"),
            problems.isEmpty()
        )
    }

    @Test
    fun languageFilesHaveBothTranslations() {
        val stringsField = LocaleManager::class.java.getDeclaredField("strings")
        stringsField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val strings = stringsField.get(LocaleManager) as Map<String, Pair<String, String>>

        val missingEn = strings.filterValues { it.first.isBlank() }.keys
        val missingId = strings.filterValues { it.second.isBlank() }.keys
        assertEquals("Keys missing English translation", emptySet<String>(), missingEn)
        assertEquals("Keys missing Indonesian translation", emptySet<String>(), missingId)
    }

    /** mapOf() silently keeps the last duplicate, so an old translation can win unnoticed. */
    @Test
    fun noDuplicateKeys() {
        val text = File(sourceRoot(), "com/ungker/ungkeh/LocaleManager.kt").readText()
        val keys = Regex("(?m)^\\s*\"([a-z0-9_]+)\"\\s*to\\s*Pair").findAll(text).map { it.groupValues[1] }.toList()
        assertEquals(emptySet<String>(), keys.groupingBy { it }.eachCount().filterValues { it > 1 }.keys)
    }

    /** UI rule: emoji are never used as icons, use Material Icons instead. */
    @Test
    fun noEmojiInSources() {
        val emoji = Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{231A}-\\x{23FF}\\x{25B6}\\x{25C0}\\x{FE0F}]")
        val hits = sourceRoot().walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            file.readLines().mapIndexedNotNull { i, line -> if (emoji.containsMatchIn(line)) "${file.name}:${i + 1}" else null }
        }.toList()
        assertEquals(emptyList<String>(), hits)
    }

    /** Both languages must use the same {0}, {1} placeholders. */
    @Test
    fun placeholdersMatch() {
        val stringsField = LocaleManager::class.java.getDeclaredField("strings")
        stringsField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val strings = stringsField.get(LocaleManager) as Map<String, Pair<String, String>>
        val placeholder = Regex("\\{\\d\\}")
        val mismatched = strings.filterValues { (en, id) ->
            placeholder.findAll(en).map { it.value }.toSet() != placeholder.findAll(id).map { it.value }.toSet()
        }.keys
        assertEquals(emptySet<String>(), mismatched)
    }
}
