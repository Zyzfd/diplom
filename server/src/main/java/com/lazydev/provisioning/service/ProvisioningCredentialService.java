package com.lazydev.provisioning.service;

import com.lazydev.pc.repository.PCRepository;
import com.lazydev.provisioning.model.ProvisioningCredential;
import com.lazydev.provisioning.model.ProvisioningCredentialCreateDto;
import com.lazydev.provisioning.model.ProvisioningCredentialDto;
import com.lazydev.provisioning.model.ProvisioningJob;
import com.lazydev.provisioning.model.ProvisioningJobStatus;
import com.lazydev.provisioning.repository.ProvisioningCredentialNotFoundException;
import com.lazydev.provisioning.repository.ProvisioningCredentialRepository;
import com.lazydev.provisioning.repository.ProvisioningJobRepository;
import com.lazydev.util.validation.ValidatorUtil;
import jakarta.transaction.Transactional;
import java.util.Date;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Log4j2
public class ProvisioningCredentialService {
  private final ProvisioningCredentialRepository credentialRepository;
  private final ProvisioningJobRepository provisioningJobRepository;
  private final PCRepository pcRepository;
  private final SecretCryptoService secretCryptoService;
  private final EnrollmentTokenService enrollmentTokenService;
  private final ValidatorUtil validatorUtil;

  @Transactional
  public List<ProvisioningCredentialDto> findAll() {
    return credentialRepository.findAll().stream()
        .map(this::toDto)
        .toList();
  }

  @Transactional
  public ProvisioningCredentialDto create(ProvisioningCredentialCreateDto request) {
    credentialRepository.findByNameIgnoreCase(request.getName().trim())
        .ifPresent(c -> {
          throw new ProvisioningException("Provisioning credential name already exists: "
              + request.getName().trim());
        });

    Date now = new Date();
    ProvisioningCredential credential = new ProvisioningCredential(
        request.getName().trim(),
        request.getUsername().trim(),
        com.lazydev.provisioning.model.ProvisioningCredentialAuthType.SSH_PASSWORD,
        secretCryptoService.encrypt(request.getSecret()),
        true,
        now);
    credential.setUpdatedAt(now);

    validatorUtil.validate(credential);
    ProvisioningCredential saved = credentialRepository.save(credential);
    log.info("Provisioning credential created: id={}, name={}, username={}, authType={}",
        saved.getId(), saved.getName(), saved.getUsername(), saved.getAuthType());
    return toDto(saved);
  }

  @Transactional
  public void delete(Long id) {
    delete(id, false);
  }

  @Transactional
  public void delete(Long id, boolean deleteJobs) {
    ProvisioningCredential credential = findEntityById(id);
    long jobsCount = provisioningJobRepository.countByCredentialId(id);
    long remoteDesktopUsageCount =
        pcRepository.countByRemoteDesktopVncCredentialIdOrRemoteDesktopRdpCredentialIdOrRemoteDesktopSshCredentialId(
            id, id, id);
    if (jobsCount > 0 && !deleteJobs) {
      throw new ProvisioningException(
          "Cannot delete provisioning credential because it is used by existing jobs: "
              + credential.getName() + ". Pass deleteJobs=true to delete related jobs.");
    }
    if (remoteDesktopUsageCount > 0) {
      throw new ProvisioningException(
          "Cannot delete provisioning credential because it is used in remote desktop profiles: "
              + credential.getName());
    }

    if (jobsCount > 0) {
      List<ProvisioningJob> jobs = provisioningJobRepository.findByCredentialIdOrderByCreatedAtDesc(id);
      boolean hasActiveJobs = jobs.stream()
          .anyMatch(job -> job.getStatus() == ProvisioningJobStatus.PENDING
              || job.getStatus() == ProvisioningJobStatus.RUNNING);
      if (hasActiveJobs) {
        throw new ProvisioningException(
            "Cannot delete provisioning credential because it has active provisioning jobs: "
                + credential.getName());
      }

      List<Long> jobIds = jobs.stream()
          .map(ProvisioningJob::getId)
          .toList();
      enrollmentTokenService.deleteByProvisioningJobIds(jobIds);
      provisioningJobRepository.deleteAll(jobs);
      provisioningJobRepository.flush();
    }

    credentialRepository.delete(credential);
    credentialRepository.flush();
    log.info("Provisioning credential deleted: id={}, name={}, deletedJobs={}",
        credential.getId(), credential.getName(), jobsCount);
  }

  @Transactional
  public ProvisioningCredential findEntityById(Long id) {
    return credentialRepository.findById(id)
        .orElseThrow(() -> new ProvisioningCredentialNotFoundException(id));
  }

  public String decryptSecret(ProvisioningCredential credential) {
    if (!StringUtils.hasText(credential.getEncryptedSecret())) {
      throw new ProvisioningException("Provisioning credential secret is empty");
    }
    return secretCryptoService.decrypt(credential.getEncryptedSecret());
  }

  private ProvisioningCredentialDto toDto(ProvisioningCredential credential) {
    return new ProvisioningCredentialDto(
        credential.getId(),
        credential.getName(),
        credential.getUsername(),
        credential.getAuthType(),
        credential.getCreatedAt(),
        credential.getUpdatedAt());
  }
}
