package com.aiworldengine.modules.vocabulary.application;

import com.aiworldengine.modules.review.application.ReviewService;
import com.aiworldengine.modules.vocabulary.infrastructure.VocabularyMapper;
import com.aiworldengine.modules.vocabulary.infrastructure.VocabularyMapper.Counts;
import com.aiworldengine.modules.vocabulary.infrastructure.VocabularyMapper.Word;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.web.Paging;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VocabularyService {
    /** Letters, spaces, hyphens and apostrophes, starting with a letter. */
    public static final String WORD_PATTERN = "\\s*[A-Za-z][A-Za-z'’\\- ]*";
    /** In the order of the growth stages counted by the mapper. */
    private static final List<String> STAGES = List.of("sprout", "leaf", "bud", "bloom");
    private final VocabularyMapper mapper;
    private final ReviewService reviews;

    public VocabularyService(VocabularyMapper mapper, ReviewService reviews) {
        this.mapper = mapper;
        this.reviews = reviews;
    }

    /** The counts cover every filter, so the learner sees how many words each one holds. */
    public record WordPage(List<Word> items, Counts counts) {
    }

    /** @param filter all, due, sprout, leaf, bud or bloom */
    public WordPage list(long user, String keyword, String filter, Paging paging) {
        int stage = STAGES.indexOf(filter);
        boolean due = "due".equals(filter);
        if (stage < 0 && !due && !"all".equals(filter)) {
            throw new BusinessException("VALIDATION_ERROR", "筛选条件无效");
        }
        LocalDate today = ReviewService.today();
        String text = keyword.strip();
        return new WordPage(
                mapper.list(user, text, due, stage < 0 ? null : stage, today, paging.size(), paging.offset()),
                mapper.count(user, text, today));
    }

    /** A saved word enters the review queue at once. */
    @Transactional
    public long add(long user, String word, String meaning, String example) {
        String cleaned = clean(word);
        if (mapper.findId(user, cleaned) != null) {
            throw duplicate();
        }
        Map<String, Object> row = new HashMap<>();
        row.put("user", user);
        row.put("word", cleaned);
        row.put("meaning", meaning.strip());
        row.put("example", optional(example));
        try {
            mapper.insert(row);
        } catch (DuplicateKeyException ex) {
            throw duplicate();
        }
        long id = ((Number) row.get("id")).longValue();
        reviews.add(user, ReviewService.WORD, id);
        return id;
    }

    /** Fixing a definition keeps the learner's review progress. */
    @Transactional
    public void update(long user, long id, String word, String meaning, String example) {
        String cleaned = clean(word);
        Long existing = mapper.findId(user, cleaned);
        if (existing != null && existing != id) {
            throw duplicate();
        }
        try {
            if (mapper.update(user, id, cleaned, meaning.strip(), optional(example)) != 1) {
                throw notFound();
            }
        } catch (DuplicateKeyException ex) {
            throw duplicate();
        }
    }

    @Transactional
    public void delete(long user, long id) {
        if (mapper.delete(user, id) != 1) {
            throw notFound();
        }
        reviews.remove(user, ReviewService.WORD, id);
    }

    public static String clean(String word) {
        return word.replace('’', '\'').strip().replaceAll("\\s+", " ");
    }

    private static String optional(String example) {
        return example == null || example.isBlank() ? null : example.strip();
    }

    private static BusinessException duplicate() {
        return new BusinessException("WORD_ALREADY_SAVED", "这个单词已经在生词本里了");
    }

    private static BusinessException notFound() {
        return new BusinessException("NOT_FOUND", "生词不存在");
    }
}
