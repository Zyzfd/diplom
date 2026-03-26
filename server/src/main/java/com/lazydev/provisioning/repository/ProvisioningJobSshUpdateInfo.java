package com.lazydev.provisioning.repository;

import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.model.ProvisioningTargetOs;

public record ProvisioningJobSshUpdateInfo(
    Long id,
    String targetHost,
    Integer targetPort,
    ProvisioningTargetOs targetOs,
    ProvisioningJobStatus status,
    String pcName,
    Integer machinePort,
    String serviceName,
    String clientInstallPath,
    String configPath,
    Boolean useSudo,
    Long credentialId) {
}
