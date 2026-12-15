package com.atm.cbs.identity.service;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.time.Instant;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Base32;
import org.springframework.stereotype.Service;

@Service
public class TotpService {

    private static final int TIME_STEP_SECONDS = 30;
    private static final int CODE_DIGITS = 6;
    private static final String HMAC_ALGO = "HmacSHA1";

    private final Base32 base32 = new Base32();
    private final SecureRandom secureRandom = new SecureRandom();

    public String generateSecret() {
        byte[] buffer = new byte[20];
        secureRandom.nextBytes(buffer);
        return base32.encodeToString(buffer);
    }

    public boolean verifyCode(String secret, String inputCode, Instant now) {
        if (secret == null || inputCode == null || inputCode.length() != CODE_DIGITS) {
            return false;
        }

        byte[] keyBytes = base32.decode(secret);
        long currentWindow = now.getEpochSecond() / TIME_STEP_SECONDS;

        // Allow skew of -1, 0, +1 windows
        for (int i = -1; i <= 1; i++) {
            long window = currentWindow + i;
            String calculatedCode = calculateCode(keyBytes, window);
            if (calculatedCode.equals(inputCode)) {
                return true;
            }
        }
        return false;
    }

    public String generateCode(String secret, Instant now) {
        byte[] keyBytes = base32.decode(secret);
        long currentWindow = now.getEpochSecond() / TIME_STEP_SECONDS;
        return calculateCode(keyBytes, currentWindow);
    }

    private String calculateCode(byte[] key, long window) {
        byte[] data = ByteBuffer.allocate(8).putLong(window).array();
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(key, HMAC_ALGO));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);

            int otp = binary % 1_000_000;
            return String.format("%06d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to calculate TOTP HMAC", e);
        }
    }
}
