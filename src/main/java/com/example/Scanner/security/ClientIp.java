package com.example.Scanner.security;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIp {
    private ClientIp() {
    }

    /**
     * Uses the socket address only. X-Forwarded-For is deliberately ignored because it is
     * client-controlled; behind a trusted proxy, configure server.forward-headers-strategy instead.
     */
    public static String of(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
