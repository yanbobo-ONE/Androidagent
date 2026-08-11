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

    @Test
    fun `normalize handles fullwidth ascii characters`() {
        assertEquals("hello", TextNormalizer.normalize("ｈｅｌｌｏ"))
    }

    @Test
    fun `normalize handles fullwidth numbers`() {
        assertEquals("123", TextNormalizer.normalize("１２３"))
    }

    @Test
    fun `normalize handles fullwidth comma`() {
        assertEquals("hello,world", TextNormalizer.normalize("hello，world"))
    }

    @Test
    fun `normalize handles fullwidth period`() {
        assertEquals("hello.world", TextNormalizer.normalize("hello。world"))
    }

    @Test
    fun `normalize handles fullwidth exclamation`() {
        assertEquals("hello!", TextNormalizer.normalize("hello！"))
    }

    @Test
    fun `normalize handles fullwidth question mark`() {
        assertEquals("hello?", TextNormalizer.normalize("hello？"))
    }

    @Test
    fun `normalize handles mixed chinese and english`() {
        assertEquals("周杰伦 jay chou", TextNormalizer.normalize("周杰伦 JAY CHOU"))
    }

    @Test
    fun `normalize handles newlines`() {
        assertEquals("hello world", TextNormalizer.normalize("hello\nworld"))
    }

    @Test
    fun `normalize handles tabs`() {
        assertEquals("hello world", TextNormalizer.normalize("hello\tworld"))
    }

    @Test
    fun `normalize handles currency values`() {
        assertEquals("¥580.00", TextNormalizer.normalize("¥580.00"))
    }

    @Test
    fun `normalize handles decimal numbers`() {
        assertEquals("99.99", TextNormalizer.normalize("99.99"))
    }

    @Test
    fun `normalize preserves digits`() {
        assertEquals("2024", TextNormalizer.normalize("2024"))
    }

    @Test
    fun `normalize handles traditional chinese characters`() {
        assertEquals("演唱會", TextNormalizer.normalize("演唱會"))
    }

    @Test
    fun `normalize handles multiple fullwidth punctuation`() {
        assertEquals("hello:world,test.", TextNormalizer.normalize("hello：world，test。"))
    }

    @Test
    fun `normalize handles whitespace only input`() {
        assertEquals("", TextNormalizer.normalize(" \t\n "))
    }

    @Test
    fun `normalize handles single character`() {
        assertEquals("a", TextNormalizer.normalize("A"))
    }

    @Test
    fun `normalize handles single chinese character`() {
        assertEquals("周", TextNormalizer.normalize("周"))
    }
}
