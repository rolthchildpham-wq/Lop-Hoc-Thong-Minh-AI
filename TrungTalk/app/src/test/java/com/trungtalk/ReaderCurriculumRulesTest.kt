package com.trungtalk

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderCurriculumRulesTest {
    @Test
    fun reportsStoryCharactersMissingFromLessonVocabulary() {
        assertEquals(
            listOf("新", "品"),
            ReaderCurriculumRules.missingTaughtCharacters(
                storyLines = listOf("今天学习新产品", "产品很好"),
                taughtWords = listOf("今天", "学习", "产品", "很好")
            )
        )
    }

    @Test
    fun acceptsCharactersCoveredAcrossMultiCharacterWords() {
        assertEquals(
            emptyList<String>(),
            ReaderCurriculumRules.missingTaughtCharacters(
                storyLines = listOf("我们检查产品"),
                taughtWords = listOf("我们", "检查", "产品")
            )
        )
    }

    @Test
    fun ignoresPunctuationAndLatinText() {
        assertEquals(
            emptyList<String>(),
            ReaderCurriculumRules.missingTaughtCharacters(
                storyLines = listOf("你好！OK。"),
                taughtWords = listOf("你好")
            )
        )
    }

    @Test
    fun preservesFirstAppearanceOrderWithoutDuplicateMissingCharacters() {
        assertEquals(
            listOf("新", "旧"),
            ReaderCurriculumRules.missingTaughtCharacters(
                storyLines = listOf("新产品", "新旧变化"),
                taughtWords = listOf("产品", "变化")
            )
        )
    }
}
