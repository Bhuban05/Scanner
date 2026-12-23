package com.example.Scanner.controller;

import com.example.Scanner.dto.scan.CreateScanRequest;
import com.example.Scanner.dto.scan.ScanResponse;
import com.example.Scanner.security.UserPrincipal;
import com.example.Scanner.service.ScanService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Requesting nmap scans and reading their results. */
@RestController
@RequestMapping("/api/scans")
public class ScanController {

    private final ScanService scans;

    public ScanController(ScanService scans) {
        this.scans = scans;
    }

    /** Queues the scan; poll GET /{id} until the status is COMPLETED or FAILED. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScanResponse create(@Valid @RequestBody CreateScanRequest req,
                               @AuthenticationPrincipal UserPrincipal me) {
        return scans.start(req.target(), me.id());
    }

    @GetMapping("/{id}")
    public ScanResponse get(@PathVariable long id) {
        return scans.get(id);
    }

    @GetMapping
    public List<ScanResponse> list(@RequestParam(defaultValue = "20") int limit) {
        return scans.recent(limit);
    }
}
