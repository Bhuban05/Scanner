package com.example.Scanner.service.impl;

import com.example.Scanner.algorithm.bfs.BFSNetworkTraversal;
import com.example.Scanner.algorithm.bfs.BFSResult;
import com.example.Scanner.algorithm.dfs.DFSNetworkTraversal;
import com.example.Scanner.algorithm.dfs.DFSResult;
import com.example.Scanner.algorithm.graph.Edge;
import com.example.Scanner.algorithm.graph.NetworkGraph;
import com.example.Scanner.dto.algorithm.*;
import com.example.Scanner.entity.Asset;
import com.example.Scanner.entity.AssetLink;
import com.example.Scanner.entity.enums.LinkSource;
import com.example.Scanner.exception.BadRequestException;
import com.example.Scanner.exception.ConflictException;
import com.example.Scanner.exception.ResourceNotFoundException;
import com.example.Scanner.repository.AssetLinkRepository;
import com.example.Scanner.repository.AssetRepository;
import com.example.Scanner.repository.ScanRepository;
import com.example.Scanner.repository.UserRepository;
import com.example.Scanner.service.TopologyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds the network graph of a scan from real data: every discovered asset is a node and every
 * stored asset link (discovered or analyst-modelled) is an edge. No connections are inferred.
 */
@Service
public class TopologyServiceImpl implements TopologyService {

    private final ScanRepository scans;
    private final AssetRepository assets;
    private final AssetLinkRepository links;
    private final UserRepository users;
    private final BFSNetworkTraversal bfs;
    private final DFSNetworkTraversal dfs;

    public TopologyServiceImpl(ScanRepository scans, AssetRepository assets, AssetLinkRepository links,
                               UserRepository users, BFSNetworkTraversal bfs, DFSNetworkTraversal dfs) {
        this.scans = scans;
        this.assets = assets;
        this.links = links;
        this.users = users;
        this.bfs = bfs;
        this.dfs = dfs;
    }

    /** Graph data loaded once per request. */
    private record ScanGraph(long scanId, Map<Long, Asset> assets, List<AssetLink> links, NetworkGraph graph) {
    }

    @Override
    @Transactional(readOnly = true)
    public GraphResponse graph(long scanId) {
        return toResponse(load(scanId));
    }

    @Override
    @Transactional(readOnly = true)
    public BfsResponse bfs(long scanId, long startAssetId) {
        ScanGraph g = load(scanId);
        requireNode(g, startAssetId);
        BFSResult r = bfs.traverse(g.graph(), startAssetId);
        return new BfsResponse(scanId, node(g.assets().get(startAssetId)), r.order(), r.levelGroups(), r.levels(),
                treeEdges(r.treeEdges()), r.visitedCount(), r.totalNodes(), r.unreachable(), toResponse(g),
                AlgorithmInfo.BFS);
    }

    @Override
    @Transactional(readOnly = true)
    public DfsResponse dfs(long scanId, long startAssetId) {
        ScanGraph g = load(scanId);
        requireNode(g, startAssetId);
        DFSResult r = dfs.traverse(g.graph(), startAssetId);
        return new DfsResponse(scanId, node(g.assets().get(startAssetId)), r.order(), r.depths(),
                treeEdges(r.treeEdges()), r.maxDepth(), r.visitedCount(), r.totalNodes(),
                dfs.connectedComponents(g.graph()), toResponse(g), AlgorithmInfo.DFS);
    }

    @Override
    @Transactional
    public EdgeView addLink(long scanId, CreateLinkRequest req, Long userId) {
        requireScan(scanId);
        if (req.assetAId().equals(req.assetBId())) {
            throw new BadRequestException("An asset cannot be linked to itself");
        }
        Asset a = assets.findById(req.assetAId()).orElseThrow(() -> ResourceNotFoundException.of("Asset " + req.assetAId()));
        Asset b = assets.findById(req.assetBId()).orElseThrow(() -> ResourceNotFoundException.of("Asset " + req.assetBId()));
        if (!a.getScan().getId().equals(scanId) || !b.getScan().getId().equals(scanId)) {
            throw new BadRequestException("Both assets must belong to scan " + scanId);
        }
        Asset low = a.getId() < b.getId() ? a : b;
        Asset high = low == a ? b : a;
        if (links.existsByAssetAIdAndAssetBId(low.getId(), high.getId())) {
            throw new ConflictException("These assets are already linked");
        }
        var link = new AssetLink();
        link.setAssetA(low);
        link.setAssetB(high);
        link.setSource(LinkSource.MODELLED);
        link.setNote(req.note() == null || req.note().isBlank() ? null : req.note().trim());
        link.setCreatedBy(userId == null ? null : users.getReferenceById(userId));
        links.save(link);
        return new EdgeView(low.getId(), high.getId(), link.getId(), link.getSource().name());
    }

    @Override
    @Transactional
    public void removeLink(long linkId) {
        AssetLink link = links.findById(linkId).orElseThrow(() -> ResourceNotFoundException.of("Link"));
        if (link.getSource() != LinkSource.MODELLED) {
            throw new BadRequestException("Only analyst-modelled links can be removed; discovered links are scanner evidence");
        }
        links.delete(link);
    }

    private ScanGraph load(long scanId) {
        requireScan(scanId);
        Map<Long, Asset> byId = assets.findByScanIdOrderByIdAsc(scanId).stream()
                .collect(Collectors.toMap(Asset::getId, Function.identity(), (x, y) -> x, LinkedHashMap::new));
        List<AssetLink> scanLinks = links.findByScanId(scanId);
        NetworkGraph graph = new NetworkGraph();
        byId.keySet().forEach(graph::addNode);
        scanLinks.forEach(l -> graph.addEdge(l.getAssetA().getId(), l.getAssetB().getId()));
        return new ScanGraph(scanId, byId, scanLinks, graph);
    }

    private void requireScan(long scanId) {
        if (!scans.existsById(scanId)) {
            throw ResourceNotFoundException.of("Scan " + scanId);
        }
    }

    private static void requireNode(ScanGraph g, long assetId) {
        if (!g.graph().hasNode(assetId)) {
            throw new BadRequestException("Asset " + assetId + " is not part of scan " + g.scanId());
        }
    }

    private static GraphResponse toResponse(ScanGraph g) {
        List<NodeView> nodes = g.assets().values().stream().map(TopologyServiceImpl::node).toList();
        List<EdgeView> edges = g.links().stream()
                .map(l -> new EdgeView(l.getAssetA().getId(), l.getAssetB().getId(), l.getId(), l.getSource().name()))
                .toList();
        return new GraphResponse(g.scanId(), nodes, edges);
    }

    private static NodeView node(Asset a) {
        return new NodeView(a.getId(), a.getIpAddress(), a.getHostname(), a.getHostStatus());
    }

    private static List<EdgeView> treeEdges(List<Edge> edges) {
        return edges.stream().map(e -> new EdgeView(e.from(), e.to(), null, null)).toList();
    }
}
