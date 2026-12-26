package com.example

import com.example.domain.ConversionOptions
import com.example.domain.ConversionStatus
import com.example.domain.FacebookUrlEngine
import com.example.domain.FileExportUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FacebookUrlEngineTest {

    @Test
    fun `example 1 converts Olivasroofingandsolar login redirect`() {
        val result = FacebookUrlEngine.convertSingle(FacebookUrlEngine.EXAMPLE_URL_1)
        assertEquals(ConversionStatus.SUCCESS, result.status)
        assertEquals("https://www.facebook.com/Olivasroofingandsolar", result.cleanUrl)
    }

    @Test
    fun `example 2 converts premiererebuildersinc login redirect`() {
        val result = FacebookUrlEngine.convertSingle(FacebookUrlEngine.EXAMPLE_URL_2)
        assertEquals(ConversionStatus.SUCCESS, result.status)
        assertEquals("https://www.facebook.com/premiererebuildersinc", result.cleanUrl)
    }

    @Test
    fun `already clean facebook url returns normalized unchanged`() {
        val input = "https://www.facebook.com/Olivasroofingandsolar"
        val result = FacebookUrlEngine.convertSingle(input)
        assertEquals(ConversionStatus.SUCCESS, result.status)
        assertEquals(input, result.cleanUrl)
    }

    @Test
    fun `double encoded redirect url extracts cleanly`() {
        val input = "https://www.facebook.com/login.php?next=https%253A%252F%252Fwww.facebook.com%252FCleanBizPage%252F%253Fref%253Dshare"
        val result = FacebookUrlEngine.convertSingle(input)
        assertEquals(ConversionStatus.SUCCESS, result.status)
        assertEquals("https://www.facebook.com/CleanBizPage", result.cleanUrl)
    }

    @Test
    fun `mobile and tracking url normalized cleanly`() {
        val input = "https://m.facebook.com/MyBusinessPage/?fbclid=IwAR123&utm_source=ig&mibextid=ZbWKwL"
        val result = FacebookUrlEngine.convertSingle(input)
        assertEquals(ConversionStatus.SUCCESS, result.status)
        assertEquals("https://www.facebook.com/MyBusinessPage", result.cleanUrl)
    }

    @Test
    fun `numeric profile id preserved`() {
        val input = "https://www.facebook.com/login/?next=https%3A%2F%2Fm.facebook.com%2Fprofile.php%3Fid%3D100083947261%26ref%3Dts"
        val result = FacebookUrlEngine.convertSingle(input)
        assertEquals(ConversionStatus.SUCCESS, result.status)
        assertEquals("https://www.facebook.com/profile.php?id=100083947261", result.cleanUrl)
    }

    @Test
    fun `trailing slash option respected`() {
        val input = "https://www.facebook.com/SomePage/"
        val keepSlash = FacebookUrlEngine.convertSingle(
            input,
            options = ConversionOptions(removeTrailingSlash = false),
        )
        assertEquals("https://www.facebook.com/SomePage/", keepSlash.cleanUrl)

        val stripSlash = FacebookUrlEngine.convertSingle(
            input,
            options = ConversionOptions(removeTrailingSlash = true),
        )
        assertEquals("https://www.facebook.com/SomePage", stripSlash.cleanUrl)
    }

    @Test
    fun `batch detects duplicates across casing and trailing slash`() {
        val batch = listOf(
            FacebookUrlEngine.EXAMPLE_URL_1,
            "https://www.facebook.com/olivasroofingandsolar/",
            FacebookUrlEngine.EXAMPLE_URL_2,
            "https://m.facebook.com/premiererebuildersinc?fbclid=abc",
        )
        val results = FacebookUrlEngine.convertBatch(batch)
        val summary = FacebookUrlEngine.summarize(results)
        assertEquals(4, summary.total)
        assertEquals(2, summary.success)
        assertEquals(2, summary.duplicate)
        assertEquals(0, summary.failed)
    }

    @Test
    fun `rejects invalid, empty, missing redirect, bad encoding, and external domains`() {
        assertEquals(ConversionStatus.FAILED, FacebookUrlEngine.convertSingle("").status)
        assertEquals(ConversionStatus.FAILED, FacebookUrlEngine.convertSingle("   ").status)
        assertEquals(ConversionStatus.FAILED, FacebookUrlEngine.convertSingle("not a url").status)
        assertEquals(ConversionStatus.FAILED, FacebookUrlEngine.convertSingle("https://www.facebook.com/login/").status)
        assertEquals(
            ConversionStatus.FAILED,
            FacebookUrlEngine.convertSingle("https://www.facebook.com/login/?next=https%ZZinvalid").status,
        )
        assertEquals(
            ConversionStatus.FAILED,
            FacebookUrlEngine.convertSingle("https://www.facebook.com/login/?next=https%3A%2F%2Fevil.com%2Fphish").status,
        )
        assertEquals(
            ConversionStatus.FAILED,
            FacebookUrlEngine.convertSingle("https://facebook.com.evil.com/FakePage").status,
        )
        assertEquals(
            ConversionStatus.FAILED,
            FacebookUrlEngine.convertSingle("javascript:alert(1)").status,
        )
    }

    @Test
    fun `auto detect extracts urls from messy text and csv roundtrip works`() {
        val messy = """
            Check this lead: ${FacebookUrlEngine.EXAMPLE_URL_1}, thanks!
            Another one -> "${FacebookUrlEngine.EXAMPLE_URL_2}"
        """.trimIndent()
        val extracted = FacebookUrlEngine.extractLines(messy, autoDetect = true)
        assertEquals(2, extracted.size)

        val converted = FacebookUrlEngine.convertBatch(extracted)
        val csv = FileExportUtils.toCsv(converted)
        assertTrue(csv.startsWith("\uFEFFOriginal URL,Clean Facebook URL"))
        assertTrue(csv.contains("https://www.facebook.com/Olivasroofingandsolar"))
        assertTrue(csv.contains("https://www.facebook.com/premiererebuildersinc"))

        val reimported = FileExportUtils.parseImportedText(csv, isCsv = true)
        assertEquals(2, reimported.size)
    }
}
