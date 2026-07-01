package com.gui.backend_enem.repository;

import com.gui.backend_enem.domain.Discipline;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisciplineRepository extends JpaRepository<Discipline, Long> {
  Optional<Discipline> findByValue(String value);
}
