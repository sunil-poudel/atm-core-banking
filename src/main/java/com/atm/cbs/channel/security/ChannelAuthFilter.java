package com.atm.cbs.channel.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class ChannelAuthFilter extends OncePerRequestFilter {

    private static final String CHANNEL_PATH_PREFIX = "/api/v1/channel";
    private static final long MAX_ALLOWED_SKEW_SECONDS = 300L; // 5 minutes

    private final ChannelKeyProvider keyProvider;
    private final HmacSigner hmacSigner;

    public ChannelAuthFilter(ChannelKeyProvider keyProvider, HmacSigner hmacSigner) {
        this.keyProvider = keyProvider;
        this.hmacSigner = hmacSigner;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith(CHANNEL_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String channelId = request.getHeader("X-Channel-Id");
        String timestampHeader = request.getHeader("X-Channel-Timestamp");
        String signatureHeader = request.getHeader("X-Channel-Signature");

        if (channelId == null || timestampHeader == null || signatureHeader == null) {
            sendError(
                    response,
                    "Missing required channel authentication headers (X-Channel-Id, X-Channel-Timestamp, X-Channel-Signature)");
            return;
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(timestampHeader);
        } catch (NumberFormatException e) {
            sendError(response, "Invalid X-Channel-Timestamp header format: must be epoch seconds");
            return;
        }

        long currentEpoch = Instant.now().getEpochSecond();
        if (Math.abs(currentEpoch - timestamp) > MAX_ALLOWED_SKEW_SECONDS) {
            sendError(
                    response,
                    "Request expired or replay detected: timestamp skewed by more than " + MAX_ALLOWED_SKEW_SECONDS
                            + " seconds");
            return;
        }

        Optional<String> secretKeyOpt = keyProvider.getKeyForChannel(channelId);
        if (secretKeyOpt.isEmpty()) {
            sendError(response, "Unauthorized channel: unknown X-Channel-Id: " + channelId);
            return;
        }

        byte[] bodyBytes = request.getInputStream().readAllBytes();
        CachedBodyHttpServletRequest wrappedRequest = new CachedBodyHttpServletRequest(request, bodyBytes);

        boolean valid = hmacSigner.verifySignature(
                secretKeyOpt.get(),
                request.getMethod(),
                request.getRequestURI(),
                timestampHeader,
                bodyBytes,
                signatureHeader);

        if (!valid) {
            sendError(response, "Invalid cryptographic HMAC signature for channel " + channelId);
            return;
        }

        filterChain.doFilter(wrappedRequest, response);
    }

    private void sendError(HttpServletResponse response, String detail) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        String json = String.format(
                "{\"type\":\"urn:cbs:error:channel-auth-failed\",\"title\":\"Channel Authentication Failed\",\"status\":401,\"detail\":\"%s\"}",
                detail.replace("\"", "\\\""));
        response.getWriter().write(json);
    }
}
