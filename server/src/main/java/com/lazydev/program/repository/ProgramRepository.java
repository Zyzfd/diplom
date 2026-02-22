package com.lazydev.program.repository;

import com.lazydev.program.model.Program;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProgramRepository extends JpaRepository<Program, Long> {
  List<Program> findByPcId(Long pcId);

  List<Program> findByPcPcGroupId(Long pcGroupId);

  void deleteByPcId(Long pcId);
}
