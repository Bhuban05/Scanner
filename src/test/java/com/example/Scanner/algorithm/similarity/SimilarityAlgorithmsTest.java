package com.example.Scanner.algorithm.similarity;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class SimilarityAlgorithmsTest {

    private final TextPreprocessor pre = new TextPreprocessor();
    private final CosineSimilarityService cosine = new CosineSimilarityService();

    private static final String A = "Missing HTTP security headers";
    private static final String B = "HTTP response does not include security headers";
    private static final String C = "SQL injection in login parameter";

    @Test
    void preprocessingNormalisesRemovesStopWordsAndPlurals() {
        assertThat(pre.tokenize(A)).containsExactly("missing", "http", "security", "header");
        assertThat(pre.tokenize(B)).containsExactly("http", "response", "include", "security", "header");
        assertThat(pre.tokenize("X-Frame-Options header not set (CVE-2021-44228)"))
                .containsExactly("x-frame-options", "header", "set", "cve-2021-44228");
        assertThat(TextPreprocessor.singular("policies")).isEqualTo("policy");
        assertThat(TextPreprocessor.singular("status")).isEqualTo("status");
        assertThat(pre.tokenize(null)).isEmpty();
    }

    @Test
    void tfidfMatchesHandCalculation() {
        var model = new TfidfVectorizer().fitTransform(List.of(pre.tokenize(A), pre.tokenize(B), pre.tokenize(C)));
        // N = 3. "http" is in 2 documents: ln(4/3)+1 = 1.287682. "missing" is in 1: ln(4/2)+1 = 1.693147.
        assertThat(model.idf().get("http")).isCloseTo(1.287682, within(1e-6));
        assertThat(model.idf().get("missing")).isCloseTo(1.693147, within(1e-6));
        // In A (4 terms), TF("missing") = 1/4, so TF-IDF = 0.25 × 1.693147.
        assertThat(model.vectors().get(0).get("missing")).isCloseTo(0.423287, within(1e-6));
    }

    @Test
    void cosineBasics() {
        Map<String, Double> v = Map.of("a", 1.0, "b", 2.0);
        assertThat(cosine.similarity(v, v)).isCloseTo(1.0, within(1e-12));
        assertThat(cosine.similarity(v, Map.of("a", 10.0, "b", 20.0))).isCloseTo(1.0, within(1e-12)); // scale-invariant
        assertThat(cosine.similarity(v, Map.of("c", 1.0))).isZero();
        assertThat(cosine.similarity(v, Map.of())).isZero();
    }

    @Test
    void specExampleIsScoredAsSimilarAndUnrelatedFindingIsNot() {
        var docs = List.of(
                new FindingSimilarityService.SimilarityDocument(1, A),
                new FindingSimilarityService.SimilarityDocument(2, B),
                new FindingSimilarityService.SimilarityDocument(3, C));
        SimilarityResult r = new FindingSimilarityService().analyse(docs, 0.0);

        // Hand calculation: dot = 0.248712, |A| = 0.700036, |B| = 0.654462 → 0.5429
        assertThat(r.pairs()).singleElement().satisfies(p -> {
            assertThat(p.findingA()).isEqualTo(1);
            assertThat(p.findingB()).isEqualTo(2);
            assertThat(p.similarity()).isCloseTo(0.5429, within(0.0001));
            assertThat(p.matchingTerms()).containsExactlyInAnyOrder("http", "security", "header");
        });
        assertThat(r.groups()).containsExactly(List.of(1L, 2L));
        assertThat(r.documentCount()).isEqualTo(3);
    }

    @Test
    void thresholdFiltersPairsAndGroupsAreTransitive() {
        var docs = List.of(
                new FindingSimilarityService.SimilarityDocument(10, "Cookie without HttpOnly flag"),
                new FindingSimilarityService.SimilarityDocument(11, "Cookie without HttpOnly flag"),
                new FindingSimilarityService.SimilarityDocument(12, "Cookie without HttpOnly flag set"),
                new FindingSimilarityService.SimilarityDocument(13, "Outdated OpenSSH version detected"));
        // Identical texts score 1.0. Adding the rare word "set" to 12 lowers its score with 10 and 11
        // to 0.7872 (hand calculation: dot 0.299213 / (0.611572 × 0.621499)).
        SimilarityResult strict = new FindingSimilarityService().analyse(docs, 0.8);
        assertThat(strict.groups()).containsExactly(List.of(10L, 11L));

        SimilarityResult r = new FindingSimilarityService().analyse(docs, 0.75);
        assertThat(r.pairs()).first().satisfies(p -> assertThat(p.similarity()).isEqualTo(1.0));
        assertThat(r.pairs()).filteredOn(p -> p.findingB() == 12)
                .allSatisfy(p -> assertThat(p.similarity()).isCloseTo(0.7872, within(0.0001)));
        assertThat(r.groups()).containsExactly(List.of(10L, 11L, 12L));
        assertThat(r.pairs()).noneMatch(p -> p.findingA() == 13 || p.findingB() == 13);
    }
}
