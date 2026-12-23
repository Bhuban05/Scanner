package com.example.Scanner.service;

import com.example.Scanner.dto.algorithm.PriorityResponse;

/** Remediation order of a scan's open findings, produced by the Max Heap. */
public interface PriorityService {

    PriorityResponse prioritise(long scanId);
}
