package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.repository.AreaRepository;
import com.gui.backend_enem.repository.CompetenciaRepository;
import com.gui.backend_enem.repository.HabilidadeRepository;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, MatrizService.class, MatrizStore.class})
class MatrizServiceTest {

  @Autowired MatrizService matriz;
  @Autowired MatrizStore store;
  @Autowired AreaRepository areas;
  @Autowired CompetenciaRepository competencias;
  @Autowired HabilidadeRepository habilidades;

  private MatrizFile fixture() {
    return store.read(Path.of("src/test/resources/fixtures/matriz-mini.json"));
  }

  @Test
  void ingestsAreasCompetenciasAndHabilidades() {
    int count = matriz.ingest(fixture());

    assertThat(count).isEqualTo(3);
    assertThat(areas.count()).isEqualTo(2);
    assertThat(competencias.count()).isEqualTo(2);
    assertThat(habilidades.count()).isEqualTo(3);

    Area lc = areas.findByValue("linguagens").orElseThrow();
    assertThat(lc.getLabel()).isEqualTo("Linguagens, Códigos e suas Tecnologias");
    assertThat(habilidades.findByAreaAndNumber(lc, (short) 1)).isPresent();
  }

  @Test
  void linguagensH1AndMatematicaH1AreDistinctRows() {
    matriz.ingest(fixture());

    Area lc = areas.findByValue("linguagens").orElseThrow();
    Area mt = areas.findByValue("matematica").orElseThrow();

    var lcH1 = habilidades.findByAreaAndNumber(lc, (short) 1).orElseThrow();
    var mtH1 = habilidades.findByAreaAndNumber(mt, (short) 1).orElseThrow();

    assertThat(lcH1.getId()).isNotEqualTo(mtH1.getId());
    assertThat(lcH1.getDescription()).isNotEqualTo(mtH1.getDescription());
  }

  @Test
  void reingestingIsIdempotentAndUpdatesLabels() {
    matriz.ingest(fixture());
    matriz.ingest(fixture());

    assertThat(areas.count()).isEqualTo(2);
    assertThat(competencias.count()).isEqualTo(2);
    assertThat(habilidades.count()).isEqualTo(3);
  }

  @Test
  void ingestUpgradesAnAreaLabelSeededByQuestionIngest() {
    areas.save(new Area("linguagens", "linguagens"));

    matriz.ingest(fixture());

    Area lc = areas.findByValue("linguagens").orElseThrow();
    assertThat(lc.getLabel()).isEqualTo("Linguagens, Códigos e suas Tecnologias");
    assertThat(areas.count()).isEqualTo(2);
  }
}
