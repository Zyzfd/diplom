package com.lazydev.pc.model;

public record WakeOnLanRelayRequest(
    String macAddress,
    String preferredAddress,
    Integer preferredPort,
    String fallbackIp) {
}
