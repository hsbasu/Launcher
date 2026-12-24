package org.fossify.home.models

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoryTest {
    @Test
    fun androidMetadataTakesPrecedenceOverKeywords() {
        assertEquals(AppCategory.GAMES, AppCategory.classify(ApplicationInfo.CATEGORY_GAME, "org.music", "Music Quiz"))
    }

    @Test
    fun missingCategoryUsesPackageOrLabel() {
        val unknown = ApplicationInfo.CATEGORY_UNDEFINED
        assertEquals(AppCategory.SOCIAL, AppCategory.classify(unknown, "org.telegram.messenger", "Telegram X"))
        assertEquals(AppCategory.WORK, AppCategory.classify(unknown, "com.example", "My NOTES"))
        assertEquals(AppCategory.TOOLS, AppCategory.classify(unknown, "org.fossify.clock", "Horloge"))
    }

    @Test
    fun partialKeywordsDoNotMatch() {
        assertEquals(AppCategory.OTHER, AppCategory.classify(ApplicationInfo.CATEGORY_UNDEFINED, "example", "Newspaper"))
    }
}
