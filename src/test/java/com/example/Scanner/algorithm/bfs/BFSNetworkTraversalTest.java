package com.example.Scanner.algorithm.bfs;

import com.example.Scanner.algorithm.graph.Edge;
import com.example.Scanner.algorithm.graph.NetworkGraph;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test network:
 * <pre>
 *   1 ─ 2
 *   │   │
 *   3 ─ 4 ─ 5        6 ─ 7   (separate segment)
 * </pre>
 */
class BFSNetworkTraversalTest {

    private final BFSNetworkTraversal bfs = new BFSNetworkTraversal();

    static NetworkGraph sampleNetwork() {
        return new NetworkGraph()
                .addEdge(1, 2).addEdge(1, 3).addEdge(2, 4).addEdge(3, 4).addEdge(4, 5)
                .addEdge(6, 7);
    }

    @Test
    void visitsLevelByLevel() {
        BFSResult r = bfs.traverse(sampleNetwork(), 1);

        assertThat(r.order()).containsExactly(1L, 2L, 3L, 4L, 5L);
        assertThat(r.levelGroups()).containsExactly(List.of(1L), List.of(2L, 3L), List.of(4L), List.of(5L));
        assertThat(r.levels()).containsExactlyInAnyOrderEntriesOf(Map.of(1L, 0, 2L, 1, 3L, 1, 4L, 2, 5L, 3));
        assertThat(r.treeEdges()).containsExactly(new Edge(1, 2), new Edge(1, 3), new Edge(2, 4), new Edge(4, 5));
    }

    @Test
    void reportsReachableAndUnreachableNodes() {
        BFSResult r = bfs.traverse(sampleNetwork(), 1);
        assertThat(r.visitedCount()).isEqualTo(5);
        assertThat(r.totalNodes()).isEqualTo(7);
        assertThat(r.unreachable()).containsExactly(6L, 7L);
    }

    @Test
    void levelIsShortestHopCount() {
        // 4 is reachable in 2 hops via 2 or via 3; BFS must report 2, never a longer path.
        assertThat(bfs.traverse(sampleNetwork(), 5).levels()).containsEntry(1L, 3).containsEntry(4L, 1);
    }

    @Test
    void singleIsolatedNode() {
        BFSResult r = bfs.traverse(new NetworkGraph().addNode(42), 42);
        assertThat(r.order()).containsExactly(42L);
        assertThat(r.treeEdges()).isEmpty();
    }

    @Test
    void unknownStartNodeIsRejected() {
        assertThatThrownBy(() -> bfs.traverse(sampleNetwork(), 99)).isInstanceOf(IllegalArgumentException.class);
    }
}
