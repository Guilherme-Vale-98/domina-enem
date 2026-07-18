package com.gui.backend_enem.repository;

import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Competencia;
import com.gui.backend_enem.domain.Habilidade;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HabilidadeRepository extends JpaRepository<Habilidade, Long> {
  Optional<Habilidade> findByAreaAndNumber(Area area, short number);

  java.util.List<Habilidade> findByCompetenciaOrderByNumber(Competencia competencia);
}
