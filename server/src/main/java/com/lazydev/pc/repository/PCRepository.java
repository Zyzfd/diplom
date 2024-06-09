package com.lazydev.pc.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.lazydev.pc.model.PC;

public interface PCRepository extends JpaRepository<PC, Long> {
  public Optional<PC> findOneByMacIgnoreCase(String mac);

  @Query(value = "SELECT * FROM \"pcs\" where AVALIBLE = true ORDER By NAME", nativeQuery = true)
  public List<PC> findAvaliblePCs();
}
