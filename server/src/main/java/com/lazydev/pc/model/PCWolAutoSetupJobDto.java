package com.lazydev.pc.model;

import java.util.Date;

public record PCWolAutoSetupJobDto(
    String jobId,
    Long pcId,
    PCWolAutoSetupJobStatus status,
    String message,
    String commandResult,
    String broadcastIp,
    Integer wolPort,
    Date createdAt,
    Date startedAt,
    Date finishedAt) {
}
