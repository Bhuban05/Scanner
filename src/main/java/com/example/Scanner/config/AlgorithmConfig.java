package com.example.Scanner.config;

import com.example.Scanner.algorithm.bfs.BFSNetworkTraversal;
import com.example.Scanner.algorithm.dfs.DFSNetworkTraversal;
import com.example.Scanner.algorithm.risk.RiskScoringConfig;
import com.example.Scanner.algorithm.risk.RiskScoringService;
import com.example.Scanner.algorithm.similarity.FindingSimilarityService;
import com.example.Scanner.config.properties.RiskWeightsProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the algorithm classes as Spring beans. The algorithm package itself has no Spring
 * annotations, so each algorithm can be used and unit-tested as plain Java.
 */
@Configuration
public class AlgorithmConfig {

    @Bean
    BFSNetworkTraversal bfsNetworkTraversal() {
        return new BFSNetworkTraversal();
    }

    @Bean
    DFSNetworkTraversal dfsNetworkTraversal() {
        return new DFSNetworkTraversal();
    }

    @Bean
    RiskScoringService riskScoringService(RiskWeightsProperties w) {
        return new RiskScoringService(new RiskScoringConfig(w.severity(), w.cvss(), w.confidence(), w.exposure(),
                w.assetImportance()));
    }

    @Bean
    FindingSimilarityService findingSimilarityService() {
        return new FindingSimilarityService();
    }
}
