package com.lazydev.program.repository;

import com.lazydev.program.model.Program;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProgramRepository extends JpaRepository<Program, Long> {
  List<Program> findByPcId(Long pcId);

  @Query("select program from Program program where program.pc.pcGroup.id = :pcGroupId")
  List<Program> findByPcPcGroup_Id(@Param("pcGroupId") Long pcGroupId);

  void deleteByPcId(Long pcId);
}
