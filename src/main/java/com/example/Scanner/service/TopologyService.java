package com.example.Scanner.service;

import com.example.Scanner.dto.algorithm.*;

/** Network graph of a scan and the BFS / DFS traversals over it. */
public interface TopologyService {

    GraphResponse graph(long scanId);

    BfsResponse bfs(long scanId, long startAssetId);

    DfsResponse dfs(long scanId, long startAssetId);

    EdgeView addLink(long scanId, CreateLinkRequest request, Long userId);

    void removeLink(long linkId);
}
