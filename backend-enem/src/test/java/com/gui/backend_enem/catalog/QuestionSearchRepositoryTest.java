package com.gui.backend_enem.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Language;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.AreaRepository;
import com.gui.backend_enem.repository.LanguageRepository;
import com.gui.backend_enem.repository.QuestionRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, QuestionSearchRepository.class})
class QuestionSearchRepositoryTest {

  @Autowired QuestionSearchRepository search;
  @Autowired QuestionRepository questions;
  @Autowired AreaRepository areas;
  @Autowired LanguageRepository languages;

  private static final List<Integer> PUBLISHED = List.of(2097, 2098);

  private Area mt;
  private Area lc;
  private Language ingles;
  private Language espanhol;

  @BeforeEach
  void seed() {
    mt = areas.save(new Area("matematica", "Matemática"));
    lc = areas.save(new Area("linguagens", "Linguagens"));
    ingles = languages.save(new Language("ingles", "ingles"));
    espanhol = languages.save(new Language("espanhol", "espanhol"));

    seed(2097, 1, lc, ingles, "A", "Reading in English about pets");
    seed(2097, 1, lc, espanhol, "B", "Lectura en español sobre mascotas");
    seed(2097, 10, lc, null, "C", "A interpretação de gráficos e tabelas");
    seed(2097, 140, mt, null, "D", "Um problema de trigonometria");
    seed(2098, 140, mt, null, "E", "Outro problema de razão e proporção");
    seed(2099, 5, mt, null, "A", "Fora do allowlist, nunca aparece");
  }

  private void seed(int year, int index, Area area, Language lang, String gab, String context) {
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear((short) year);
    q.setQuestionIndex((short) index);
    q.setTitle("Questão " + index + " - ENEM " + year);
    q.setArea(area);
    q.setLanguage(lang);
    q.setContext(context);
    q.setCorrectAlternative(gab);
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    questions.save(q);
  }

  private QuestionFilter none() {
    return new QuestionFilter(null, null, null, null, null);
  }

  @Test
  void noFiltersReturnsAllPublishedOrdered() {
    List<Question> r = search.search(none(), PUBLISHED, 100, 0);

    assertThat(r).hasSize(5);
    assertThat(r.get(0).getYear()).isEqualTo((short) 2098);
    assertThat(search.count(none(), PUBLISHED)).isEqualTo(5);
  }

  @Test
  void unpublishedYearNeverAppears() {
    List<Question> r = search.search(none(), PUBLISHED, 100, 0);
    assertThat(r).noneMatch(q -> q.getYear() == (short) 2099);
  }

  @Test
  void yearAndAreaFiltersCombine() {
    QuestionFilter f = new QuestionFilter(2097, mt.getId(), null, null, null);
    List<Question> r = search.search(f, PUBLISHED, 100, 0);

    assertThat(r).hasSize(1);
    assertThat(r.get(0).getQuestionIndex()).isEqualTo((short) 140);
  }

  @Test
  void languageFilterKeepsNullLanguageRowsAndTheChosenVariant() {
    QuestionFilter f = new QuestionFilter(2097, null, null, ingles.getId(), null);
    List<Question> r = search.search(f, PUBLISHED, 100, 0);

    assertThat(r).hasSize(3);
    assertThat(r).noneMatch(q -> q.getLanguage() != null && q.getLanguage().getValue().equals("espanhol"));
  }

  @Test
  void fullTextSearchIsStemmedAndAccentInsensitive() {
    QuestionFilter f = new QuestionFilter(null, null, null, null, "interpretacao grafico");
    List<Question> r = search.search(f, PUBLISHED, 100, 0);

    assertThat(r).hasSize(1);
    assertThat(r.get(0).getQuestionIndex()).isEqualTo((short) 10);
  }

  @Test
  void paginationIsDeterministicWithoutDuplicatesOrGaps() {
    List<Question> p0 = search.search(none(), PUBLISHED, 2, 0);
    List<Question> p1 = search.search(none(), PUBLISHED, 2, 2);
    List<Question> p2 = search.search(none(), PUBLISHED, 2, 4);

    List<UUID> all = new java.util.ArrayList<>();
    p0.forEach(q -> all.add(q.getPublicId()));
    p1.forEach(q -> all.add(q.getPublicId()));
    p2.forEach(q -> all.add(q.getPublicId()));

    assertThat(all).hasSize(5);
    assertThat(all).doesNotHaveDuplicates();
  }
}
