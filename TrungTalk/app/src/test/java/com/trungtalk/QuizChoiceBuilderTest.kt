package com.trungtalk

import java.text.Normalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizChoiceBuilderTest {
    @Test
    fun buildsExactlyThreeDistinctChoicesContainingTheAnswer() {
        val choices = QuizChoiceBuilder.build(
            correctMeaning = "công việc",
            availableMeanings = listOf("công việc", "gia đình", "học tập", " công việc ", "mua sắm"),
            random = Random(7)
        )

        assertEquals(3, choices?.size)
        assertEquals(3, choices?.distinct()?.size)
        assertTrue(choices!!.contains("công việc"))
    }

    @Test
    fun ignoresCaseOnlyDuplicatesAndTheAnswerWithDifferentCapitalization() {
        val choices = QuizChoiceBuilder.build(
            correctMeaning = "Công việc",
            availableMeanings = listOf(
                "công việc", "CÔNG VIỆC", "Gia đình", "gia ĐÌNH", "Học tập"
            ),
            random = Random(11)
        )

        assertEquals(3, choices?.size)
        assertTrue(choices!!.contains("Công việc"))
        assertEquals(2, choices.filterNot { it.equals("Công việc", ignoreCase = true) }
            .map { it.lowercase() }.distinct().size)
    }

    @Test
    fun treatsCanonicallyEquivalentVietnameseMeaningsAsOneChoice() {
        val composed = "học tập"
        val decomposed = Normalizer.normalize(composed, Normalizer.Form.NFD)

        assertNull(
            QuizChoiceBuilder.build(
                "công việc",
                listOf("công việc", composed, decomposed),
                Random(13)
            )
        )
    }

    @Test
    fun treatsDifferentWhitespaceAsTheSameMeaning() {
        assertNull(
            QuizChoiceBuilder.build(
                "công việc",
                listOf("gia đình", "gia   đình", "gia\tđình"),
                Random(17)
            )
        )
    }

    @Test
    fun treatsNonBreakingSpaceAsOrdinaryWhitespace() {
        assertNull(
            QuizChoiceBuilder.build(
                "công việc",
                listOf("gia đình", "gia\u00a0đình", "gia   đình"),
                Random(19)
            )
        )
    }

    @Test
    fun refusesToCreateQuizWhenFewerThanTwoDistinctDistractorsExist() {
        assertNull(
            QuizChoiceBuilder.build(
                "công việc",
                listOf("công việc", "gia đình", "GIA ĐÌNH"),
                Random(1)
            )
        )
    }

    @Test
    fun refusesBlankCorrectAnswer() {
        assertNull(QuizChoiceBuilder.build("  ", listOf("gia đình", "học tập", "mua sắm"), Random(1)))
    }
}
