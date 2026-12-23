package com.example.Scanner.algorithm.similarity;

import java.util.*;

/**
 * TF-IDF: gives each term in a document a weight that is high when the term is frequent in that
 * document but rare across all documents.
 *
 * <pre>
 * TF(t, d)  = (times t appears in d) / (number of terms in d)
 * IDF(t)    = ln( (1 + N) / (1 + DF(t)) ) + 1        N = documents, DF(t) = documents containing t
 * TFIDF     = TF × IDF
 * </pre>
 * The "+1" smoothing keeps IDF positive, so a term that appears in every document still counts
 * a little instead of being ignored completely.
 *
 * <p><b>Time:</b> O(T) to fit and transform, where T is the total number of terms in all
 * documents. <b>Space:</b> O(V + T), for a vocabulary of V distinct terms.
 */
public final class TfidfVectorizer {

    /** The fitted model: IDF per term and one sparse TF-IDF vector per document. */
    public record TfidfModel(Map<String, Double> idf, List<Map<String, Double>> vectors) {
    }

    public TfidfModel fitTransform(List<List<String>> documents) {
        int n = documents.size();
        Map<String, Integer> documentFrequency = new HashMap<>();
        for (List<String> doc : documents) {
            for (String term : new HashSet<>(doc)) {
                documentFrequency.merge(term, 1, Integer::sum);
            }
        }
        Map<String, Double> idf = new TreeMap<>();
        documentFrequency.forEach((term, df) -> idf.put(term, Math.log((1.0 + n) / (1.0 + df)) + 1.0));

        List<Map<String, Double>> vectors = new ArrayList<>(n);
        for (List<String> doc : documents) {
            vectors.add(vector(doc, idf));
        }
        return new TfidfModel(Collections.unmodifiableMap(idf), List.copyOf(vectors));
    }

    static Map<String, Double> vector(List<String> doc, Map<String, Double> idf) {
        Map<String, Double> v = new TreeMap<>();
        if (doc.isEmpty()) {
            return v;
        }
        Map<String, Integer> counts = new HashMap<>();
        doc.forEach(t -> counts.merge(t, 1, Integer::sum));
        counts.forEach((term, count) -> v.put(term, ((double) count / doc.size()) * idf.get(term)));
        return Collections.unmodifiableMap(v);
    }
}
