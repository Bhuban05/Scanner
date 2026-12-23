package com.example.Scanner.algorithm.risk;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExposureRuleTest {

    @Test
    void classifiesAddresses() {
        assertThat(ExposureRule.score("203.0.113.10")).isEqualTo(ExposureRule.PUBLIC);
        assertThat(ExposureRule.score("10.1.2.3")).isEqualTo(ExposureRule.PRIVATE);
        assertThat(ExposureRule.score("172.16.0.1")).isEqualTo(ExposureRule.PRIVATE);
        assertThat(ExposureRule.score("172.32.0.1")).isEqualTo(ExposureRule.PUBLIC);
        assertThat(ExposureRule.score("192.168.56.10")).isEqualTo(ExposureRule.PRIVATE);
        assertThat(ExposureRule.score("100.64.0.1")).isEqualTo(ExposureRule.PRIVATE);
        assertThat(ExposureRule.score("127.0.0.1")).isEqualTo(ExposureRule.LOCAL);
        assertThat(ExposureRule.score("169.254.1.1")).isEqualTo(ExposureRule.LOCAL);
        assertThat(ExposureRule.score("::1")).isEqualTo(ExposureRule.LOCAL);
        assertThat(ExposureRule.score("fd00::1")).isEqualTo(ExposureRule.PRIVATE);
        assertThat(ExposureRule.score("2001:db8::1")).isEqualTo(ExposureRule.PUBLIC);
    }

    @Test
    void nonAddressesAreUnknownNotGuessed() {
        assertThat(ExposureRule.score("example.com")).isNull();
        assertThat(ExposureRule.score("256.1.1.1")).isNull();
        assertThat(ExposureRule.score("")).isNull();
        assertThat(ExposureRule.score(null)).isNull();
    }
}
