package com.trungtalk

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
    fun refusesToCreateQuizWhenFewerThanTwoDistractorsExist() {
        assertNull(QuizChoiceBuilder.build("công việc", listOf("công việc", "gia đình"), Random(1)))
    }

    @Test
    fun refusesBlankCorrectAnswer() {
        assertNull(QuizChoiceBuilder.build("  ", listOf("gia đình", "học tập", "mua sắm"), Random(1)))
    }
}
