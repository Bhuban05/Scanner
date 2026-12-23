package com.example.Scanner.dto.dashboard;

import java.time.LocalDate;

public record ScanActivityPoint(LocalDate date, long total, long completed, long failed) {
}
