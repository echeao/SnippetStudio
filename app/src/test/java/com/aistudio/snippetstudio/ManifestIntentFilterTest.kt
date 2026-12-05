package com.aistudio.snippetstudio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * 校验 AndroidManifest 中 ACTION_VIEW 过滤器能被系统正确命中
 *
 * 说明：Robolectric 的 queryIntentActivities 不做 pathPattern 校验，
 * 因此这里取出 Activity 上真实解析出的 IntentFilter 直接执行匹配。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ManifestIntentFilterTest {

    private fun matches(context: Context, intent: Intent): Boolean {
        val mainActivity = requireNotNull(
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_ACTIVITIES)
                .activities
        ).first { it.name.endsWith("MainActivity") }
        val component = ComponentName(mainActivity.packageName, mainActivity.name)
        return shadowOf(context.packageManager)
            .getIntentFiltersForActivity(component)
            .orEmpty()
            .any { filter ->
                filter.match(intent.action, intent.type, intent.scheme, intent.data, intent.categories, "test") >= 0
            }
    }

    private fun viewIntent(uri: String, type: String?) = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(Uri.parse(uri), type)
    }

    @Test
    fun textMimeDocumentIsOpenable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(matches(context, viewIntent("content://provider/doc/note", "text/plain")))
    }

    @Test
    fun fileSchemeWithTextMimeIsOpenable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(
            matches(context, viewIntent("file:///storage/emulated/0/Download/Main.kt", "text/plain"))
        )
    }

    @Test
    fun codeExtensionWithGenericMimeIsOpenable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(
            matches(context, viewIntent("content://provider/doc/primary:Download/Main.kt", "application/octet-stream"))
        )
    }

    @Test
    fun codeExtensionWithoutMimeIsOpenable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(matches(context, viewIntent("content://provider/doc/readme.md", null)))
    }

    @Test
    fun nonCodeFileIsNotClaimed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(matches(context, viewIntent("content://provider/doc/photo.png", "image/png")))
        assertFalse(matches(context, viewIntent("content://provider/doc/photo.png", null)))
    }
}
