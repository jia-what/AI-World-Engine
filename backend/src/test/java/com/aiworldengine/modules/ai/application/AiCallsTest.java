package com.aiworldengine.modules.ai.application;

import com.aiworldengine.modules.admin.application.SystemSettings;
import com.aiworldengine.modules.ai.infrastructure.AiCallMapper;
import com.aiworldengine.modules.ai.infrastructure.AiProperties;
import com.aiworldengine.shared.error.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiCallsTest {
    private static final AiCalls.Caller CALLER = new AiCalls.Caller(7, 1L, 3L);
    private final AiCallMapper mapper = mock(AiCallMapper.class);
    private final AiProperties properties = new AiProperties();
    private final SystemSettings settings = mock(SystemSettings.class);
    private final AiCalls calls = new AiCalls(mapper, properties, settings);

    @BeforeEach
    void setUp() {
        limit(200);
    }

    private void limit(int calls) {
        when(settings.current()).thenReturn(new SystemSettings.Settings(calls, true, 10, 15, true, 3));
    }

    @Test
    void everyCallIsWrittenDownWithWhatItTook() {
        assertEquals("ok", calls.run(AiCalls.Kind.TURN, CALLER, () -> {
            // The reply was too hard, so the model was asked twice.
            TokenCount.add(100, 20);
            TokenCount.add(130, 10);
            return "ok";
        }));
        assertThrows(BusinessException.class, () -> calls.run(AiCalls.Kind.HINT, CALLER, () -> {
            throw new BusinessException("AI_UNAVAILABLE", "down");
        }));
        var written = ArgumentCaptor.forClass(AiCallMapper.Call.class);
        verify(mapper, times(2)).insert(written.capture());
        var turn = written.getAllValues().get(0);
        assertEquals("turn success 230 30", turn.kind() + " " + turn.status() + " " + turn.promptTokens() + " " + turn.completionTokens());
        var hint = written.getAllValues().get(1);
        assertEquals("hint failed null AI_UNAVAILABLE", hint.kind() + " " + hint.status() + " " + hint.promptTokens() + " " + hint.errorSummary());
    }

    @Test
    void nothingIsAskedAfterTheLastCallOfTheDay() {
        limit(3);
        when(mapper.countSince(eq(7L), any())).thenReturn(2, 3);
        assertEquals("ok", calls.run(AiCalls.Kind.TURN, CALLER, () -> "ok"));
        assertEquals("AI_DAILY_LIMIT", assertThrows(BusinessException.class,
                () -> calls.run(AiCalls.Kind.TURN, CALLER, () -> { throw new AssertionError("asked"); })).getCode());
        // A refusal is not a failure of the model service.
        verify(mapper, times(1)).insert(any());

        limit(0);
        assertEquals("ok", calls.run(AiCalls.Kind.TURN, CALLER, () -> "ok"));
    }

    @Test
    void anAnswerIsUsedEvenWhenTheLogIsBroken() {
        when(mapper.countSince(eq(7L), any())).thenThrow(new IllegalStateException("no table"));
        doThrow(new IllegalStateException("no table")).when(mapper).insert(any());
        assertEquals("ok", calls.run(AiCalls.Kind.FEEDBACK, CALLER, () -> "ok"));
    }
}
