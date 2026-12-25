package com.aiworldengine.modules.vocabulary.application;

import com.aiworldengine.modules.review.application.ReviewService;
import com.aiworldengine.modules.vocabulary.infrastructure.VocabularyMapper;
import com.aiworldengine.modules.vocabulary.infrastructure.VocabularyMapper.Word;
import com.aiworldengine.shared.error.BusinessException;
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
    private static final int PAGE_SIZE = 20;
    private final VocabularyMapper mapper;
    private final ReviewService reviews;

    public VocabularyService(VocabularyMapper mapper, ReviewService reviews) {
        this.mapper = mapper;
        this.reviews = reviews;
    }

    public record WordPage(List<Word> items, boolean hasMore) {
    }

    public WordPage list(long user, String keyword, int page) {
        if (page < 1) {
            throw new BusinessException("VALIDATION_ERROR", "页码必须为正整数");
        }
        List<Word> rows = mapper.list(user, keyword.strip(), PAGE_SIZE + 1, (page - 1L) * PAGE_SIZE);
        boolean hasMore = rows.size() > PAGE_SIZE;
        return new WordPage(hasMore ? List.copyOf(rows.subList(0, PAGE_SIZE)) : rows, hasMore);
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
