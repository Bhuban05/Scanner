package com.example.Scanner.algorithm.risk;

import com.example.Scanner.entity.enums.RiskCategory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class RiskScoringServiceTest {

    private final RiskScoringService service = new RiskScoringService(RiskScoringConfig.defaults());

    @Test
    void allInputsUseTheSpecifiedWeights() {
        // 100×0.30 + 98×0.30 + 80×0.15 + 100×0.15 + 50×0.10 = 30 + 29.4 + 12 + 15 + 5 = 91.4
        var r = service.calculate(new RiskInput(100.0, 98.0, 80.0, 100.0, 50.0));
        assertThat(r.score()).isEqualTo(91.4);
        assertThat(r.category()).isEqualTo(RiskCategory.CRITICAL);
        assertThat(r.notes()).isEmpty();
        assertThat(r.factors()).extracting(RiskCalculationResult.FactorContribution::contribution)
                .containsExactly(30.0, 29.4, 12.0, 15.0, 5.0);
    }

    @Test
    void missingCvssWeightIsRedistributedNotGuessed() {
        // Available weights 0.30 + 0.15 + 0.15 + 0.10 = 0.70
        // (80×0.30 + 60×0.15 + 60×0.15 + 50×0.10) / 0.70 = 47 / 0.70 = 67.142857 → 67.14
        var r = service.calculate(new RiskInput(80.0, null, 60.0, 60.0, 50.0));
        assertThat(r.score()).isEqualTo(67.14);
        assertThat(r.category()).isEqualTo(RiskCategory.MEDIUM);
        assertThat(r.factors().get(1).available()).isFalse();
        assertThat(r.factors().get(0).effectiveWeight()).isCloseTo(0.30 / 0.70, within(1e-9));
        assertThat(r.notes()).singleElement().asString().contains("CVSS is not available");
    }

    @Test
    void noInputsGivesInformational() {
        var r = service.calculate(new RiskInput(null, null, null, null, null));
        assertThat(r.score()).isZero();
        assertThat(r.category()).isEqualTo(RiskCategory.INFORMATIONAL);
    }

    @Test
    void categoryBoundaries() {
        assertThat(RiskScoringService.categorise(100)).isEqualTo(RiskCategory.CRITICAL);
        assertThat(RiskScoringService.categorise(90)).isEqualTo(RiskCategory.CRITICAL);
        assertThat(RiskScoringService.categorise(89.99)).isEqualTo(RiskCategory.HIGH);
        assertThat(RiskScoringService.categorise(70)).isEqualTo(RiskCategory.HIGH);
        assertThat(RiskScoringService.categorise(69.99)).isEqualTo(RiskCategory.MEDIUM);
        assertThat(RiskScoringService.categorise(40)).isEqualTo(RiskCategory.MEDIUM);
        assertThat(RiskScoringService.categorise(39.99)).isEqualTo(RiskCategory.LOW);
        assertThat(RiskScoringService.categorise(0.01)).isEqualTo(RiskCategory.LOW);
        assertThat(RiskScoringService.categorise(0)).isEqualTo(RiskCategory.INFORMATIONAL);
    }

    @Test
    void invalidConfigurationAndInputsAreRejected() {
        assertThatThrownBy(() -> new RiskScoringConfig(0.5, 0.5, 0.5, 0, 0)).hasMessageContaining("add up to 1.0");
        assertThatThrownBy(() -> new RiskScoringConfig(-0.1, 0.5, 0.3, 0.2, 0.1)).hasMessageContaining("non-negative");
        assertThatThrownBy(() -> new RiskInput(101.0, null, null, null, null)).hasMessageContaining("between 0 and 100");
    }

    @Test
    void formulaShowsTheCalculation() {
        var r = service.calculate(new RiskInput(100.0, 98.0, 80.0, 100.0, 50.0));
        assertThat(r.formula()).startsWith("100.00×0.3000 + 98.00×0.3000").endsWith("= 91.40 → CRITICAL");
    }
}
