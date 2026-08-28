package com.kevcore.wetyper

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateControllerRetryTest {
    @Test fun failedUpdateRequestIsSilentlyRetriedThreeTimes() = runBlocking {
        var attempts = 0
        val delays = mutableListOf<Long>()

        val result = UpdateController.retryUpdateRequest(
            waitBeforeRetry = { delays += it },
            onRetry = { _, _, _ -> }
        ) {
            attempts++
            if (attempts <= 3) error("temporary service failure")
            "ok"
        }

        assertEquals("ok", result)
        assertEquals(4, attempts)
        assertEquals(listOf(350L, 700L, 1_400L), delays)
    }
}

class UpdatePromptPolicyTest {
    private val updateInfo = UpdateController.UpdateInfo(
        enabled = true,
        forceUpdate = false,
        latestVersionCode = 200,
        latestVersionName = "2.0",
        minSupportedVersionCode = 100,
        message = "new",
        changelog = "changes",
        downloadUrl = "https://example.com/update"
    )

    @Test fun automaticOptionalUpdateHonorsTheUserSwitch() {
        val optional = UpdateController.CheckResult.OptionalUpdate(updateInfo)

        assertTrue(
            UpdateController.shouldShowPrompt(
                result = optional,
                automaticCheckEnabled = true,
                trigger = UpdateController.CheckTrigger.Automatic
            )
        )
        assertFalse(
            UpdateController.shouldShowPrompt(
                result = optional,
                automaticCheckEnabled = false,
                trigger = UpdateController.CheckTrigger.Automatic
            )
        )
    }

    @Test fun forcedUpdateAlwaysShowsEvenWhenAutomaticOptionalPromptsAreDisabled() {
        assertTrue(
            UpdateController.shouldShowPrompt(
                result = UpdateController.CheckResult.ForceUpdate(updateInfo),
                automaticCheckEnabled = false,
                trigger = UpdateController.CheckTrigger.Automatic
            )
        )
    }

    @Test fun manualOptionalUpdateAlwaysShowsAndNonUpdatesNeverPrompt() {
        assertTrue(
            UpdateController.shouldShowPrompt(
                result = UpdateController.CheckResult.OptionalUpdate(updateInfo),
                automaticCheckEnabled = false,
                trigger = UpdateController.CheckTrigger.Manual
            )
        )
        assertFalse(
            UpdateController.shouldShowPrompt(
                result = UpdateController.CheckResult.UpToDate,
                automaticCheckEnabled = true,
                trigger = UpdateController.CheckTrigger.Automatic
            )
        )
        assertFalse(
            UpdateController.shouldShowPrompt(
                result = UpdateController.CheckResult.Error("service"),
                automaticCheckEnabled = true,
                trigger = UpdateController.CheckTrigger.Automatic
            )
        )
    }
}

class UpdateMarkdownParserTest {
    @Test fun updateChangelogSupportsCommonMarkdownStructureAndInlineStyles() {
        val blocks = UpdateMarkdownParser.parse(
            """
            # v1.5

            - **修复** 更新检查
            - 支持 [查看详情](https://example.com)

            > 安装前请备份配置

            `disable_hot_update` 仅控制宿主热更新。

            ```kotlin
            val enabled = true
            ```
            """.trimIndent()
        )

        val heading = blocks[0] as UpdateMarkdownBlock.HeadingBlock
        assertEquals(1, heading.level)
        assertEquals("v1.5", heading.content.single().text)

        val list = blocks[1] as UpdateMarkdownBlock.ListBlock
        assertEquals(2, list.items.size)
        val firstItem = list.items[0].single() as UpdateMarkdownBlock.ParagraphBlock
        assertTrue(firstItem.content.first().bold)
        val secondItem = list.items[1].single() as UpdateMarkdownBlock.ParagraphBlock
        assertEquals("https://example.com", secondItem.content.last().destination)

        assertTrue(blocks[2] is UpdateMarkdownBlock.QuoteBlock)
        val paragraph = blocks[3] as UpdateMarkdownBlock.ParagraphBlock
        assertTrue(paragraph.content.first().code)
        assertTrue(blocks[4] is UpdateMarkdownBlock.CodeBlock)
    }
}
