package com.example.Scanner.algorithm.risk;

/**
 * Rule-based network exposure score (0-100) from an IP address literal. No DNS lookups are made.
 *
 * <ul>
 *   <li>100: public address, reachable from the internet</li>
 *   <li>60: private network (10/8, 172.16/12, 192.168/16, 100.64/10 carrier NAT, IPv6 fc00::/7)</li>
 *   <li>20: loopback or link-local (127/8, 169.254/16, ::1, fe80::/10), reachable only locally</li>
 *   <li>null: not an IP address, so exposure is unknown (its weight is then redistributed)</li>
 * </ul>
 */
public final class ExposureRule {

    public static final double PUBLIC = 100;
    public static final double PRIVATE = 60;
    public static final double LOCAL = 20;

    private ExposureRule() {
    }

    public static Double score(String ip) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        String s = ip.trim().toLowerCase();
        if (s.contains(":")) {
            return ipv6(s);
        }
        int[] o = parseIpv4(s);
        if (o == null) {
            return null;
        }
        if (o[0] == 127 || (o[0] == 169 && o[1] == 254)) {
            return LOCAL;
        }
        if (o[0] == 10 || (o[0] == 172 && o[1] >= 16 && o[1] <= 31) || (o[0] == 192 && o[1] == 168)
                || (o[0] == 100 && o[1] >= 64 && o[1] <= 127)) {
            return PRIVATE;
        }
        return PUBLIC;
    }

    private static Double ipv6(String s) {
        if (!s.matches("[0-9a-f:.]+")) {
            return null;
        }
        if (s.equals("::1") || s.startsWith("fe8") || s.startsWith("fe9") || s.startsWith("fea") || s.startsWith("feb")) {
            return LOCAL;
        }
        if (s.startsWith("fc") || s.startsWith("fd")) {
            return PRIVATE;
        }
        return PUBLIC;
    }

    private static int[] parseIpv4(String s) {
        String[] parts = s.split("\\.", -1);
        if (parts.length != 4) {
            return null;
        }
        int[] o = new int[4];
        for (int i = 0; i < 4; i++) {
            if (!parts[i].matches("\\d{1,3}")) {
                return null;
            }
            o[i] = Integer.parseInt(parts[i]);
            if (o[i] > 255) {
                return null;
            }
        }
        return o;
    }
}
