package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Competencia;
import com.gui.backend_enem.domain.Habilidade;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.AreaRepository;
import com.gui.backend_enem.repository.CompetenciaRepository;
import com.gui.backend_enem.repository.HabilidadeRepository;
import com.gui.backend_enem.repository.LanguageRepository;
import com.gui.backend_enem.repository.QuestionRepository;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TaggingService.class, ItensProvaStore.class})
class TaggingServiceTest {

  @Autowired TaggingService tagging;
  @Autowired QuestionRepository questions;
  @Autowired AreaRepository areas;
  @Autowired CompetenciaRepository competencias;
  @Autowired HabilidadeRepository habilidades;

  private Area mt;

  @BeforeEach
  void seedTaxonomy() {
    Area lc = areas.save(new Area("linguagens", "Linguagens"));
    mt = areas.save(new Area("matematica", "Matemática"));
    Competencia c = competencias.save(new Competencia(mt, (short) 1, "competência"));
    for (short n = 1; n <= 5; n++) {
      habilidades.save(new Habilidade(mt, c, n, "habilidade " + n));
    }
    seedQuestion(1, "A", lc);
    seedQuestion(2, "B", lc);
    seedQuestion(3, "C", lc);
  }

  private void seedQuestion(int index, String gabarito, Area area) {
    seedQuestion(2023, index, gabarito, area);
  }

  private void seedQuestion(int year, int index, String gabarito, Area area) {
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear((short) year);
    q.setQuestionIndex((short) index);
    q.setTitle("Questão " + index + " - ENEM " + year);
    q.setCorrectAlternative(gabarito);
    q.setArea(area);
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    questions.save(q);
  }

  private ItemRow row(int pos, String gab, int hab, String prova) {
    return row(pos, "MT", gab, hab, prova);
  }

  private ItemRow row(int pos, String area, String gab, int hab, String prova) {
    return new ItemRow(pos, area, 1000L + pos, gab, hab, false, "", false, "AZUL", prova, "");
  }

  private ItemRow annulled(int pos, String gab, int hab, String prova, String motivo) {
    return new ItemRow(pos, "MT", 1000L + pos, gab, hab, true, motivo, false, "AZUL", prova, "");
  }

  @Test
  void picksTheBookletWhoseGabaritoSequenceMatchesAndTags() {
    List<ItemRow> rows = List.of(
        row(1, "A", 1, "9001"), row(2, "B", 2, "9001"), row(3, "C", 3, "9001"),
        row(1, "E", 4, "9002"), row(2, "E", 5, "9002"), row(3, "E", 1, "9002"));

    List<TagResult> results = tagging.tagYear(2023, rows);

    assertThat(results).hasSize(1);
    TagResult r = results.get(0);
    assertThat(r.ok()).isTrue();
    assertThat(r.prova()).isEqualTo("9001");
    assertThat(r.matched()).isEqualTo(3);
    assertThat(r.tagged()).isEqualTo(3);

    Question q1 = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 1, null).orElseThrow();
    assertThat(q1.getHabilidade().getNumber()).isEqualTo((short) 1);
    assertThat(q1.getArea().getValue()).isEqualTo("matematica");
  }

  @Test
  void recoversAMisalignedBookletViaPositionOffset() {
    seedQuestion(2099, 100, "A", mt);
    seedQuestion(2099, 101, "B", mt);
    seedQuestion(2099, 102, "C", mt);
    seedQuestion(2099, 103, "D", mt);
    seedQuestion(2099, 104, "E", mt);
    seedQuestion(2099, 105, "A", mt);

    List<ItemRow> rows = List.of(
        row(1, "A", 1, "7001"), row(2, "B", 2, "7001"), row(3, "C", 3, "7001"),
        row(4, "D", 4, "7001"), row(5, "E", 5, "7001"), row(6, "A", 1, "7001"));

    List<TagResult> results = tagging.tagYear(2099, rows);

    assertThat(results).hasSize(1);
    assertThat(results.get(0).ok()).isTrue();
    assertThat(results.get(0).tagged()).isEqualTo(6);

    Question q = questions.findByYearAndQuestionIndexAndLanguage((short) 2099, (short) 100, null).orElseThrow();
    assertThat(q.getArea().getValue()).isEqualTo("matematica");
    assertThat(q.getHabilidade().getNumber()).isEqualTo((short) 1);
  }

  @Test
  void doesNotTagWhenNoBookletAlignsAtAnyOffset() {
    seedQuestion(2099, 50, "A", mt);
    seedQuestion(2099, 51, "A", mt);
    seedQuestion(2099, 52, "A", mt);
    seedQuestion(2099, 53, "A", mt);

    List<ItemRow> rows = List.of(
        row(1, "B", 1, "7002"), row(2, "C", 2, "7002"),
        row(3, "D", 3, "7002"), row(4, "E", 4, "7002"));

    List<TagResult> results = tagging.tagYear(2099, rows);

    assertThat(results.get(0).ok()).isFalse();
    assertThat(results.get(0).tagged()).isZero();
  }

  @Test
  void correctsTheAreaFromInepNotEnemDev() {
    List<ItemRow> rows = List.of(
        row(1, "A", 1, "9001"), row(2, "B", 2, "9001"), row(3, "C", 3, "9001"));

    tagging.tagYear(2023, rows);

    Question q2 = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 2, null).orElseThrow();
    assertThat(q2.getArea().getValue()).isEqualTo("matematica");
  }

  @Test
  void tagsNothingWhenNoBookletMatches() {
    List<ItemRow> rows = List.of(
        row(1, "E", 1, "9003"), row(2, "E", 2, "9003"), row(3, "E", 3, "9003"));

    List<TagResult> results = tagging.tagYear(2023, rows);

    assertThat(results.get(0).ok()).isFalse();
    assertThat(results.get(0).tagged()).isZero();

    Question q1 = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 1, null).orElseThrow();
    assertThat(q1.getHabilidade()).isNull();
    assertThat(q1.getArea().getValue()).isEqualTo("linguagens");
  }

  @Test
  void ignoresAdaptedAndLanguageRows() {
    List<ItemRow> rows = List.of(
        row(1, "A", 1, "9001"), row(2, "B", 2, "9001"), row(3, "C", 3, "9001"),
        new ItemRow(1, "MT", 7001L, "A", 1, false, "", true, "AZUL", "9004", ""),
        new ItemRow(3, "MT", 7003L, "C", 3, false, "", false, "AZUL", "9004", "0"));

    List<TagResult> results = tagging.tagYear(2023, rows);

    assertThat(results).hasSize(1);
    assertThat(results.get(0).prova()).isEqualTo("9001");
  }

  @Test
  void tagsAnnulledItemsInsteadOfDroppingThem() {
    Area lc = areas.findByValue("linguagens").orElseThrow();
    seedQuestion(4, "D", lc);
    seedQuestion(5, "D", lc);

    List<ItemRow> rows = List.of(
        row(1, "A", 1, "9001"), row(2, "B", 2, "9001"), row(3, "C", 3, "9001"),
        annulled(4, "X", 4, "9001", "Exclusão pedagógica"),
        annulled(5, "D", 5, "9001", "Bis<0,01 e Problemas na convergência"));

    List<TagResult> results = tagging.tagYear(2023, rows);

    TagResult r = results.get(0);
    assertThat(r.ok()).isTrue();
    assertThat(r.total()).isEqualTo(3);
    assertThat(r.matched()).isEqualTo(3);
    assertThat(r.tagged()).isEqualTo(5);

    Question voided = questions
        .findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 4, null).orElseThrow();
    assertThat(voided.isAnnulled()).isTrue();
    assertThat(voided.getCorrectAlternative()).isNull();
    assertThat(voided.getAnnulmentReason()).isEqualTo("Exclusão pedagógica");
    assertThat(voided.getHabilidade().getNumber()).isEqualTo((short) 4);

    Question statistical = questions
        .findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 5, null).orElseThrow();
    assertThat(statistical.isAnnulled()).isTrue();
    assertThat(statistical.getCorrectAlternative()).isEqualTo("D");
  }

  @Test
  void aNullGabaritoInTheVoteFlagsInsteadOfThrowing() {
    Area lc = areas.findByValue("linguagens").orElseThrow();
    seedQuestion(4, null, lc);

    List<ItemRow> rows = List.of(
        row(1, "A", 1, "9001"), row(2, "B", 2, "9001"),
        row(3, "C", 3, "9001"), row(4, "B", 4, "9001"));

    List<TagResult> results = tagging.tagYear(2023, rows);

    assertThat(results.get(0).total()).isEqualTo(4);
    assertThat(results.get(0).matched()).isEqualTo(3);
    assertThat(results.get(0).ok()).isFalse();
    assertThat(results.get(0).tagged()).isZero();
  }

  @Test
  void isIdempotent() {
    List<ItemRow> rows = List.of(
        row(1, "A", 1, "9001"), row(2, "B", 2, "9001"), row(3, "C", 3, "9001"));

    tagging.tagYear(2023, rows);
    List<TagResult> second = tagging.tagYear(2023, rows);

    assertThat(second.get(0).tagged()).isEqualTo(3);
    assertThat(questions.count()).isEqualTo(3);
  }

  @Test
  void aNinetyPercentBookletNowTagsAndInepOverwritesTheDisagreement() {
    String[] seedGab = {"A", "B", "C", "D", "E", "A", "B", "C", "D", "E"};
    for (int i = 0; i < 10; i++) {
      seedQuestion(10 + i, seedGab[i], mt);
    }
    for (int i = 0; i < 5; i++) {
      seedQuestion(30 + i, new String[]{"A", "B", "C", "D", "E"}[i], mt);
    }

    List<ItemRow> rows = new ArrayList<>();
    for (int i = 0; i < 10; i++) {
      int pos = 10 + i;
      String gab = (pos == 14) ? "B" : seedGab[i];
      rows.add(row(pos, gab, (i % 5) + 1, "8001"));
    }
    String[] decoyGab = {"A", "B", "Z", "Z", "Z", "Z", "Z", "Z", "Z", "Z"};
    for (int i = 0; i < 10; i++) {
      rows.add(row(10 + i, decoyGab[i], (i % 5) + 1, "8002"));
    }
    String[] chRowGab = {"A", "B", "C", "D", "Z"};
    for (int i = 0; i < 5; i++) {
      rows.add(row(30 + i, "CH", chRowGab[i], i + 1, "9001"));
    }

    List<TagResult> results = tagging.tagYear(2023, rows);

    assertThat(results).hasSize(2);
    TagResult mtResult = results.stream().filter(r -> r.area().equals("MT")).findFirst().orElseThrow();
    assertThat(mtResult.ok()).isTrue();
    assertThat(mtResult.prova()).isEqualTo("8001");
    assertThat(mtResult.matched()).isEqualTo(9);
    assertThat(mtResult.total()).isEqualTo(10);
    assertThat(mtResult.tagged()).isEqualTo(10);

    Question disagreement = questions
        .findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 14, null).orElseThrow();
    assertThat(disagreement.getCorrectAlternative()).isEqualTo("B");

    TagResult chResult = results.stream().filter(r -> r.area().equals("CH")).findFirst().orElseThrow();
    assertThat(chResult.ok()).isFalse();
    assertThat(chResult.tagged()).isZero();
  }

  @Test
  void bookletSelectionPrefersHigherRatioOverHigherRawCount() {
    for (int pos = 40; pos <= 51; pos++) {
      seedQuestion(pos, "A", mt);
    }

    List<ItemRow> rows = new ArrayList<>();
    for (int pos = 40; pos <= 43; pos++) {
      rows.add(row(pos, "A", 1, "A-book"));
    }
    for (int pos = 40; pos <= 51; pos++) {
      String gab = pos >= 48 ? "Z" : "A";
      rows.add(row(pos, gab, 1, "B-book"));
    }

    List<TagResult> results = tagging.tagYear(2023, rows);

    assertThat(results).hasSize(1);
    TagResult r = results.get(0);
    assertThat(r.ok()).isTrue();
    assertThat(r.prova()).isEqualTo("A-book");
    assertThat(r.matched()).isEqualTo(4);
    assertThat(r.total()).isEqualTo(4);
    assertThat(r.tagged()).isEqualTo(4);
  }

  @Test
  void aNonAnnulledVoidedGabaritoIsExcludedFromTheVoteButStillTagged() {
    String[] seedGab = {"A", "B", "C", "D", "E", "A", "B", "C"};
    for (int i = 0; i < 8; i++) {
      seedQuestion(60 + i, seedGab[i], mt);
    }
    seedQuestion(68, "D", mt);

    List<ItemRow> rows = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      rows.add(row(60 + i, seedGab[i], (i % 5) + 1, "X1"));
    }
    rows.add(row(68, "X", 5, "X1"));

    List<TagResult> results = tagging.tagYear(2023, rows);

    TagResult r = results.get(0);
    assertThat(r.ok()).isTrue();
    assertThat(r.matched()).isEqualTo(8);
    assertThat(r.total()).isEqualTo(8);
    assertThat(r.tagged()).isEqualTo(9);

    Question voided = questions
        .findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 68, null).orElseThrow();
    assertThat(voided.getCorrectAlternative()).isNull();
    assertThat(voided.isAnnulled()).isFalse();
  }

  @Test
  void tagAllInvokesTagYearThroughTheProxyAndTags() {
    seedQuestion(2024, 1, "A", mt);
    seedQuestion(2024, 2, "B", mt);
    seedQuestion(2024, 3, "C", mt);
    seedQuestion(2024, 4, "D", mt);

    List<TagResult> results =
        tagging.tagAll(Path.of("src/test/resources/fixtures/microdados-tagall-proxy"));

    assertThat(results).isNotEmpty();
    TagResult r = results.stream()
        .filter(x -> x.year() == 2024 && x.area().equals("MT")).findFirst().orElseThrow();
    assertThat(r.ok()).isTrue();
    assertThat(r.tagged()).isEqualTo(4);

    Question q1 = questions
        .findByYearAndQuestionIndexAndLanguage((short) 2024, (short) 1, null).orElseThrow();
    assertThat(q1.getArea().getValue()).isEqualTo("matematica");
    assertThat(q1.getHabilidade().getNumber()).isEqualTo((short) 1);
  }

  @Test
  void tagAllDelegatesToTagYearThroughTheInjectedSelfProxyNotThis() {
    ItensProvaStore mockStore = mock(ItensProvaStore.class);
    QuestionRepository mockQuestions = mock(QuestionRepository.class);
    AreaRepository mockAreas = mock(AreaRepository.class);
    HabilidadeRepository mockHabilidades = mock(HabilidadeRepository.class);
    LanguageRepository mockLanguages = mock(LanguageRepository.class);
    TaggingService proxyStandIn = mock(TaggingService.class);
    @SuppressWarnings("unchecked")
    ObjectProvider<TaggingService> selfProvider = mock(ObjectProvider.class);
    when(selfProvider.getObject()).thenReturn(proxyStandIn);

    TaggingService service =
        new TaggingService(mockStore, mockQuestions, mockAreas, mockHabilidades, mockLanguages, selfProvider);

    List<ItemRow> rows2023 = List.of(row(1, "A", 1, "9001"));
    Map<Integer, List<ItemRow>> byYear = new LinkedHashMap<>();
    byYear.put(2023, rows2023);
    when(mockStore.readAll(any())).thenReturn(byYear);
    when(proxyStandIn.tagYear(2023, rows2023))
        .thenReturn(List.of(new TagResult(2023, "MT", "9001", 1, 1, 1, true)));

    List<TagResult> results = service.tagAll(Path.of("irrelevant"));

    verify(proxyStandIn).tagYear(2023, rows2023);
    verify(mockQuestions, never())
        .findByYearAndQuestionIndexAndLanguage(anyShort(), anyShort(), any());
    assertThat(results).hasSize(1);
    assertThat(results.get(0).prova()).isEqualTo("9001");
  }
}
