package com.gui.backend_enem.ingest;

import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Competencia;
import com.gui.backend_enem.domain.Habilidade;
import com.gui.backend_enem.repository.AreaRepository;
import com.gui.backend_enem.repository.CompetenciaRepository;
import com.gui.backend_enem.repository.HabilidadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatrizService {

  private final AreaRepository areas;
  private final CompetenciaRepository competencias;
  private final HabilidadeRepository habilidades;

  public MatrizService(AreaRepository areas, CompetenciaRepository competencias,
      HabilidadeRepository habilidades) {
    this.areas = areas;
    this.competencias = competencias;
    this.habilidades = habilidades;
  }

  @Transactional
  public int ingest(MatrizFile file) {
    int count = 0;
    for (MatrizFile.MatrizArea a : file.areas()) {
      Area area = areas.findByValue(a.value())
          .orElseGet(() -> areas.save(new Area(a.value(), a.label())));
      area.setLabel(a.label());
      areas.save(area);

      for (MatrizFile.MatrizCompetencia c : a.competencias()) {
        short cNumber = (short) c.number();
        Competencia competencia = competencias.findByAreaAndNumber(area, cNumber)
            .orElseGet(() -> new Competencia(area, cNumber, c.description()));
        competencia.setDescription(c.description());
        competencias.save(competencia);

        for (MatrizFile.MatrizHabilidade h : c.habilidades()) {
          short hNumber = (short) h.number();
          Habilidade habilidade = habilidades.findByAreaAndNumber(area, hNumber)
              .orElseGet(() -> new Habilidade(area, competencia, hNumber, h.description()));
          habilidade.setCompetencia(competencia);
          habilidade.setDescription(h.description());
          habilidades.save(habilidade);
          count++;
        }
      }
    }
    return count;
  }
}
