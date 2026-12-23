package com.example.Scanner.algorithm.similarity;

import com.example.Scanner.algorithm.dfs.DFSNetworkTraversal;
import com.example.Scanner.algorithm.graph.NetworkGraph;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Algorithm 5: finds possible duplicate findings with TF-IDF and Cosine Similarity.
 *
 * <ol>
 *   <li>Preprocess each finding's title and description into terms.</li>
 *   <li>Build TF-IDF vectors for all findings together.</li>
 *   <li>Compare every pair with cosine similarity and keep pairs at or above the threshold.</li>
 *   <li>Group the kept pairs: findings are nodes and pairs are edges, and each connected
 *       component (found with DFS, Algorithm 2) is one group of possible duplicates.</li>
 * </ol>
 * Nothing is merged or deleted; the groups are suggestions for an analyst to review.
 *
 * <p><b>Time:</b> O(T) for TF-IDF plus O(n² × k) for the pairwise comparison, where n is the
 * number of findings and k the average number of terms per finding. <b>Space:</b> O(T + p) for
 * p reported pairs.
 */
public final class FindingSimilarityService {

    /** A finding as text: the id and its title plus description. */
    public record SimilarityDocument(long id, String text) {
    }

    private static final int MAX_MATCHING_TERMS = 8;

    private final TextPreprocessor preprocessor = new TextPreprocessor();
    private final TfidfVectorizer vectorizer = new TfidfVectorizer();
    private final CosineSimilarityService cosine = new CosineSimilarityService();
    private final DFSNetworkTraversal dfs = new DFSNetworkTraversal();

    public SimilarityResult analyse(List<SimilarityDocument> documents, double threshold) {
        if (threshold < 0 || threshold > 1) {
            throw new IllegalArgumentException("Threshold must be between 0 and 1");
        }
        List<List<String>> tokens = documents.stream().map(d -> preprocessor.tokenize(d.text())).toList();
        TfidfVectorizer.TfidfModel model = vectorizer.fitTransform(tokens);

        List<SimilarityResult.SimilarPair> pairs = new ArrayList<>();
        NetworkGraph links = new NetworkGraph();
        for (int i = 0; i < documents.size(); i++) {
            for (int j = i + 1; j < documents.size(); j++) {
                Map<String, Double> a = model.vectors().get(i);
                Map<String, Double> b = model.vectors().get(j);
                double score = round(cosine.similarity(a, b));
                if (score >= threshold && score > 0) {
                    long idA = documents.get(i).id();
                    long idB = documents.get(j).id();
                    pairs.add(new SimilarityResult.SimilarPair(idA, idB, score, matchingTerms(a, b)));
                    links.addEdge(idA, idB);
                }
            }
        }
        pairs.sort(Comparator.comparingDouble(SimilarityResult.SimilarPair::similarity).reversed()
                .thenComparingLong(SimilarityResult.SimilarPair::findingA)
                .thenComparingLong(SimilarityResult.SimilarPair::findingB));

        List<List<Long>> groups = dfs.connectedComponents(links);
        return new SimilarityResult(documents.size(), model.idf().size(), threshold, List.copyOf(pairs), groups);
    }

    /** Shared terms, ranked by their contribution to the dot product. */
    private static List<String> matchingTerms(Map<String, Double> a, Map<String, Double> b) {
        return a.keySet().stream()
                .filter(b::containsKey)
                .sorted(Comparator.comparingDouble((String t) -> a.get(t) * b.get(t)).reversed()
                        .thenComparing(Comparator.naturalOrder()))
                .limit(MAX_MATCHING_TERMS)
                .toList();
    }

    private static double round(double v) {
        return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }
}
