package com.aistudio.snippetstudio

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.aistudio.snippetstudio.ui.util.ShareIntentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * 跨应用分享意图解析器单元测试
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShareIntentParserTest {

    @Test
    fun testParseTextIntent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "fun main() { println(\"Hello\") }")
            putExtra(Intent.EXTRA_SUBJECT, "Kotlin Main Function")
        }

        val result = ShareIntentParser.parseIntent(context, intent)
        assertNotNull(result)
        assertEquals("fun main() { println(\"Hello\") }", result?.content)
        assertEquals("Kotlin Main Function", result?.titleHint)
    }

    @Test
    fun testParseViewFileIntent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val codeFile = File(context.cacheDir, "Main.kt").apply {
            writeText("fun main() { println(\"Hello from file\") }")
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.fromFile(codeFile), "text/x-kotlin")
        }

        val result = ShareIntentParser.parseIntent(context, intent)
        assertNotNull(result)
        assertEquals("fun main() { println(\"Hello from file\") }", result?.content)
        assertEquals("Main.kt", result?.titleHint)
        assertEquals("kt", result?.fileExtensionHint)
    }

    @Test
    fun testIgnoreViewWithoutData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_VIEW).apply {
            putExtra(Intent.EXTRA_TEXT, "Some code")
        }

        val result = ShareIntentParser.parseIntent(context, intent)
        assertNull(result)
    }

    @Test
    fun testIgnoreUnrelatedAction() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_DELETE).apply {
            putExtra(Intent.EXTRA_TEXT, "Some code")
        }

        val result = ShareIntentParser.parseIntent(context, intent)
        assertNull(result)
    }

    @Test
    fun testIgnoreEmptyContent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "   ")
        }

        val result = ShareIntentParser.parseIntent(context, intent)
        assertNull(result)
    }
}
