package com.example.Scanner.algorithm.heap;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class MaxHeapTest {

    @Test
    void buildMaxHeapMatchesTextbookExample() {
        // Classic textbook example (Cormen et al., BUILD-MAX-HEAP).
        var heap = MaxHeap.buildMaxHeap(List.of(4, 1, 3, 2, 16, 9, 10, 14, 8, 7), Comparator.naturalOrder(), false);
        assertThat(heap.toList()).containsExactly(16, 14, 10, 8, 7, 9, 3, 2, 4, 1);
        assertThat(heap.isValidHeap()).isTrue();
    }

    @Test
    void insertKeepsMaximumAtRoot() {
        var heap = new MaxHeap<Integer>(Comparator.naturalOrder());
        for (int v : new int[]{5, 3, 17, 10, 84, 19, 6, 22, 9}) {
            heap.insert(v);
            assertThat(heap.isValidHeap()).isTrue();
        }
        assertThat(heap.peek()).contains(84);
        assertThat(heap.size()).isEqualTo(9);
    }

    @Test
    void extractMaxReturnsDescendingOrder() {
        var heap = MaxHeap.buildMaxHeap(List.of(5, 3, 17, 10, 84, 19, 6, 22, 9), Comparator.naturalOrder(), false);
        List<Integer> out = new ArrayList<>();
        while (!heap.isEmpty()) {
            out.add(heap.extractMax().orElseThrow());
        }
        assertThat(out).containsExactly(84, 22, 19, 17, 10, 9, 6, 5, 3);
        assertThat(heap.extractMax()).isEmpty();
        assertThat(heap.peek()).isEmpty();
    }

    @Test
    void updateRepairsHeapInBothDirections() {
        var heap = MaxHeap.buildMaxHeap(List.of(50, 40, 30, 20, 10), Comparator.naturalOrder(), false);
        assertThat(heap.update(10, 99)).isTrue();   // increase: sifts up to the root
        assertThat(heap.peek()).contains(99);
        assertThat(heap.update(99, 1)).isTrue();    // decrease: sifts down
        assertThat(heap.peek()).contains(50);
        assertThat(heap.isValidHeap()).isTrue();
        assertThat(heap.update(12345, 1)).isFalse();
    }

    @Test
    void agreesWithSortingOnRandomData() {
        Random random = new Random(42);
        List<Integer> data = new ArrayList<>();
        for (int i = 0; i < 2_000; i++) {
            data.add(random.nextInt(10_000));
        }
        var heap = MaxHeap.buildMaxHeap(data, Comparator.naturalOrder(), false);
        List<Integer> extracted = new ArrayList<>();
        while (!heap.isEmpty()) {
            extracted.add(heap.extractMax().orElseThrow());
        }
        // Sorting is used only here, as an independent check of the heap's output.
        assertThat(extracted).isEqualTo(data.stream().sorted(Comparator.reverseOrder()).toList());
    }

    @Test
    void recordsStepsWhenAsked() {
        var heap = MaxHeap.buildMaxHeap(List.of(1, 2, 3), Comparator.naturalOrder(), true);
        assertThat(heap.steps()).first().extracting(HeapStep::operation).isEqualTo("BUILD");
        assertThat(heap.steps()).anyMatch(s -> s.operation().equals("SWAP"));
    }
}
