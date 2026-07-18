package com.gui.backend_enem.repository;

import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Competencia;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetenciaRepository extends JpaRepository<Competencia, Long> {
  Optional<Competencia> findByAreaAndNumber(Area area, short number);

  java.util.List<Competencia> findByAreaOrderByNumber(Area area);
}
