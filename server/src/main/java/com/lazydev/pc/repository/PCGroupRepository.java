package com.lazydev.pc.repository;

import com.lazydev.pc.model.PCGroup;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PCGroupRepository extends JpaRepository<PCGroup, Long> {
  @Query(value = "SELECT * FROM pcgroups WHERE name = :name", nativeQuery = true)
  public Optional<PCGroup> findPCGroupByName(@Param("name") String name);

  Optional<PCGroup> findByNameIgnoreCase(String name);
}
