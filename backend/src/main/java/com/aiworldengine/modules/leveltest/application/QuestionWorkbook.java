package com.aiworldengine.modules.leveltest.application;

import com.aiworldengine.modules.leveltest.application.QuestionBankService.Problem;
import com.aiworldengine.modules.leveltest.application.QuestionBankService.Question;
import com.aiworldengine.modules.leveltest.application.QuestionBankService.Unit;
import com.aiworldengine.shared.error.BusinessException;
import com.aiworldengine.shared.web.ExcelFile;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Questions as an Excel file, one per row. A row with a kind starts a new unit; the rows below it without one are
 * further questions about the same text. What is written here can be read again.
 */
public final class QuestionWorkbook {
    private static final List<String> COLUMNS = List.of("题型", "难度", "短文或对话", "题目", "选项 A", "选项 B", "选项 C",
            "选项 D", "答案", "解析");
    private static final int[] WIDTHS = {12, 8, 60, 44, 20, 20, 20, 20, 8, 44};
    private static final int MAX_ROWS = 500;
    private static final Map<String, String> KEYS = QuestionBankService.KINDS.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));

    private QuestionWorkbook() {
    }

    /** @param row where it starts in the file, as Excel counts */
    public record Placed(int row, Unit unit) {
    }

    public record Content(List<Placed> units, List<Problem> problems) {
    }

    public static Content read(InputStream file) {
        List<List<String>> rows = ExcelFile.read(file, COLUMNS.size(), MAX_ROWS + 1);
        if (rows.isEmpty() || !rows.get(0).equals(COLUMNS)) {
            throw new BusinessException("VALIDATION_ERROR", "第一行的表头和模板不一样，请下载模板再填");
        }
        List<Placed> units = new ArrayList<>();
        List<Problem> problems = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> cells = rows.get(i);
            int row = i + 1;
            if (cells.stream().allMatch(String::isEmpty)) {
                continue;
            }
            String kind = cells.get(0);
            if (!kind.isEmpty()) {
                units.add(new Placed(row, new Unit(KEYS.getOrDefault(kind, kind), cells.get(1).toUpperCase(java.util.Locale.ROOT),
                        cells.get(2), new ArrayList<>())));
            } else if (units.isEmpty()) {
                problems.add(new Problem(row, "请填写题型"));
                continue;
            } else if (!cells.get(1).isEmpty() || !cells.get(2).isEmpty()) {
                problems.add(new Problem(row, "新的一组题要填写题型；同一篇短文的后几题，题型、难度和短文都留空"));
                continue;
            }
            int answer = List.of("A", "B", "C", "D").indexOf(cells.get(8).toUpperCase(java.util.Locale.ROOT));
            units.get(units.size() - 1).unit().questions().add(new Question(cells.get(3), cells.subList(4, 8),
                    answer < 0 ? null : answer, cells.get(9)));
        }
        return new Content(units, problems);
    }

    public static byte[] write(List<Unit> units) {
        List<List<String>> rows = new ArrayList<>();
        for (Unit unit : units) {
            for (int i = 0; i < unit.questions().size(); i++) {
                Question question = unit.questions().get(i);
                List<String> row = new ArrayList<>(i > 0 ? Arrays.asList("", "", "") : Arrays.asList(
                        QuestionBankService.KINDS.get(unit.kind()), unit.level(), unit.body() == null ? "" : unit.body()));
                row.add(question.prompt());
                row.addAll(question.options());
                while (row.size() < 8) {
                    row.add("");
                }
                row.add(String.valueOf((char) ('A' + question.answer())));
                row.add(question.explanation());
                rows.add(row);
            }
        }
        return ExcelFile.write("题目", COLUMNS, WIDTHS, rows);
    }

    /** One example of every kind */
    public static byte[] template() {
        List<Question> gaps = new ArrayList<>();
        String[][] options = {{"is", "are", "am", "be"}, {"in", "on", "at", "to"}, {"go", "goes", "going", "gone"},
                {"and", "but", "or", "so"}, {"see", "sees", "saw", "seen"}};
        int[] answers = {0, 0, 1, 0, 0};
        for (int i = 0; i < options.length; i++) {
            gaps.add(new Question("Gap " + (i + 1), List.of(options[i]), answers[i], "写一句为什么选它。"));
        }
        return write(List.of(
                new Unit("use", "A1", null, List.of(new Question("My sister ___ a nurse.", List.of("is", "are", "am", "be"), 0,
                        "主语是第三人称单数，用 is。"))),
                new Unit("notice", "A2", "The pool is closed on Monday for cleaning. It opens again on Tuesday at nine.",
                        List.of(new Question("When can you swim again?", List.of("On Monday", "On Tuesday", "Next week"), 1,
                                "原文说周二九点重新开放。"))),
                new Unit("dialogue", "A1", "W: Would you like tea or coffee?\nM: Just some water, please.",
                        List.of(new Question("What does the man want?", List.of("Tea", "Coffee", "Water"), 2, "他只要水。"))),
                new Unit("cloze", "A1", "This [1] my friend Mia. She lives [2] a small town. Every morning she [3] to work by bus "
                        + "[4] reads a book on the way. At the weekend we often [5] a film together.", gaps)));
    }
}
