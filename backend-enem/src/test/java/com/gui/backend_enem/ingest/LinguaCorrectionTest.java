package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Competencia;
import com.gui.backend_enem.domain.Habilidade;
import com.gui.backend_enem.domain.Language;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.AreaRepository;
import com.gui.backend_enem.repository.CompetenciaRepository;
import com.gui.backend_enem.repository.HabilidadeRepository;
import com.gui.backend_enem.repository.LanguageRepository;
import com.gui.backend_enem.repository.QuestionRepository;
import java.time.Instant;
import java.util.ArrayList;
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
@Import({TestcontainersConfiguration.class, TaggingService.class, ItensProvaStore.class})
class LinguaCorrectionTest {

  private static final int YEAR = 2020;

  @Autowired TaggingService tagging;
  @Autowired QuestionRepository questions;
  @Autowired AreaRepository areas;
  @Autowired CompetenciaRepository competencias;
  @Autowired HabilidadeRepository habilidades;
  @Autowired LanguageRepository languages;

  private Area lc;
  private Language ingles;
  private Language espanhol;

  @BeforeEach
  void seedTaxonomy() {
    lc = areas.save(new Area("linguagens", "Linguagens"));
    ingles = languages.save(new Language("ingles", "Inglês"));
    espanhol = languages.save(new Language("espanhol", "Espanhol"));
  }

  private void seedNull(int index, String gabarito) {
    seedNullWithArea(index, gabarito, lc);
  }

  private void seedNullWithArea(int index, String gabarito, Area area) {
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear((short) YEAR);
    q.setQuestionIndex((short) index);
    q.setTitle("Questão " + index);
    q.setCorrectAlternative(gabarito);
    q.setArea(area);
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    questions.save(q);
  }

  private void seedAnchor(int index, String gabarito, Language language) {
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear((short) YEAR);
    q.setQuestionIndex((short) index);
    q.setTitle("Questão " + index + " " + language.getValue());
    q.setCorrectAlternative(gabarito);
    q.setArea(lc);
    q.setLanguage(language);
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    questions.save(q);
  }

  private ItemRow nonLingua(int pos, String gab) {
    return new ItemRow(pos, "LC", 1000L + pos, gab, 1, false, "", false, "AZUL", "9001", "");
  }

  private ItemRow lingua(int pos, String gab, String tp) {
    return lingua(pos, gab, tp, 1);
  }

  private ItemRow lingua(int pos, String gab, String tp, int habilidadeNumber) {
    return new ItemRow(pos, "LC", 2000L + pos, gab, habilidadeNumber, false, "", false, "AZUL", "9001", tp);
  }

  private List<ItemRow> booklet(List<ItemRow> linguaRows) {
    List<ItemRow> rows = new ArrayList<>();
    rows.add(nonLingua(10, "A"));
    rows.add(nonLingua(11, "B"));
    rows.add(nonLingua(12, "C"));
    rows.addAll(linguaRows);
    return rows;
  }

  private void seedAlignmentAnchors() {
    seedNull(10, "A");
    seedNull(11, "B");
    seedNull(12, "C");
  }

  private void seedPolarityAnchors() {
    seedAnchor(1, "A", ingles);
    seedAnchor(1, "B", espanhol);
    seedAnchor(2, "C", ingles);
    seedAnchor(2, "D", espanhol);
  }

  private List<ItemRow> polarityLinguaRows() {
    return List.of(
        lingua(1, "A", "0"), lingua(1, "B", "1"),
        lingua(2, "C", "0"), lingua(2, "D", "1"));
  }

  @Test
  void correctsUniquelyDisambiguatedNullQuestion() {
    seedAlignmentAnchors();
    seedPolarityAnchors();
    seedNull(3, "E");

    List<ItemRow> lingua = new ArrayList<>(polarityLinguaRows());
    lingua.add(lingua(3, "E", "0"));
    lingua.add(lingua(3, "Z", "1"));

    tagging.tagYear(YEAR, booklet(lingua));

    assertThat(questions.findByYearAndQuestionIndexAndLanguage((short) YEAR, (short) 3, null))
        .isEmpty();
    Question fixed = questions
        .findByYearAndQuestionIndexAndLanguage((short) YEAR, (short) 3, ingles).orElseThrow();
    assertThat(fixed.getLanguage().getValue()).isEqualTo("ingles");
    assertThat(fixed.getCorrectAlternative()).isEqualTo("E");
  }

  @Test
  void correctionIsIdempotent() {
    seedAlignmentAnchors();
    seedPolarityAnchors();
    seedNull(3, "E");

    List<ItemRow> lingua = new ArrayList<>(polarityLinguaRows());
    lingua.add(lingua(3, "E", "0"));
    lingua.add(lingua(3, "Z", "1"));

    tagging.tagYear(YEAR, booklet(lingua));
    long afterFirst = questions.count();
    tagging.tagYear(YEAR, booklet(lingua));

    assertThat(questions.count()).isEqualTo(afterFirst);
    assertThat(questions.findByYearAndQuestionIndexAndLanguage((short) YEAR, (short) 3, ingles))
        .isPresent();
  }

  @Test
  void abstainsWhenGabaritoMatchesBothBookletRows() {
    seedAlignmentAnchors();
    seedPolarityAnchors();
    seedNull(3, "E");

    List<ItemRow> lingua = new ArrayList<>(polarityLinguaRows());
    lingua.add(lingua(3, "E", "0"));
    lingua.add(lingua(3, "E", "1"));

    tagging.tagYear(YEAR, booklet(lingua));

    assertThat(questions.findByYearAndQuestionIndexAndLanguage((short) YEAR, (short) 3, null))
        .isPresent();
  }

  @Test
  void abstainsWhenNoPolarityDerivable() {
    seedAlignmentAnchors();
    seedNull(3, "E");

    List<ItemRow> lingua = new ArrayList<>();
    lingua.add(lingua(3, "E", "0"));
    lingua.add(lingua(3, "Z", "1"));

    tagging.tagYear(YEAR, booklet(lingua));

    assertThat(questions.findByYearAndQuestionIndexAndLanguage((short) YEAR, (short) 3, null))
        .isPresent();
  }

  @Test
  void abstainsOnCollisionWithExistingLanguageVariant() {
    seedAlignmentAnchors();
    seedPolarityAnchors();
    seedNull(3, "E");
    seedAnchor(3, "E", ingles);

    List<ItemRow> lingua = new ArrayList<>(polarityLinguaRows());
    lingua.add(lingua(3, "E", "0"));
    lingua.add(lingua(3, "Z", "1"));

    tagging.tagYear(YEAR, booklet(lingua));

    assertThat(questions.findByYearAndQuestionIndexAndLanguage((short) YEAR, (short) 3, null))
        .isPresent();
  }

  @Test
  void enemDevMistaggedCienciasHumanasQuestionBecomesLinguagens() {
    Area ch = areas.save(new Area("ciencias-humanas", "Ciências Humanas"));
    seedAlignmentAnchors();
    seedNullWithArea(3, "E", ch);

    List<ItemRow> lingua = List.of(lingua(3, "E", "0"), lingua(3, "Z", "1"));

    tagging.tagYear(YEAR, booklet(lingua));

    Question q = questions.findByYearAndQuestionIndex((short) YEAR, (short) 3).get(0);
    assertThat(q.getArea().getValue()).isEqualTo("linguagens");
  }

  @Test
  void uniqueGabaritoMatchAssignsHabilidadeFromBookletRow() {
    Competencia c = competencias.save(new Competencia(lc, (short) 2, "competência 2"));
    Habilidade h5 = habilidades.save(new Habilidade(lc, c, (short) 5, "habilidade 5"));
    seedAlignmentAnchors();
    seedNull(3, "E");

    List<ItemRow> lingua = List.of(lingua(3, "E", "0", 5), lingua(3, "Z", "1", 5));

    tagging.tagYear(YEAR, booklet(lingua));

    Question q = questions.findByYearAndQuestionIndex((short) YEAR, (short) 3).get(0);
    assertThat(q.getHabilidade()).isEqualTo(h5);
    assertThat(q.getArea().getValue()).isEqualTo("linguagens");
  }

  @Test
  void ambiguousGabaritoMatchSetsAreaButAbstainsOnHabilidade() {
    Area ch = areas.save(new Area("ciencias-humanas", "Ciências Humanas"));
    Competencia c = competencias.save(new Competencia(lc, (short) 2, "competência 2"));
    habilidades.save(new Habilidade(lc, c, (short) 6, "habilidade 6"));
    seedAlignmentAnchors();
    seedNullWithArea(3, "E", ch);

    List<ItemRow> lingua = List.of(lingua(3, "E", "0", 6), lingua(3, "E", "1", 6));

    tagging.tagYear(YEAR, booklet(lingua));

    Question q = questions.findByYearAndQuestionIndex((short) YEAR, (short) 3).get(0);
    assertThat(q.getArea().getValue()).isEqualTo("linguagens");
    assertThat(q.getHabilidade()).isNull();
  }

  @Test
  void tagLinguaIsIdempotentForAreaAndHabilidade() {
    Area ch = areas.save(new Area("ciencias-humanas", "Ciências Humanas"));
    Competencia c = competencias.save(new Competencia(lc, (short) 2, "competência 2"));
    Habilidade h5 = habilidades.save(new Habilidade(lc, c, (short) 5, "habilidade 5"));
    seedAlignmentAnchors();
    seedNullWithArea(3, "E", ch);

    List<ItemRow> lingua = List.of(lingua(3, "E", "0", 5), lingua(3, "Z", "1", 5));

    tagging.tagYear(YEAR, booklet(lingua));
    long afterFirst = questions.count();
    Question firstRun = questions.findByYearAndQuestionIndex((short) YEAR, (short) 3).get(0);

    tagging.tagYear(YEAR, booklet(lingua));

    assertThat(questions.count()).isEqualTo(afterFirst);
    Question secondRun = questions.findByYearAndQuestionIndex((short) YEAR, (short) 3).get(0);
    assertThat(secondRun.getId()).isEqualTo(firstRun.getId());
    assertThat(secondRun.getArea().getValue()).isEqualTo("linguagens");
    assertThat(secondRun.getHabilidade()).isEqualTo(h5);
  }
}
