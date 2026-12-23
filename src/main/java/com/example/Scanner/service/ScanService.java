package com.example.Scanner.service;

import com.example.Scanner.dto.scan.ScanResponse;

import java.util.List;

/** Requesting scans and reading their results. Scans run in the background. */
public interface ScanService {

    /**
     * Queues an nmap scan against {@code target} (URL, hostname or IPv4) and returns
     * immediately; the scan itself runs on a worker thread.
     */
    ScanResponse start(String target, Long userId);

    /** One scan with its assets, ports and findings. */
    ScanResponse get(long scanId);

    /** The most recent scans, newest first, with counts only. */
    List<ScanResponse> recent(int limit);
}
