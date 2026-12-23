package com.example.Scanner.algorithm.similarity;

import java.util.Map;

/**
 * Cosine similarity of two TF-IDF vectors:
 * <pre>
 * cos(A, B) = (A · B) / (|A| × |B|)
 * </pre>
 * The result is between 0 (no shared terms) and 1 (same term proportions). It measures the angle
 * between the vectors, so a long and a short description of the same issue can still score high.
 *
 * <p><b>Time:</b> O(min(|A|, |B|)) for the dot product plus O(|A| + |B|) for the lengths.
 */
public final class CosineSimilarityService {

    public double similarity(Map<String, Double> a, Map<String, Double> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        Map<String, Double> small = a.size() <= b.size() ? a : b;
        Map<String, Double> large = small == a ? b : a;
        double dot = 0;
        for (Map.Entry<String, Double> e : small.entrySet()) {
            Double other = large.get(e.getKey());
            if (other != null) {
                dot += e.getValue() * other;
            }
        }
        double norms = norm(a) * norm(b);
        return norms == 0 ? 0.0 : Math.min(1.0, dot / norms);
    }

    private static double norm(Map<String, Double> v) {
        double sum = 0;
        for (double x : v.values()) {
            sum += x * x;
        }
        return Math.sqrt(sum);
    }
}
