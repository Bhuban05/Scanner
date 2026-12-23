package com.example.Scanner.dto.algorithm;

/** A graph edge. linkId and source are null for edges that are part of a traversal tree only. */
public record EdgeView(long from, long to, Long linkId, String source) {
}
