package com.example.Scanner.service.impl;

import com.example.Scanner.dto.dashboard.FindingSummary;
import com.example.Scanner.dto.scan.ScanResponse;
import com.example.Scanner.entity.Asset;
import com.example.Scanner.entity.Finding;
import com.example.Scanner.entity.Port;
import com.example.Scanner.entity.Scan;
import com.example.Scanner.entity.Target;
import com.example.Scanner.entity.User;
import com.example.Scanner.entity.enums.AuthorizationStatus;
import com.example.Scanner.entity.enums.Confidence;
import com.example.Scanner.entity.enums.FindingSource;
import com.example.Scanner.entity.enums.ScanStatus;
import com.example.Scanner.entity.enums.ScanType;
import com.example.Scanner.entity.enums.Severity;
import com.example.Scanner.entity.enums.TargetType;
import com.example.Scanner.exception.BadRequestException;
import com.example.Scanner.exception.ResourceNotFoundException;
import com.example.Scanner.mapper.FindingMapper;
import com.example.Scanner.repository.AssetRepository;
import com.example.Scanner.repository.FindingRepository;
import com.example.Scanner.repository.PortRepository;
import com.example.Scanner.repository.ScanRepository;
import com.example.Scanner.repository.TargetRepository;
import com.example.Scanner.repository.UserRepository;
import com.example.Scanner.scanner.nmap.NmapClient;
import com.example.Scanner.scanner.nmap.NmapResult;
import com.example.Scanner.service.RiskAnalysisService;
import com.example.Scanner.service.ScanService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Turns an analyst's "scan this" request into a real nmap run: the target and scan row are
 * stored first, nmap runs on a worker thread, and the parsed ports and findings are written
 * back and scored by the Weighted Risk Scoring algorithm.
 */
@Service
public class ScanServiceImpl implements ScanService {

    private static final Logger log = LoggerFactory.getLogger(ScanServiceImpl.class);

    /** Target column is 120 chars; keep host names inside it. */
    private static final int MAX_HOST_LENGTH = 120;
    private static final String SCAN_PROFILE = "nmap-top-100";

    /** URL, hostname or dotted IPv4 — after scheme/path/port have been stripped. */
    private static final java.util.regex.Pattern HOST_PATTERN =
            java.util.regex.Pattern.compile("^[a-z0-9](?:[a-z0-9.-]{0,118}[a-z0-9])?$");
    private static final java.util.regex.Pattern IPV4_PATTERN =
            java.util.regex.Pattern.compile("^(?:\\d{1,3}\\.){3}\\d{1,3}$");

    /** An open port that is a finding on its own, regardless of the service banner. */
    private record RiskRule(Severity severity, String title, String description, String remediation) {
    }

    private static final Map<Integer, RiskRule> RISK_RULES = Map.ofEntries(
            Map.entry(21, new RiskRule(Severity.MEDIUM, "FTP service exposed",
                    "FTP sends user names and passwords in clear text.",
                    "Disable FTP or restrict it to a trusted management network; use SFTP instead.")),
            Map.entry(23, new RiskRule(Severity.HIGH, "Telnet service exposed",
                    "Telnet transmits credentials and session data unencrypted.",
                    "Disable Telnet and use SSH for remote administration.")),
            Map.entry(110, new RiskRule(Severity.MEDIUM, "POP3 service exposed over cleartext",
                    "POP3 passwords travel in clear text unless STARTTLS is enforced.",
                    "Require STARTTLS or disable plain-text POP3.")),
            Map.entry(143, new RiskRule(Severity.MEDIUM, "IMAP service exposed over cleartext",
                    "IMAP credentials travel in clear text unless STARTTLS is enforced.",
                    "Require STARTTLS or disable plain-text IMAP.")),
            Map.entry(135, new RiskRule(Severity.MEDIUM, "MSRPC endpoint mapper exposed",
                    "The RPC endpoint mapper is frequently used for enumeration and lateral movement.",
                    "Block port 135 at the network perimeter.")),
            Map.entry(139, new RiskRule(Severity.HIGH, "NetBIOS session service exposed",
                    "NetBIOS reveals host and share information and is a common lateral-movement vector.",
                    "Disable NetBIOS over TCP/IP and block port 139.")),
            Map.entry(445, new RiskRule(Severity.HIGH, "SMB service exposed",
                    "SMB is a frequent target of wormable vulnerabilities (e.g. EternalBlue).",
                    "Block port 445 from untrusted networks and require SMB signing.")),
            Map.entry(1433, new RiskRule(Severity.MEDIUM, "Microsoft SQL Server exposed",
                    "An internet-reachable database listener can be brute-forced or exploited.",
                    "Bind the database to localhost/VPN and restrict port 1433.")),
            Map.entry(3306, new RiskRule(Severity.MEDIUM, "MySQL service exposed",
                    "An internet-reachable database listener can be brute-forced or exploited.",
                    "Bind MySQL to localhost/VPN and restrict port 3306.")),
            Map.entry(5432, new RiskRule(Severity.MEDIUM, "PostgreSQL service exposed",
                    "An internet-reachable database listener can be brute-forced or exploited.",
                    "Bind PostgreSQL to localhost/VPN and restrict port 5432.")),
            Map.entry(3389, new RiskRule(Severity.HIGH, "Remote Desktop (RDP) exposed",
                    "Exposed RDP is a common brute-force and exploitation target.",
                    "Place RDP behind a VPN or gateway and enable Network Level Authentication.")),
            Map.entry(5900, new RiskRule(Severity.MEDIUM, "VNC service exposed",
                    "VNC often protects sessions with weak authentication.",
                    "Tunnel VNC over SSH/VPN and require strong passwords.")),
            Map.entry(2049, new RiskRule(Severity.MEDIUM, "NFS service exposed",
                    "Misconfigured NFS shares can expose entire file systems to the network.",
                    "Restrict exports to known clients and block port 2049 externally.")),
            Map.entry(80, new RiskRule(Severity.LOW, "Plaintext HTTP service",
                    "Traffic to this service can be intercepted and modified in transit.",
                    "Serve the site over HTTPS and redirect HTTP to HTTPS.")));

    private final TargetRepository targets;
    private final ScanRepository scans;
    private final AssetRepository assets;
    private final PortRepository ports;
    private final FindingRepository findings;
    private final UserRepository users;
    private final FindingMapper findingMapper;
    private final NmapClient nmap;
    private final RiskAnalysisService riskAnalysis;

    private final ExecutorService workers = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "scan-worker");
        thread.setDaemon(true);
        return thread;
    });

    public ScanServiceImpl(TargetRepository targets, ScanRepository scans, AssetRepository assets,
                           PortRepository ports, FindingRepository findings, UserRepository users,
                           FindingMapper findingMapper, NmapClient nmap, RiskAnalysisService riskAnalysis) {
        this.targets = targets;
        this.scans = scans;
        this.assets = assets;
        this.ports = ports;
        this.findings = findings;
        this.users = users;
        this.findingMapper = findingMapper;
        this.nmap = nmap;
        this.riskAnalysis = riskAnalysis;
    }

    @PreDestroy
    void shutdown() {
        workers.shutdownNow();
    }

    @Override
    public ScanResponse start(String rawTarget, Long userId) {
        String host = normalizeTarget(rawTarget);
        TargetType type = detectType(rawTarget, host);
        User user = userId == null ? null : users.findById(userId).orElse(null);

        Target target = findOrCreateTarget(host, type, user);

        Scan scan = new Scan();
        scan.setTarget(target);
        scan.setScanType(ScanType.NETWORK);
        scan.setScanProfile(SCAN_PROFILE);
        scan.setStatus(ScanStatus.QUEUED);
        scan.setCreatedBy(user);
        scans.save(scan);

        long scanId = scan.getId();
        workers.submit(() -> runScan(scanId, host));
        log.info("Queued scan {} for {}", scanId, host);
        return toSummary(scan, 0, 0);
    }

    @Override
    public ScanResponse get(long scanId) {
        Scan scan = scans.findWithTargetById(scanId)
                .orElseThrow(() -> ResourceNotFoundException.of("Scan " + scanId));

        List<ScanResponse.AssetView> assetViews = new ArrayList<>();
        List<ScanResponse.PortView> portViews = new ArrayList<>();
        for (Asset asset : assets.findByScanIdOrderByIdAsc(scanId)) {
            assetViews.add(new ScanResponse.AssetView(asset.getId(), asset.getIpAddress(),
                    asset.getHostname(), asset.getHostStatus()));
            for (Port port : ports.findByAssetIdOrderByIdAsc(asset.getId())) {
                portViews.add(new ScanResponse.PortView(port.getPortNumber(), port.getProtocol(),
                        port.getState(), port.getServiceName(), port.getProduct(), port.getVersion()));
            }
        }
        List<FindingSummary> findingViews = findings.findByScanIdOrderByIdAsc(scanId).stream()
                .map(findingMapper::toSummary).toList();
        return toSummary(scan, portViews.size(), findingViews.size(), assetViews, portViews, findingViews);
    }

    @Override
    public List<ScanResponse> recent(int limit) {
        int capped = Math.max(1, Math.min(limit, 100));
        List<ScanResponse> result = new ArrayList<>();
        for (Scan scan : scans.findTop20ByOrderByIdDesc()) {
            if (result.size() >= capped) break;
            result.add(toSummary(scan,
                    (int) ports.countByAssetScanId(scan.getId()),
                    (int) findings.countByScanId(scan.getId())));
        }
        return result;
    }

    // ---- background execution -------------------------------------------------

    private void runScan(long scanId, String host) {
        try {
            Scan scan = scans.findById(scanId).orElseThrow();
            scan.setStatus(ScanStatus.RUNNING);
            scan.setStartedAt(Instant.now());
            scans.save(scan);

            NmapResult result = nmap.scan(host);
            persistResults(scanId, host, result);

            // Weighted Risk Scoring fills risk_score / risk_category; a scoring failure
            // must not mark an otherwise successful scan as failed.
            try {
                riskAnalysis.calculateAndSave(scanId);
            } catch (Exception e) {
                log.warn("Risk scoring failed for scan {}: {}", scanId, e.getMessage());
            }

            Scan done = scans.findById(scanId).orElseThrow();
            done.setStatus(ScanStatus.COMPLETED);
            done.setCompletedAt(Instant.now());
            scans.save(done);
            log.info("Scan {} completed with {} open ports", scanId, result.openPorts().size());
        } catch (Exception e) {
            log.warn("Scan {} failed: {}", scanId, e.getMessage());
            scans.findById(scanId).ifPresent(scan -> {
                scan.setStatus(ScanStatus.FAILED);
                scan.setErrorMessage(truncate(e.getMessage() == null ? "Unknown error" : e.getMessage(), 2000));
                scan.setCompletedAt(Instant.now());
                scans.save(scan);
            });
        }
    }

    private void persistResults(long scanId, String host, NmapResult result) {
        Scan scan = scans.findById(scanId).orElseThrow();

        Asset asset = new Asset();
        asset.setScan(scan);
        asset.setIpAddress(result.ipAddress() == null || result.ipAddress().isBlank() ? host : result.ipAddress());
        asset.setHostname(result.hostname());
        asset.setHostStatus(result.hostStatus());
        assets.save(asset);

        for (NmapResult.Port scanned : result.openPorts()) {
            Port port = new Port();
            port.setAsset(asset);
            port.setPortNumber(scanned.portNumber());
            port.setProtocol(scanned.protocol());
            port.setState(scanned.state());
            port.setServiceName(scanned.serviceName());
            port.setProduct(scanned.product());
            port.setVersion(scanned.version());
            ports.save(port);

            findings.save(buildFinding(scan, asset, port, host, scanned));
        }
    }

    private Finding buildFinding(Scan scan, Asset asset, Port port, String host, NmapResult.Port scanned) {
        Finding finding = new Finding();
        finding.setScan(scan);
        finding.setAsset(asset);
        finding.setPort(port);
        finding.setSource(FindingSource.NMAP);
        finding.setConfidence(Confidence.HIGH);
        finding.setAffectedPort(scanned.portNumber());
        finding.setEvidence(evidence(host, scanned));

        RiskRule rule = RISK_RULES.get(scanned.portNumber());
        if (rule != null) {
            finding.setSeverity(rule.severity());
            finding.setTitle(rule.title());
            finding.setDescription(rule.description());
            finding.setRemediation(rule.remediation());
        } else {
            String service = scanned.serviceName() == null ? "" : " (" + scanned.serviceName() + ")";
            finding.setSeverity(Severity.INFO);
            finding.setTitle("Open port " + scanned.portNumber() + "/" + scanned.protocol() + service);
            finding.setDescription("nmap reported " + scanned.protocol() + "/" + scanned.portNumber()
                    + (scanned.serviceName() == null ? "" : " (" + scanned.serviceName() + ")")
                    + " as open while scanning the 100 most common TCP ports.");
        }
        return finding;
    }

    private static String evidence(String host, NmapResult.Port port) {
        StringBuilder sb = new StringBuilder();
        sb.append("nmap -sT -Pn -T4 -sV --open --top-ports 100\n");
        sb.append("host: ").append(host).append('\n');
        sb.append("port: ").append(port.portNumber()).append('/').append(port.protocol()).append('\n');
        sb.append("state: ").append(port.state()).append('\n');
        if (port.serviceName() != null) sb.append("service: ").append(port.serviceName()).append('\n');
        if (port.product() != null) sb.append("product: ").append(port.product()).append('\n');
        if (port.version() != null) sb.append("version: ").append(port.version());
        return sb.toString();
    }

    // ---- target handling ------------------------------------------------------

    private Target findOrCreateTarget(String host, TargetType type, User user) {
        Target existing = targets.findByName(host).orElse(null);
        if (existing != null) return existing;

        Target target = new Target();
        target.setName(host);
        target.setTargetType(type);
        if (type == TargetType.HOST) {
            target.setIpAddress(host);
        } else {
            target.setDomain(host);
        }
        target.setDescription("Created automatically when a scan was requested.");
        // Dev mode: requesting a scan is itself the authorisation (Phase 2 adds a real approval flow).
        target.setAuthorizationStatus(AuthorizationStatus.AUTHORIZED);
        target.setAuthorizedAt(Instant.now());
        target.setCreatedBy(user);
        target.setAuthorizedBy(user);
        return targets.save(target);
    }

    /**
     * Strips scheme, path, query and port from what the user typed and validates the host.
     * The result only ever contains letters, digits, dot and hyphen — and never starts with
     * a hyphen — so it cannot be mistaken for an nmap option.
     */
    private static String normalizeTarget(String rawTarget) {
        if (rawTarget == null || rawTarget.isBlank()) {
            throw new BadRequestException("Enter a URL, hostname or IP address to scan.");
        }
        String host = rawTarget.trim().toLowerCase(Locale.ROOT);
        int scheme = host.indexOf("://");
        if (scheme >= 0) host = host.substring(scheme + 3);
        int path = indexOfAny(host, '/', '?', '#');
        if (path >= 0) host = host.substring(0, path);
        int colon = host.indexOf(':');
        if (colon >= 0) host = host.substring(0, colon);
        while (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        host = host.strip();

        if (host.isEmpty()) {
            throw new BadRequestException("Enter a URL, hostname or IP address to scan.");
        }
        if (host.length() > MAX_HOST_LENGTH) {
            throw new BadRequestException("The target is too long (maximum " + MAX_HOST_LENGTH + " characters).");
        }
        if (!HOST_PATTERN.matcher(host).matches()) {
            throw new BadRequestException("That does not look like a valid URL, hostname or IPv4 address.");
        }
        if (IPV4_PATTERN.matcher(host).matches()) {
            for (String octet : host.split("\\.")) {
                if (Integer.parseInt(octet) > 255) {
                    throw new BadRequestException("That IPv4 address is not valid: " + host);
                }
            }
        }
        return host;
    }

    private static TargetType detectType(String rawTarget, String host) {
        String lower = rawTarget.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) return TargetType.WEB_APP;
        if (IPV4_PATTERN.matcher(host).matches()) return TargetType.HOST;
        return TargetType.DOMAIN;
    }

    private static int indexOfAny(String value, char... candidates) {
        for (int i = 0; i < value.length(); i++) {
            for (char c : candidates) {
                if (value.charAt(i) == c) return i;
            }
        }
        return -1;
    }

    // ---- response building ----------------------------------------------------

    private ScanResponse toSummary(Scan scan, int portCount, int findingCount) {
        return toSummary(scan, portCount, findingCount, List.of(), List.of(), List.of());
    }

    private ScanResponse toSummary(Scan scan, int portCount, int findingCount,
                                   List<ScanResponse.AssetView> assets,
                                   List<ScanResponse.PortView> ports,
                                   List<FindingSummary> findings) {
        Target target = scan.getTarget();
        return new ScanResponse(
                scan.getId(),
                target.getName(),
                target.getTargetType().name(),
                scan.getScanType().name(),
                scan.getStatus().name(),
                scan.getScanProfile(),
                scan.getErrorMessage(),
                scan.getCreatedAt(),
                scan.getStartedAt(),
                scan.getCompletedAt(),
                portCount,
                findingCount,
                assets,
                ports,
                findings);
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
