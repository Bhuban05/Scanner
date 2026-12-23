package com.example.Scanner.controller;

import com.example.Scanner.dto.algorithm.CreateLinkRequest;
import com.example.Scanner.dto.algorithm.EdgeView;
import com.example.Scanner.dto.algorithm.GraphResponse;
import com.example.Scanner.security.UserPrincipal;
import com.example.Scanner.service.TopologyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** The network graph of a scan, and analyst-modelled links between its assets. */
@RestController
@RequestMapping("/api/topology")
public class TopologyController {

    private final TopologyService topology;

    public TopologyController(TopologyService topology) {
        this.topology = topology;
    }

    @GetMapping("/scans/{scanId}")
    public GraphResponse graph(@PathVariable long scanId) {
        return topology.graph(scanId);
    }

    @PostMapping("/scans/{scanId}/links")
    @ResponseStatus(HttpStatus.CREATED)
    public EdgeView addLink(@AuthenticationPrincipal UserPrincipal me, @PathVariable long scanId,
                            @Valid @RequestBody CreateLinkRequest request) {
        return topology.addLink(scanId, request, me.id());
    }

    @DeleteMapping("/links/{linkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeLink(@PathVariable long linkId) {
        topology.removeLink(linkId);
    }
}
