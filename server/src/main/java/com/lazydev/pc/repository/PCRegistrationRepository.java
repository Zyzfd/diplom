package com.lazydev.pc.repository;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegistration;
import java.util.Date;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PCRegistrationRepository
        extends JpaRepository<PCRegistration, Long> {
    @Query(value = "SELECT pcs.* FROM pc_registrations JOIN pcs ON pcs.id = pc_registrations.pc WHERE"
            + " date_time >= :dateFrom AND date_time <= :dateTo AND pcs.alive = true ORDER BY"
            + " name", nativeQuery = true)
    public List<PC> findPCsByAliveDate(@Param("dateFrom") Date dateFrom,
            @Param("dateTo") Date dateTo);

    @Query(value = "SELECT * FROM pc_registrations WHERE date_time >= :dateFrom AND date_time <= :dateTo"
            + " ORDER BY id", nativeQuery = true)
    public List<PCRegistration> findPCRegistrationsByDate(
            @Param("dateFrom") Date dateFrom, @Param("dateTo") Date dateTo);

    public List<PCRegistration> findByPc(PC pc);

    @Query("""
        SELECT registration
        FROM PCRegistration registration
        WHERE registration.pc.pcGroup.id = :pcGroupId
          AND registration.dateTime >= :dateFrom
          AND registration.dateTime <= :dateTo
        ORDER BY registration.pc.id ASC, registration.dateTime ASC
        """)
    List<PCRegistration> findByPcGroupIdAndDateTimeBetweenOrderByPcIdAscDateTimeAsc(
            @Param("pcGroupId") Long pcGroupId,
            @Param("dateFrom") LocalDateTime dateFrom,
            @Param("dateTo") LocalDateTime dateTo);

    public void deleteByPcId(Long pcId);
}
