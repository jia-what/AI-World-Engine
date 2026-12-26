package com.aiworldengine.modules.review.domain;

/**
 * How far the plant of a word has grown: 0 seedling, 1 leaves, 2 buds, 3 flowers.
 * It follows the stability of the card, the number of days after which the learner still remembers it with a chance
 * of 90 %. So a well remembered word grows and a forgotten one shrinks, however often it was reviewed.
 */
public final class Growth {
    public static final int LEAF_DAYS = 3;
    public static final int BUD_DAYS = 10;
    public static final int BLOOM_DAYS = 30;

    private Growth() {
    }

    /** @param stability null before the first review */
    public static int stage(Double stability) {
        if (stability == null || stability < LEAF_DAYS) {
            return 0;
        }
        return stability < BUD_DAYS ? 1 : stability < BLOOM_DAYS ? 2 : 3;
    }
}
