package com.aiworldengine.shared.text;

import com.aiworldengine.shared.error.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SensitiveWordsTest {
    private final SensitiveWords words = new SensitiveWords();

    @Test
    void wordsAreFoundWithoutTouchingInnocentOnes() {
        for (String bad : new String[]{"This is SHIT!", "bull shit? shit.", "你这个王八蛋", "王 八-蛋"}) {
            assertEquals("SENSITIVE_WORD", assertThrows(BusinessException.class, () -> words.check(bad), bad).getCode());
        }
        for (String good : new String[]{"My class is in Scunthorpe.", "The war on drugs killed many people.", "I'd like a cocktail."}) {
            assertDoesNotThrow(() -> words.check(good), good);
        }
    }

    @Test
    void namesAreSearchedInOnePieceAndRepliesAreOnlyCovered() {
        assertThrows(BusinessException.class, () -> words.checkName("super_f_u_c_k_9"));
        assertDoesNotThrow(() -> words.checkName("李明_2027"));
        assertEquals("Oh ****, sorry.", words.cover("Oh shit, sorry."));
    }
}
