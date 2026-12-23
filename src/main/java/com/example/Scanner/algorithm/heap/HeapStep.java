package com.example.Scanner.algorithm.heap;

/**
 * One recorded heap operation, used by the frontend to animate how the heap works.
 *
 * @param operation INSERT, SWAP, EXTRACT, MOVE_LAST_TO_ROOT, UPDATE or BUILD
 * @param i         first array index involved (-1 if none)
 * @param j         second array index involved (-1 if none)
 */
public record HeapStep(String operation, int i, int j) {
}
