package com.lazydev.pc.model;

import java.util.List;

public record WakeOnLanRelayResponse(
    Integer sentPackets,
    List<String> targets) {
}
