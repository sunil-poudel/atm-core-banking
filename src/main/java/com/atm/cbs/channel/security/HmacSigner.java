package com.atm.cbs.channel.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class HmacSigner {

    private static final String HMAC_SHA256 = "HmacSHA256";

    public String computeBodyHash(byte[] body) {
        if (body == null || body.length == 0) {
            body = new byte[0];
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(body);
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute SHA-256 hash", e);
        }
    }

    public String createStringToSign(String httpVerb, String uri, String timestamp, String bodyHash) {
        return httpVerb.toUpperCase() + "\n" + uri + "\n" + timestamp + "\n" + bodyHash;
    }

    public String sign(String secretKey, String stringToSign) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] rawHmac = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(rawHmac);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to calculate HMAC-SHA256", e);
        }
    }

    public boolean verifySignature(
            String secretKey, String httpVerb, String uri, String timestamp, byte[] body, String expectedSignature) {
        if (secretKey == null || expectedSignature == null) {
            return false;
        }
        String bodyHash = computeBodyHash(body);
        String stringToSign = createStringToSign(httpVerb, uri, timestamp, bodyHash);
        String calculated = sign(secretKey, stringToSign);

        return MessageDigest.isEqual(
                calculated.getBytes(StandardCharsets.UTF_8), expectedSignature.getBytes(StandardCharsets.UTF_8));
    }
}
