package com.chjulian.journal.data.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ResourceParityTest {

    private data class PluralEntry(
        val name: String,
        val items: Map<String, String>,
    )

    private data class LocaleResources(
        val folder: String,
        val strings: Map<String, String>,
        val nonTranslatableStrings: Set<String>,
        val plurals: Map<String, PluralEntry>,
    )

    private val specifierRegex = Regex("""%(?:\d+\$)?(?:\.\d+)?[sdfox]""")

    private val expectedLocales = listOf(
        "values",
        "values-es",
        "values-pt",
        "values-fr",
        "values-ja",
        "values-ar",
    )

    private val arabicQuantities = setOf("zero", "one", "two", "few", "many", "other")
    private val romanceAndEnQuantities = setOf("one", "other")

    private fun resolveResRoot(): File {
        val candidates = listOf(
            File("../resources/src/main/res"),
            File("resources/src/main/res"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate resources/src/main/res from ${File(".").absolutePath}")
    }

    private fun parseLocale(resRoot: File, folder: String): LocaleResources {
        val file = File(resRoot, "$folder/strings.xml")
        assertTrue("Missing strings.xml for $folder at ${file.absolutePath}", file.isFile)

        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val doc: Document = try {
            factory.newDocumentBuilder().parse(file)
        } catch (e: Exception) {
            throw AssertionError("Invalid XML in $folder/strings.xml: ${e.message}", e)
        }

        val strings = linkedMapOf<String, String>()
        val nonTranslatable = linkedSetOf<String>()
        val stringNodes = doc.getElementsByTagName("string")
        for (i in 0 until stringNodes.length) {
            val el = stringNodes.item(i) as Element
            val name = el.getAttribute("name")
            assertTrue("Empty string name in $folder/strings.xml", name.isNotBlank())
            if (strings.containsKey(name)) {
                fail("Duplicate string key '$name' in $folder/strings.xml")
            }
            if (el.getAttribute("translatable") == "false") {
                nonTranslatable.add(name)
            }
            strings[name] = el.textContent ?: ""
        }

        val plurals = linkedMapOf<String, PluralEntry>()
        val pluralNodes = doc.getElementsByTagName("plurals")
        for (i in 0 until pluralNodes.length) {
            val el = pluralNodes.item(i) as Element
            val name = el.getAttribute("name")
            assertTrue("Empty plurals name in $folder/strings.xml", name.isNotBlank())
            if (plurals.containsKey(name)) {
                fail("Duplicate plurals key '$name' in $folder/strings.xml")
            }
            val items = linkedMapOf<String, String>()
            val itemNodes = el.getElementsByTagName("item")
            for (j in 0 until itemNodes.length) {
                val itemEl = itemNodes.item(j) as Element
                val qty = itemEl.getAttribute("quantity")
                assertTrue("Empty quantity in plurals '$name' ($folder)", qty.isNotBlank())
                items[qty] = itemEl.textContent ?: ""
            }
            plurals[name] = PluralEntry(name = name, items = items)
        }

        return LocaleResources(
            folder = folder,
            strings = strings,
            nonTranslatableStrings = nonTranslatable,
            plurals = plurals,
        )
    }

    private fun extractSpecifiers(value: String): List<String> =
        specifierRegex.findAll(value).map { it.value }.sorted().toList()

    @Test
    fun allSixLocalesExistAndHaveFullParity() {
        val resRoot = resolveResRoot()
        val parsed = expectedLocales.associateWith { parseLocale(resRoot, it) }
        val base = parsed.getValue("values")

        val expectedStringKeys = base.strings.keys - base.nonTranslatableStrings
        val expectedPluralKeys = base.plurals.keys
        val errors = mutableListOf<String>()

        assertTrue(
            "Expected at least 1400 base strings, got ${base.strings.size}",
            base.strings.size >= 1400,
        )
        assertTrue(
            "Expected at least 35 base plurals, got ${base.plurals.size}",
            base.plurals.size >= 35,
        )

        for (folder in expectedLocales) {
            val loc = parsed.getValue(folder)
            if (folder != "values") {
                val actualStringKeys = loc.strings.keys - base.nonTranslatableStrings
                val missingStrings = expectedStringKeys - actualStringKeys
                val extraStrings = actualStringKeys - expectedStringKeys
                if (missingStrings.isNotEmpty()) {
                    errors.add("[$folder] missing strings (${missingStrings.size}): ${missingStrings.take(15)}")
                }
                if (extraStrings.isNotEmpty()) {
                    errors.add("[$folder] extra strings (${extraStrings.size}): ${extraStrings.take(15)}")
                }

                val missingPlurals = expectedPluralKeys - loc.plurals.keys
                val extraPlurals = loc.plurals.keys - expectedPluralKeys
                if (missingPlurals.isNotEmpty()) {
                    errors.add("[$folder] missing plurals (${missingPlurals.size}): ${missingPlurals.take(15)}")
                }
                if (extraPlurals.isNotEmpty()) {
                    errors.add("[$folder] extra plurals (${extraPlurals.size}): ${extraPlurals.take(15)}")
                }

                for (key in expectedStringKeys.intersect(actualStringKeys)) {
                    val baseVal = base.strings.getValue(key)
                    val locVal = loc.strings.getValue(key)
                    if (baseVal.isNotBlank() && locVal.isBlank()) {
                        errors.add("[$folder] blank translation for string/$key")
                    }
                    val baseSpecs = extractSpecifiers(baseVal)
                    val locSpecs = extractSpecifiers(locVal)
                    if (baseSpecs != locSpecs) {
                        errors.add("[$folder] format mismatch string/$key: base=$baseSpecs actual=$locSpecs")
                    }
                }
            }

            for (pluralKey in expectedPluralKeys.intersect(loc.plurals.keys)) {
                val basePlural = base.plurals.getValue(pluralKey)
                val locPlural = loc.plurals.getValue(pluralKey)
                val requiredQuantities = when (folder) {
                    "values-ar" -> arabicQuantities
                    "values-ja" -> setOf("other")
                    else -> romanceAndEnQuantities
                }
                val missingQty = requiredQuantities - locPlural.items.keys
                if (missingQty.isNotEmpty()) {
                    errors.add("[$folder] plurals/$pluralKey missing quantities: $missingQty")
                }

                val baseOtherSpecs = extractSpecifiers(basePlural.items["other"].orEmpty())
                val baseOtherSpecSet = baseOtherSpecs.toSet()

                for ((qty, text) in locPlural.items) {
                    if (text.isBlank()) {
                        errors.add("[$folder] blank item plurals/$pluralKey[$qty]")
                        continue
                    }
                    val itemSpecs = extractSpecifiers(text)
                    val isArabicLexicalQty = folder == "values-ar" && qty in setOf("zero", "one", "two")
                    if (isArabicLexicalQty) {
                        val unknown = itemSpecs.filterNot { it in baseOtherSpecSet }
                        if (unknown.isNotEmpty()) {
                            errors.add(
                                "[$folder] unexpected specifier in plurals/$pluralKey[$qty]: $unknown (base=$baseOtherSpecs)",
                            )
                        }
                    } else if (folder != "values" && qty in setOf("other", "few", "many")) {
                        if (itemSpecs != baseOtherSpecs) {
                            errors.add(
                                "[$folder] format mismatch plurals/$pluralKey[$qty]: base=$baseOtherSpecs actual=$itemSpecs",
                            )
                        }
                    } else if (folder != "values" && qty == "one") {
                        val unknown = itemSpecs.filterNot { it in baseOtherSpecSet }
                        if (unknown.isNotEmpty()) {
                            errors.add(
                                "[$folder] unexpected specifier in plurals/$pluralKey[$qty]: $unknown (base=$baseOtherSpecs)",
                            )
                        }
                    }
                }
            }
        }

        if (errors.isNotEmpty()) {
            fail("Resource parity check failed (${errors.size} issues):\n" + errors.joinToString("\n"))
        }

        assertEquals(expectedStringKeys.size, (base.strings.keys - base.nonTranslatableStrings).size)
    }
}
