package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.DisciplineRepository;
import com.gui.backend_enem.repository.LanguageRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, QuestionMapper.class})
class QuestionMapperTest {

  @Autowired QuestionMapper mapper;
  @Autowired DisciplineRepository disciplines;
  @Autowired LanguageRepository languages;

  @Test
  void mapsScalarsChildrenAndFindsOrCreatesLookups() {
    EnemQuestion dto = new EnemQuestion("Questão 1", 1, "linguagens", "ingles", 2023,
        null, List.of("https://cdn/a.png", "https://cdn/b.png"), "C", "Intro",
        List.of(new EnemAlternative("A", "x", null, false),
                new EnemAlternative("C", "z", "https://cdn/c.png", true)));

    Question q = mapper.toEntity(dto, new Question());

    assertThat(q.getYear()).isEqualTo((short) 2023);
    assertThat(q.getQuestionIndex()).isEqualTo((short) 1);
    assertThat(q.getCorrectAlternative()).isEqualTo("C");
    assertThat(q.getContext()).isNull();
    assertThat(q.getPublicId()).isNotNull();
    assertThat(q.getDiscipline().getValue()).isEqualTo("linguagens");
    assertThat(q.getLanguage().getValue()).isEqualTo("ingles");
    assertThat(q.getAlternatives()).hasSize(2);
    assertThat(q.getFiles()).hasSize(2);
    assertThat(disciplines.findByValue("linguagens")).isPresent();
    assertThat(languages.findByValue("ingles")).isPresent();
  }

  @Test
  void reuseExistingLookupsAndReplacesChildrenOnRemap() {
    EnemQuestion first = new EnemQuestion("Q", 1, "matematica", null, 2023, null,
        List.of("u1"), "A", null, List.of(new EnemAlternative("A", "x", null, true)));
    Question q = mapper.toEntity(first, new Question());
    var firstPublicId = q.getPublicId();

    EnemQuestion second = new EnemQuestion("Q", 1, "matematica", null, 2023, null,
        List.of(), "B", null,
        List.of(new EnemAlternative("A", "x", null, false),
                new EnemAlternative("B", "y", null, true)));
    mapper.toEntity(second, q);

    assertThat(q.getAlternatives()).hasSize(2);
    assertThat(q.getFiles()).isEmpty();
    assertThat(q.getCorrectAlternative()).isEqualTo("B");
    assertThat(q.getPublicId()).isEqualTo(firstPublicId); // preserved
    assertThat(disciplines.findAll()).hasSize(1); // not duplicated
  }
}
