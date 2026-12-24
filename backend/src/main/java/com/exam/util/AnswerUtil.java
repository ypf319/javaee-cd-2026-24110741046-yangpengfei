package com.exam.util;

import java.util.Arrays;
import java.util.Locale;

public final class AnswerUtil {

    private AnswerUtil() {
    }

    public static boolean isCorrect(String standardAnswer, String studentAnswer) {
        if (studentAnswer == null || studentAnswer.isBlank()) {
            return false;
        }
        return normalize(standardAnswer).equals(normalize(studentAnswer));
    }

    public static String normalize(String answer) {
        if (answer == null) {
            return "";
        }
        String value = answer.trim().replaceAll("[\\s,，;；、]", "");
        if (value.equalsIgnoreCase("true") || value.equals("正确")) {
            return "TRUE";
        }
        if (value.equalsIgnoreCase("false") || value.equals("错误")) {
            return "FALSE";
        }
        return normalizeChoice(value);
    }

    public static String normalizeChoice(String answer) {
        if (answer == null) {
            return "";
        }
        char[] chars = answer.replaceAll("[\\s,，;；、]", "").toUpperCase(Locale.ROOT).toCharArray();
        Arrays.sort(chars);
        return new String(chars);
    }

    public static boolean hasDuplicateChoice(String normalizedChoice) {
        if (normalizedChoice == null) {
            return false;
        }
        for (int i = 1; i < normalizedChoice.length(); i++) {
            if (normalizedChoice.charAt(i) == normalizedChoice.charAt(i - 1)) {
                return true;
            }
        }
        return false;
    }
}
