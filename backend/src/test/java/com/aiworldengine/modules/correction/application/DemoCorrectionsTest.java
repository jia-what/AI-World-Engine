package com.aiworldengine.modules.correction.application;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DemoCorrectionsTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "I has a reservation.           | I have a reservation.",
            "She have a book.               | She has a book.",
            "I want order a egg.            | I want to order an egg.",
            "A apple, please. They is here. | An apple, please. They are here.",
            "I very like it.                | I really like it.",
            "Here it is. Ths u very much!   | Here it is. Thank you very much!",
            "No, it's my first time to here. | No, it's my first time here.",
            "I lose my black bag yesterday. | I lost my black bag yesterday.",
            "Yesterday I go there.          | Yesterday I went there."
    })
    void commonMistakesAreCorrected(String original, String corrected) {
        assertEquals(corrected, DemoCorrections.correct(original).correctedText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"I have a reservation.", "Does he have a room?", "Could she have the bill?", "I'd like to order."})
    void correctSentencesStayTheSame(String sentence) {
        assertEquals(sentence, DemoCorrections.correct(sentence).correctedText());
    }
}
