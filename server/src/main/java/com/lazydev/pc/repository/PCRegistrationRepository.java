package com.lazydev.pc.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegistration;

public interface PCRegistrationRepository extends JpaRepository<PCRegistration, Long> {
  @Query(value = "SELECT \"pcs\".* FROM \"pc_registrations\" WHERE \"DATE_TIME\" >= :dateFrom and \"DATE_TIME\" <= :dateTo JOIN \"pcs\" and ALIVE = true ON \"pcs\".ID = \"pc_registrations\".\"PC_ID\" ", nativeQuery = true)
  public List<PC> findPCsByAliveDate(@Param("dateFrom") Date dateFrom, @Param("dateTo") Date dateTo);
}
