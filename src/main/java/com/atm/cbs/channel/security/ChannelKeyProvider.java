package com.atm.cbs.channel.security;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class ChannelKeyProvider {

    private final Map<String, String> keys = new ConcurrentHashMap<>();

    public ChannelKeyProvider() {
        // Default pre-shared keys for simulated switches / ATM networks
        keys.put("SWITCH-01", "switch-01-pre-shared-hmac-key-32bytes-secret!");
        keys.put("ATM-NETWORK", "atm-network-hmac-secret-key-1234567890!");
        keys.put("POS-GATEWAY", "pos-gateway-secret-key-secure-channel-01!");
    }

    public Optional<String> getKeyForChannel(String channelId) {
        if (channelId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(keys.get(channelId));
    }

    public void registerKey(String channelId, String secretKey) {
        keys.put(channelId, secretKey);
    }
}
