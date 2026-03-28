package com.lazydev.pc.repository;

import com.lazydev.pc.model.PC;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PCRepository extends JpaRepository<PC, Long> {
  public Optional<PC> findOneByMacIgnoreCase(String mac);

  public List<PC> findByPcGroup_IdOrderByName(Long pcGroupId);

  @Query(value = "SELECT * FROM pcs WHERE alive = true ORDER BY name", nativeQuery = true)
  public List<PC> findAvaliblePCs();

  @Query(value = "SELECT * FROM pcs WHERE registration_date >= :dateFrom AND registration_date <= :dateTo"
      + " ORDER BY name", nativeQuery = true)
  public List<PC> findPCsByRegisterDate(@Param("dateFrom") Date dateFrom,
      @Param("dateTo") Date dateTo);

  long countByRemoteDesktopVncCredentialIdOrRemoteDesktopRdpCredentialIdOrRemoteDesktopSshCredentialId(
      Long remoteDesktopVncCredentialId,
      Long remoteDesktopRdpCredentialId,
      Long remoteDesktopSshCredentialId);
}
