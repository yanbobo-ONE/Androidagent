package com.yanbo.androidagent.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class TextNormalizerTest {
    @Test
    fun `normalize removes leading and trailing whitespace`() {
        assertEquals("hello world", TextNormalizer.normalize("  hello world  "))
    }

    @Test
    fun `normalize collapses multiple spaces`() {
        assertEquals("hello world", TextNormalizer.normalize("hello   world"))
    }

    @Test
    fun `normalize converts to lowercase`() {
        assertEquals("hello", TextNormalizer.normalize("HELLO"))
    }

    @Test
    fun `normalize handles empty string`() {
        assertEquals("", TextNormalizer.normalize(""))
    }

    @Test
    fun `normalize handles blank string`() {
        assertEquals("", TextNormalizer.normalize("   "))
    }

    @Test
    fun `normalize preserves chinese characters`() {
        assertEquals("周杰伦演唱会", TextNormalizer.normalize("周杰伦演唱会"))
    }

    @Test
    fun `normalize handles price`() {
        assertEquals("¥1280.00", TextNormalizer.normalize("¥1280.00"))
    }

    @Test
    fun `normalize handles fullwidth punctuation`() {
        assertEquals("hello:world", TextNormalizer.normalize("hello：world"))
    }

    @Test
    fun `normalize is idempotent`() {
        val input = "  HELLO   World  周杰伦  "
        val first = TextNormalizer.normalize(input)
        val second = TextNormalizer.normalize(first)
        assertEquals(first, second)
    }
}
