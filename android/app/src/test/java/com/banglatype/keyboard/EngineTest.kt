package com.banglatype.keyboard

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Same cases as tests/test_engine.py (the Python engine these were ported from). */
class EngineTest {

    private fun layout(path: String) = Engine(JSONObject(File(path).readText(Charsets.UTF_8)))
    private fun phonetic() = layout("src/main/assets/layouts/phonetic.json")
    private fun bijoy() = layout("src/test/resources/bijoy.json")      // test-only, not shipped

    private fun type(e: Engine, keys: String): String {
        for (c in keys) e.feed(c)
        return e.out
    }

    @Test
    fun phoneticWords() {
        val cases = mapOf(
            "ami" to "আমি", "banglay" to "বাংলায়", "bangladesh" to "বাংলাদেশ", "bhokti" to "ভক্তি",
            "sthan" to "স্থান", "bhalO" to "ভালো", "ongko" to "অঙ্ক", "biggan" to "বিজ্ঞান",
            "swopno" to "স্বপ্ন", "bZkti" to "ব্যক্তি", "gan" to "গান", "aj" to "আজ"
        )
        for ((keys, want) in cases) assertEquals(keys, want, type(phonetic(), keys))
    }

    @Test
    fun phoneticBackspaceEditsLatinBuffer() {
        val e = phonetic()
        type(e, "kh")
        assertEquals("খ", e.out)
        assertTrue(e.backspace())
        assertEquals("ক", e.out)
        assertTrue(e.backspace())
        assertEquals("", e.out)
        assertFalse(e.backspace())
    }

    @Test
    fun spaceIsAWordBreak() {
        val e = phonetic()
        type(e, "ami")
        assertFalse(e.feed(' '))
        assertEquals("", e.out)
    }

    @Test
    fun bijoyWords() {
        val cases = mapOf(
            "Ffmd" to "আমি", "hfQVf" to "বাংলা", "dj" to "কি", "jmA" to "কর্ম", "jgN" to "ক্ষ",
            "chf" to "বো", "gd" to "ই", "gc" to "এ", "gs" to "উ", "x" to "ও", "jgk" to "ক্ত",
            "djz" to "ক্রি", "LcmA" to "ধর্মে", "jgNA" to "র্ক্ষ", "cjX" to "কৌ", "jmDA" to "কর্মী",
            "1$" to "১৳",
            "docW" to "গিয়ে", "icW" to "হয়ে", "mdkgsv" to "মতিউর", "mdkgdv" to "মতিইর", "jgd" to "কই"
        )
        for ((keys, want) in cases) assertEquals(keys, want, type(bijoy(), keys))
    }

    @Test
    fun nuktaStaysWithItsConsonant() {
        for (yy in listOf("\u09AF\u09BC", "\u09DF")) {          // base+nukta, and precomposed
            val json = """{"type":"fixed","map":{"c":"ে","W":"$yy","o":"গ"}}"""
            assertEquals(yy + "ে", type(Engine(JSONObject(json)), "cW"))
        }
    }

    @Test
    fun nuktaFormCanBeChosen() {
        val file = "src/main/assets/layouts/phonetic.json"
        val single = Engine(JSONObject(File(file).readText(Charsets.UTF_8)), "single")
        assertEquals("বাংলা\u09DF", type(single, "banglay"))
        val separate = Engine(JSONObject(File(file).readText(Charsets.UTF_8)), "separate")
        assertEquals("বাংলা\u09AF\u09BC", type(separate, "banglay"))
    }

    @Test
    fun dictionaryOrdersByLengthAndLearns() {
        val d = Dictionary(listOf("আমি", "আমরা", "বাংলা"))
        assertEquals(listOf("আমি", "আমরা"), d.lookup("আম"))
        d.learn("আমলকি।")
        assertEquals(listOf("আমলকি", "আমি", "আমরা"), d.lookup("আম"))
        assertEquals(emptyList<String>(), d.lookup(""))
    }
}
