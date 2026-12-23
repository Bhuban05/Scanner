package com.example.Scanner.dto.algorithm;

/** A network node (asset) as shown on the topology graph. */
public record NodeView(long id, String ipAddress, String hostname, String hostStatus) {
}
