package com.aiworldengine.shared.text;

import com.aiworldengine.shared.error.BusinessException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Finds the words of sensitive-words.txt. English ones have to stand alone, so that "class" or "Scunthorpe" pass;
 * Chinese has no spaces between words, so there every occurrence counts, also with marks put between the characters.
 */
@Component
public class SensitiveWords {
    private static final Pattern ENGLISH = Pattern.compile("[a-z' -]+");
    private static final int SHORTEST_IN_NAME = 4;
    private final Pattern inText;
    private final Pattern inName;

    public SensitiveWords() {
        this(read());
    }

    SensitiveWords(List<String> words) {
        var english = words.stream().filter(word -> ENGLISH.matcher(word).matches()).toList();
        String chinese = words.stream().filter(word -> !english.contains(word)).map(SensitiveWords::spaced)
                .collect(Collectors.joining("|"));
        inText = compile("\\b(?:" + english.stream().map(Pattern::quote).collect(Collectors.joining("|")) + ")\\b|" + chinese);
        // Names are written in one piece, so the word may be anywhere in them.
        inName = compile(english.stream().filter(word -> word.length() >= SHORTEST_IN_NAME).map(SensitiveWords::spaced)
                .collect(Collectors.joining("|")) + "|" + chinese);
    }

    public boolean foundIn(String text) {
        return inText.matcher(text).find();
    }

    /** Refuses what a learner is about to say or have corrected. */
    public void check(String text) {
        if (foundIn(text)) {
            throw new BusinessException("SENSITIVE_WORD", "这句话里有不合适的词，换个说法再发吧");
        }
    }

    public void checkName(String name) {
        if (inName.matcher(name).find()) {
            throw new BusinessException("SENSITIVE_WORD", "用户名里有不合适的词，请换一个");
        }
    }

    /** For what the model says: the conversation goes on, only the word is covered. */
    public String cover(String text) {
        return inText.matcher(text).replaceAll(found -> "*".repeat(found.group().length()));
    }

    private static String spaced(String word) {
        return word.codePoints().mapToObj(point -> Pattern.quote(Character.toString(point)))
                .collect(Collectors.joining("[\\s\\p{Punct}·。，、]*"));
    }

    private static Pattern compile(String words) {
        return Pattern.compile(words, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private static List<String> read() {
        try {
            return new ClassPathResource("sensitive-words.txt").getContentAsString(StandardCharsets.UTF_8).lines()
                    .map(String::strip).filter(line -> !line.isEmpty() && !line.startsWith("#")).toList();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
