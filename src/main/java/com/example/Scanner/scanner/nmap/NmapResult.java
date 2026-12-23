package com.example.Scanner.scanner.nmap;

import java.util.List;

/** Raw result of one nmap run, before it is normalised into entities. */
public record NmapResult(String ipAddress, String hostname, String hostStatus, List<Port> openPorts) {

    public record Port(int portNumber, String protocol, String state, String serviceName,
                       String product, String version) {
    }
}
