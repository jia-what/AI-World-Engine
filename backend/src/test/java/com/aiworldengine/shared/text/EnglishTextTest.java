package com.aiworldengine.shared.text;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnglishTextTest {
    @ParameterizedTest
    @ValueSource(strings = {"rocket", "28", "By train, on the 28th.", "My name is 李明.", "I want 牛肉面, please", "Let’s go!", "A café?"})
    void namesNumbersAndSingleForeignWordsStayEnglish(String text) {
        assertTrue(EnglishText.isEnglish(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"火车", "28号走", "就坐火箭去", "OK 我们坐火车去北京", "I 就坐火车去", "電車で行きます", "На поезде"})
    void otherLanguagesAreNotEnglish(String text) {
        assertFalse(EnglishText.isEnglish(text));
    }
}
