package com.aistudio.snippetstudio

import androidx.compose.ui.graphics.vector.ImageVector
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.MaterialExtendedVectors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * AppIcons 与本地精简矢量库全量完整性单元测试：
 * 校验移除 34MB material-icons-extended 后，全部 102 个导出矢量与 AppIcons 核心入口均可正常构建且无空路径
 */
class AppIconsIntegrityTest {

    @Test
    fun testAllExportedMaterialExtendedVectorsBuildCleanly() {
        val getters = MaterialExtendedVectors::class.java.declaredMethods
            .filter { it.name.startsWith("get") && it.parameterCount == 0 && it.returnType == ImageVector::class.java }

        assertEquals("应完整包含全部 102 个按需导出的扩展图标", 102, getters.size)

        for (getter in getters) {
            val icon = getter.invoke(MaterialExtendedVectors) as ImageVector
            assertTrue("图标 ${getter.name} 宽度应为正数", icon.defaultWidth.value > 0f)
            assertTrue("图标 ${getter.name} 高度应为正数", icon.defaultHeight.value > 0f)
            assertTrue("图标 ${getter.name} 必须包含至少一个矢量路径节点", icon.root.size > 0)
        }
    }

    @Test
    fun testAppIconsPublicEntriesResolveValidVectors() {
        val samples = listOf(
            AppIcons.Cloud.CloudSync.filled,
            AppIcons.Cloud.CloudSync.outlined,
            AppIcons.Action.Copy.filled,
            AppIcons.Action.Copy.outlined,
            AppIcons.Action.DeleteSweep.filled,
            AppIcons.Action.DeleteSweep.outlined,
            AppIcons.Action.Rename.filled,
            AppIcons.Action.Rename.outlined,
            AppIcons.Settings.Palette.filled,
            AppIcons.Settings.Palette.outlined,
            AppIcons.Settings.Font.filled,
            AppIcons.Settings.Font.outlined,
            AppIcons.Settings.AutoMode.outlined,
            AppIcons.Settings.LightMode.outlined,
            AppIcons.Settings.DarkMode.outlined,
            AppIcons.Editor.Whitespace.outlined
        )

        for (icon in samples) {
            assertTrue("AppIcons 图标 ${icon.name} 应具备有效视口尺寸", icon.viewportWidth > 0f && icon.viewportHeight > 0f)
            assertTrue("AppIcons 图标 ${icon.name} 必须包含路径节点", icon.root.size > 0)
        }
    }
}
