package com.example.Scanner.algorithm.dfs;

import com.example.Scanner.algorithm.graph.Edge;
import com.example.Scanner.algorithm.graph.NetworkGraph;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DFSNetworkTraversalTest {

    private final DFSNetworkTraversal dfs = new DFSNetworkTraversal();

    /** Same network as the BFS test: 1-2, 1-3, 2-4, 3-4, 4-5 and a separate 6-7. */
    static NetworkGraph sampleNetwork() {
        return new NetworkGraph()
                .addEdge(1, 2).addEdge(1, 3).addEdge(2, 4).addEdge(3, 4).addEdge(4, 5)
                .addEdge(6, 7);
    }

    @Test
    void goesDeepBeforeWide() {
        // 1 → 2 → 4 → 3 (dead end, back to 4) → 5. BFS would have visited 3 before 4.
        DFSResult r = dfs.traverse(sampleNetwork(), 1);
        assertThat(r.order()).containsExactly(1L, 2L, 4L, 3L, 5L);
        assertThat(r.treeEdges()).containsExactly(new Edge(1, 2), new Edge(2, 4), new Edge(4, 3), new Edge(4, 5));
        assertThat(r.depths()).containsEntry(3L, 3).containsEntry(5L, 3);
        assertThat(r.maxDepth()).isEqualTo(3);
        assertThat(r.visitedCount()).isEqualTo(5);
    }

    @Test
    void findsConnectedComponents() {
        NetworkGraph g = sampleNetwork().addNode(8);
        assertThat(dfs.connectedComponents(g))
                .containsExactly(List.of(1L, 2L, 3L, 4L, 5L), List.of(6L, 7L), List.of(8L));
    }

    @Test
    void longChainDoesNotOverflowTheStack() {
        NetworkGraph chain = new NetworkGraph();
        for (long i = 0; i < 50_000; i++) {
            chain.addEdge(i, i + 1);
        }
        DFSResult r = dfs.traverse(chain, 0);
        assertThat(r.visitedCount()).isEqualTo(50_001);
        assertThat(r.maxDepth()).isEqualTo(50_000);
    }

    @Test
    void unknownStartNodeIsRejected() {
        assertThatThrownBy(() -> dfs.traverse(sampleNetwork(), 99)).isInstanceOf(IllegalArgumentException.class);
    }
}
