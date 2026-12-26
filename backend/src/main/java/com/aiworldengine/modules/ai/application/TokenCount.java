package com.aiworldengine.modules.ai.application;

/**
 * Adds up what the model service reports while one call of {@link AiCalls} runs, which may ask it more than once.
 * Both numbers are null when nothing was reported, as in demo mode.
 */
public record TokenCount(Integer prompt, Integer completion) {
    private static final TokenCount NONE = new TokenCount(null, null);
    private static final ThreadLocal<TokenCount> CURRENT = new ThreadLocal<>();

    static void start() {
        CURRENT.set(NONE);
    }

    static TokenCount stop() {
        TokenCount count = CURRENT.get();
        CURRENT.remove();
        return count == null ? NONE : count;
    }

    public static void add(int prompt, int completion) {
        TokenCount count = CURRENT.get();
        if (count != null) {
            CURRENT.set(new TokenCount(prompt + (count.prompt == null ? 0 : count.prompt),
                    completion + (count.completion == null ? 0 : count.completion)));
        }
    }
}
