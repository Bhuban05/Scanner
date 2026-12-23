package com.example.Scanner.algorithm.heap;

/**
 * A finding as seen by the priority queue.
 *
 * @param findingId    id of the finding
 * @param riskScore    calculated weighted risk score, 0-100
 * @param severityRank scanner severity as a number (CRITICAL=4 ... INFO=0), used to break ties
 */
public record PriorityItem(long findingId, double riskScore, int severityRank) {

    /**
     * Priority order: higher risk score first; on a tie, higher severity; on a further tie,
     * the older finding (smaller id) first, so the order is always deterministic.
     */
    public static int compare(PriorityItem a, PriorityItem b) {
        int c = Double.compare(a.riskScore, b.riskScore);
        if (c != 0) {
            return c;
        }
        c = Integer.compare(a.severityRank, b.severityRank);
        if (c != 0) {
            return c;
        }
        return Long.compare(b.findingId, a.findingId);
    }
}
