package com.lazydev.remotedesktop.model;

import java.util.Date;

public record RemoteDesktopAutoSetupJobDto(
    String jobId,
    Long pcId,
    RemoteDesktopAutoSetupJobStatus status,
    String message,
    String commandResult,
    RemoteDesktopProtocol protocol,
    RemoteDesktopSettingsDto settings,
    Date createdAt,
    Date startedAt,
    Date finishedAt) {
}
