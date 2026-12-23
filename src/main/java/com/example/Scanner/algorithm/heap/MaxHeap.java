package com.example.Scanner.algorithm.heap;

import java.util.*;

/**
 * Algorithm 3 (data structure): an array-based binary Max Heap written from scratch.
 *
 * <p><b>Heap property:</b> every parent is greater than or equal to its children, so the largest
 * element is always at index 0. For the element at index i, its children are at 2i+1 and 2i+2
 * and its parent is at (i-1)/2.
 *
 * <ul>
 *   <li>{@link #insert}: add at the end, then <i>sift up</i> (swap with the parent while larger). O(log n)</li>
 *   <li>{@link #peek}: read index 0. O(1)</li>
 *   <li>{@link #extractMax}: take index 0, move the last element to the root, then {@link #heapify}. O(log n)</li>
 *   <li>{@link #heapify}: <i>sift down</i> from an index, swapping with the larger child until the heap property holds. O(log n)</li>
 *   <li>{@link #buildMaxHeap}: heapify every non-leaf from the bottom up. O(n), faster than n inserts.</li>
 *   <li>{@link #update}: replace an element, then sift up or down. O(n) to find it, O(log n) to repair.</li>
 * </ul>
 *
 * <p>No sorting library is used. <b>Space:</b> O(n).
 */
public class MaxHeap<T> {

    private final List<T> items = new ArrayList<>();
    private final Comparator<? super T> comparator;
    private final List<HeapStep> trace;

    /** @param recordSteps keep a log of swaps and operations for visualisation */
    public MaxHeap(Comparator<? super T> comparator, boolean recordSteps) {
        this.comparator = Objects.requireNonNull(comparator);
        this.trace = recordSteps ? new ArrayList<>() : null;
    }

    public MaxHeap(Comparator<? super T> comparator) {
        this(comparator, false);
    }

    /** Builds a heap from existing elements in O(n) using bottom-up heapify. */
    public static <T> MaxHeap<T> buildMaxHeap(Collection<? extends T> elements, Comparator<? super T> comparator,
                                              boolean recordSteps) {
        MaxHeap<T> heap = new MaxHeap<>(comparator, recordSteps);
        heap.items.addAll(elements);
        heap.record("BUILD", -1, -1);
        for (int i = heap.items.size() / 2 - 1; i >= 0; i--) {
            heap.heapify(i);
        }
        return heap;
    }

    public void insert(T element) {
        items.add(Objects.requireNonNull(element));
        record("INSERT", items.size() - 1, -1);
        siftUp(items.size() - 1);
    }

    public Optional<T> peek() {
        return items.isEmpty() ? Optional.empty() : Optional.of(items.get(0));
    }

    public Optional<T> extractMax() {
        if (items.isEmpty()) {
            return Optional.empty();
        }
        T max = items.get(0);
        record("EXTRACT", 0, -1);
        T last = items.remove(items.size() - 1);
        if (!items.isEmpty()) {
            items.set(0, last);
            record("MOVE_LAST_TO_ROOT", items.size(), 0);
            heapify(0);
        }
        return Optional.of(max);
    }

    /** Sift down: restores the heap property below index i, assuming both subtrees are already heaps. */
    public void heapify(int i) {
        int n = items.size();
        while (true) {
            int left = 2 * i + 1;
            int right = left + 1;
            int largest = i;
            if (left < n && greater(left, largest)) {
                largest = left;
            }
            if (right < n && greater(right, largest)) {
                largest = right;
            }
            if (largest == i) {
                return;
            }
            swap(i, largest);
            i = largest;
        }
    }

    /**
     * Replaces the first element equal to {@code oldElement} with {@code newElement} and repairs
     * the heap: sift up if the priority increased, sift down if it decreased.
     *
     * @return false if no such element is in the heap
     */
    public boolean update(T oldElement, T newElement) {
        int index = items.indexOf(oldElement);
        if (index < 0) {
            return false;
        }
        items.set(index, Objects.requireNonNull(newElement));
        record("UPDATE", index, -1);
        if (comparator.compare(newElement, oldElement) > 0) {
            siftUp(index);
        } else {
            heapify(index);
        }
        return true;
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** The internal array in level order (index 0 = root). */
    public List<T> toList() {
        return List.copyOf(items);
    }

    /** Checks the heap property for every parent/child pair. O(n). Used by tests. */
    public boolean isValidHeap() {
        for (int i = 1; i < items.size(); i++) {
            if (greater(i, (i - 1) / 2)) {
                return false;
            }
        }
        return true;
    }

    public List<HeapStep> steps() {
        return trace == null ? List.of() : List.copyOf(trace);
    }

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (!greater(i, parent)) {
                return;
            }
            swap(i, parent);
            i = parent;
        }
    }

    private boolean greater(int a, int b) {
        return comparator.compare(items.get(a), items.get(b)) > 0;
    }

    private void swap(int a, int b) {
        T tmp = items.get(a);
        items.set(a, items.get(b));
        items.set(b, tmp);
        record("SWAP", a, b);
    }

    private void record(String op, int i, int j) {
        if (trace != null) {
            trace.add(new HeapStep(op, i, j));
        }
    }
}
