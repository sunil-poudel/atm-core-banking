package com.atm.cbs.channel.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ChannelSecurityFilterTest {

    private ChannelKeyProvider keyProvider;
    private HmacSigner hmacSigner;
    private ChannelAuthFilter filter;

    private static final String CHANNEL_ID = "SWITCH-01";
    private static final String SECRET_KEY = "test-secret-key-32bytes-long-key!";

    @BeforeEach
    void setUp() {
        keyProvider = new ChannelKeyProvider();
        keyProvider.registerKey(CHANNEL_ID, SECRET_KEY);
        hmacSigner = new HmacSigner();
        filter = new ChannelAuthFilter(keyProvider, hmacSigner);
    }

    @Test
    @DisplayName("Valid HMAC-SHA256 signature and fresh timestamp passes authentication filter")
    void testValidSignaturePassesFilter() throws ServletException, IOException {
        String body = "{\"terminalId\":\"ATM-01\",\"accountNumber\":\"001-SAV-101\",\"amount\":10000}";
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String uri = "/api/v1/channel/debit";

        String bodyHash = hmacSigner.computeBodyHash(bodyBytes);
        String stringToSign = hmacSigner.createStringToSign("POST", uri, timestamp, bodyHash);
        String signature = hmacSigner.sign(SECRET_KEY, stringToSign);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        request.addHeader("X-Channel-Id", CHANNEL_ID);
        request.addHeader("X-Channel-Timestamp", timestamp);
        request.addHeader("X-Channel-Signature", signature);
        request.setContent(bodyBytes);

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        verify(chain).doFilter(any(), eq(response));
    }

    @Test
    @DisplayName("Missing authentication headers returns HTTP 401 Unauthorized")
    void testMissingHeadersRejected() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/channel/debit");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("Missing required channel authentication headers");
        verifyNoInteractions(chain);
    }

    @Test
    @DisplayName("Expired timestamp (> 300 seconds skew) returns HTTP 401 Unauthorized")
    void testExpiredTimestampRejected() throws ServletException, IOException {
        long oldTimestamp = Instant.now().minusSeconds(350).getEpochSecond();
        String uri = "/api/v1/channel/debit";

        MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        request.addHeader("X-Channel-Id", CHANNEL_ID);
        request.addHeader("X-Channel-Timestamp", String.valueOf(oldTimestamp));
        request.addHeader("X-Channel-Signature", "any-sig");
        request.setContent("{}".getBytes(StandardCharsets.UTF_8));

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("replay detected");
        verifyNoInteractions(chain);
    }

    @Test
    @DisplayName("Tampered body or invalid HMAC signature returns HTTP 401 Unauthorized")
    void testInvalidSignatureRejected() throws ServletException, IOException {
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String uri = "/api/v1/channel/debit";

        MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        request.addHeader("X-Channel-Id", CHANNEL_ID);
        request.addHeader("X-Channel-Timestamp", timestamp);
        request.addHeader("X-Channel-Signature", "invalid-base64-signature=");
        request.setContent("{\"amount\":1000}".getBytes(StandardCharsets.UTF_8));

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("Invalid cryptographic HMAC signature");
        verifyNoInteractions(chain);
    }
}
