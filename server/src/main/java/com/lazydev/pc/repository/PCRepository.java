package com.lazydev.pc.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lazydev.pc.model.PC;

public interface PCRepository extends JpaRepository<PC, Long> {
  public Optional<PC> findOneByMacIgnoreCase(String mac);

  @Query(value = "SELECT * FROM \"pcs\" WHERE AVALIBLE = true ORDER BY NAME", nativeQuery = true)
  public List<PC> findAvaliblePCs();

  @Query(value = "SELECT * FROM \"pcs\" WHERE \"REGISTRATION_DATE\" >= :dateFrom AND \"REGISTRATION_DATE\" <= :dateTo ORDER BY NAME", nativeQuery = true)
  public List<PC> findPCByRegisterDate(@Param("dateFrom") Date dateFrom, @Param("dateTo") Date dateTo);
}
