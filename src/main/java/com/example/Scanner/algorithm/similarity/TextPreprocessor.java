package com.example.Scanner.algorithm.similarity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns text into a list of normalised terms:
 * <ol>
 *   <li>lower-case it;</li>
 *   <li>split it into tokens of letters and digits, keeping hyphenated identifiers such as
 *       {@code x-frame-options} or {@code cve-2021-44228} as one token;</li>
 *   <li>drop common English stop words and one-character tokens;</li>
 *   <li>reduce simple plurals ("headers" → "header", "policies" → "policy"), so singular and
 *       plural forms count as the same term.</li>
 * </ol>
 * <b>Time:</b> O(L) for text of length L.
 */
public final class TextPreprocessor {

    private static final Pattern TOKEN = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "and", "or", "but", "if", "then", "else", "of", "to", "in", "on", "at", "by",
            "for", "with", "from", "as", "is", "are", "was", "were", "be", "been", "being", "it", "its",
            "this", "that", "these", "those", "there", "their", "they", "them", "which", "who", "whom",
            "do", "does", "did", "not", "no", "can", "could", "may", "might", "will", "would", "should",
            "has", "have", "had", "than", "so", "such", "into", "about", "over", "also", "any", "all",
            "some", "more", "most", "other", "only", "own", "same", "very", "via", "per", "when", "where",
            "while", "what", "how", "your", "you", "we", "our", "i", "he", "she", "his", "her");

    public List<String> tokenize(String text) {
        List<String> terms = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return terms;
        }
        Matcher m = TOKEN.matcher(text.toLowerCase(Locale.ROOT));
        while (m.find()) {
            String token = m.group();
            if (token.length() > 1 && !STOP_WORDS.contains(token)) {
                terms.add(singular(token));
            }
        }
        return terms;
    }

    /** Minimal plural reduction; deliberately conservative to avoid damaging technical terms. */
    static String singular(String t) {
        if (t.length() <= 3 || t.contains("-") || Character.isDigit(t.charAt(t.length() - 1))) {
            return t;
        }
        if (t.endsWith("ies") && t.length() > 4) {
            return t.substring(0, t.length() - 3) + "y";
        }
        if (t.endsWith("sses") || t.endsWith("xes") || t.endsWith("ches") || t.endsWith("shes")) {
            return t.substring(0, t.length() - 2);
        }
        if (t.endsWith("s") && !t.endsWith("ss") && !t.endsWith("us") && !t.endsWith("is")) {
            return t.substring(0, t.length() - 1);
        }
        return t;
    }
}
