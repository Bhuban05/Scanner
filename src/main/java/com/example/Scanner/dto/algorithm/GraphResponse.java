package com.example.Scanner.dto.algorithm;

import java.util.List;

public record GraphResponse(long scanId, List<NodeView> nodes, List<EdgeView> edges) {
}
