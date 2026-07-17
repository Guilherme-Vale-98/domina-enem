package com.gui.backend_enem.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Competencia;
import com.gui.backend_enem.domain.Habilidade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import jakarta.persistence.EntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class HabilidadeRepositoryTest {

  @Autowired AreaRepository areas;
  @Autowired CompetenciaRepository competencias;
  @Autowired HabilidadeRepository habilidades;
  @Autowired EntityManager em;

  @Test
  void sameNumberInDifferentAreasAreDistinctSkills() {
    Area lc = areas.save(new Area("linguagens", "Linguagens, Códigos e suas Tecnologias"));
    Area mt = areas.save(new Area("matematica", "Matemática e suas Tecnologias"));
    Competencia lcC1 = competencias.save(new Competencia(lc, (short) 1, "Aplicar as tecnologias da comunicação"));
    Competencia mtC1 = competencias.save(new Competencia(mt, (short) 1, "Construir significados para os números"));

    Habilidade lcH1 = habilidades.save(new Habilidade(lc, lcC1, (short) 1, "Identificar as diferentes linguagens"));
    Habilidade mtH1 = habilidades.save(new Habilidade(mt, mtC1, (short) 1, "Reconhecer significados dos números"));
    em.flush();

    assertThat(lcH1.getId()).isNotEqualTo(mtH1.getId());
    assertThat(habilidades.findByAreaAndNumber(lc, (short) 1)).contains(lcH1);
    assertThat(habilidades.findByAreaAndNumber(mt, (short) 1)).contains(mtH1);
  }

  @Test
  void habilidadeCannotClaimAnAreaItsCompetenciaDoesNotBelongTo() {
    Area lc = areas.save(new Area("linguagens", "Linguagens"));
    Area mt = areas.save(new Area("matematica", "Matemática"));
    Competencia lcC1 = competencias.save(new Competencia(lc, (short) 1, "uma competência de linguagens"));

    assertThatThrownBy(() -> {
      habilidades.save(new Habilidade(mt, lcC1, (short) 1, "matemática apontando para competência de linguagens"));
      em.flush();
    }).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class)
        .hasMessageContaining("fk_habilidade_competencia");
  }
}
