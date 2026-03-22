package com.lazydev.wolrelay.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record WakeOnLanRelayRequest(
    @NotBlank String macAddress,
    String preferredAddress,
    @Positive Integer preferredPort,
    String fallbackIp) {
}
