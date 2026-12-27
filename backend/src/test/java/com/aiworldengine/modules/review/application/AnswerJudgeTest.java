package com.aiworldengine.modules.review.application;

import com.aiworldengine.modules.admin.application.SystemSettings;
import com.aiworldengine.modules.ai.application.AiCalls;
import com.aiworldengine.modules.ai.infrastructure.AiCallMapper;
import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.modules.ai.infrastructure.OpenAiCompatibleChatClient;
import com.aiworldengine.modules.review.infrastructure.ReviewMapper;
import com.aiworldengine.modules.review.infrastructure.ReviewMapper.StoredCard;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.json.JsonSupport;
import com.aiworldengine.shared.store.MemoryStore;
import com.aiworldengine.shared.text.SensitiveWords;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** A right answer in other words counts, and without a model the learner decides as before. */
class AnswerJudgeTest {
    private static final long USER = 7;
    private final OpenAiCompatibleChatClient model = mock(OpenAiCompatibleChatClient.class);
    private final ReviewMapper mapper = mock(ReviewMapper.class);
    private final AiProperties ai = new AiProperties();
    private ReviewService service;

    @BeforeEach
    void setUp() {
        ai.setProvider("llm");
        AnswerJudge judge = new AnswerJudge(ai, model, new AiCalls(mock(AiCallMapper.class), ai, mock(SystemSettings.class)),
                new SensitiveWords(), new MemoryStore(), new JsonSupport(new ObjectMapper()));
        service = new ReviewService(mapper, judge);
        when(mapper.find(USER, 1)).thenReturn(new StoredCard(1L, "correction", 5L, 0, null, null, ReviewService.today(), null,
                "Okay thanks I take it", "Okay, thanks. I'll take it.", "当场决定用 I'll", "tense", null, null, null));
        when(mapper.reschedule(anyLong(), anyLong(), eq(0), eq(0), any())).thenReturn(1);
    }

    @Test
    void shortFormsNeedNoModel() {
        var checked = service.check(USER, 1, "Okay thanks, I will take it");
        assertTrue(checked.matched());
        assertTrue(checked.accepted());
        verifyNoInteractions(model);
    }

    @Test
    void otherWordsAreAskedAboutOnceAndCountAsRemembered() {
        when(model.completeJson(anyString(), anyString())).thenReturn("{\"accepted\":true,\"note\":\"意思一样，更随意。\"}");
        var checked = service.check(USER, 1, "Great, I'll have it.");
        assertFalse(checked.matched());
        assertTrue(checked.accepted());
        assertEquals("意思一样，更随意。", checked.note());
        service.check(USER, 1, "Great, I'll have it.");
        service.rate(USER, 1, 0, "good", "Great, I'll have it.");
        verify(model, times(1)).completeJson(anyString(), anyString());
        verify(mapper).log(eq(USER), eq(1L), eq("correction"), eq("good"), eq(true), anyString(), any(LocalDate.class));
    }

    @Test
    void aRealMistakeIsNamed() {
        when(model.completeJson(anyString(), anyString())).thenReturn("{\"accepted\":false,\"note\":\"will 后面用动词原形。\"}");
        var checked = service.check(USER, 1, "Okay, I will takes it");
        assertFalse(checked.accepted());
        assertEquals("will 后面用动词原形。", checked.note());
    }

    @Test
    void withoutAUsableAnswerTheLearnerDecides() {
        when(model.completeJson(anyString(), anyString())).thenReturn("{\"accepted\":\"maybe\"}")
                .thenThrow(new BusinessException("AI_UNAVAILABLE", "x"));
        for (int i = 0; i < 2; i++) {
            var checked = service.check(USER, 1, "I would take this one");
            assertFalse(checked.accepted());
            assertNull(checked.note());
        }
        ai.setProvider("mock");
        assertNull(service.check(USER, 1, "I would take this one").note());
        ai.setProvider("llm");
        for (String useless : new String[]{"", "我要了"}) {
            assertNull(service.check(USER, 1, useless).note());
        }
        verify(model, times(2)).completeJson(anyString(), anyString());
        verify(mapper, times(0)).log(anyLong(), anyLong(), any(), any(), anyBoolean(), any(), any());
    }
}
