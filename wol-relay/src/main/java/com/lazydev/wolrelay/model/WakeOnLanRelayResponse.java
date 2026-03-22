package com.lazydev.wolrelay.model;

import java.util.List;

public record WakeOnLanRelayResponse(
    int sentPackets,
    List<String> targets) {
}
