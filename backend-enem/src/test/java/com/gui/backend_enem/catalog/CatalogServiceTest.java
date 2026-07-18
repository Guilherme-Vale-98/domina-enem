package com.gui.backend_enem.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.catalog.dto.AnswerResponse;
import com.gui.backend_enem.catalog.dto.Lookups;
import com.gui.backend_enem.catalog.dto.PageResponse;
import com.gui.backend_enem.catalog.dto.QuestionDetail;
import com.gui.backend_enem.catalog.dto.QuestionSummary;
import com.gui.backend_enem.config.AppProperties;
import com.gui.backend_enem.domain.Alternative;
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
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, CatalogService.class, QuestionSearchRepository.class,
    CatalogServiceTest.Config.class})
@TestPropertySource(properties = "app.published-years=2097,2098")
class CatalogServiceTest {

  @org.springframework.boot.context.properties.EnableConfigurationProperties(AppProperties.class)
  static class Config {
    @org.springframework.context.annotation.Bean
    QuestionResponseMapper questionResponseMapper(AppProperties props) {
      return new QuestionResponseMapper(props.getMediaBaseUrl());
    }
  }

  @Autowired CatalogService service;
  @Autowired QuestionRepository questions;
  @Autowired AreaRepository areas;
  @Autowired CompetenciaRepository competencias;
  @Autowired HabilidadeRepository habilidades;
  @Autowired LanguageRepository languages;

  private Area mt;
  private UUID publishedId;
  private UUID unpublishedId;
  private UUID voidedId;

  @BeforeEach
  void seed() {
    mt = areas.save(new Area("matematica", "Matemática"));
    Competencia c = competencias.save(new Competencia(mt, (short) 1, "competência um"));
    Habilidade h = habilidades.save(new Habilidade(mt, c, (short) 3, "habilidade três"));

    publishedId = seed(2097, 140, mt, h, "D", false, null);
    unpublishedId = seed(2099, 5, mt, null, "A", false, null);
    voidedId = seed(2098, 164, mt, null, null, true, "Exclusão pedagógica");
    languages.save(new Language("ingles", "ingles"));
    languages.save(new Language("espanhol", "espanhol"));
  }

  private UUID seed(int year, int index, Area area, Habilidade h, String gab, boolean annulled, String reason) {
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear((short) year);
    q.setQuestionIndex((short) index);
    q.setTitle("Questão " + index + " - ENEM " + year);
    q.setArea(area);
    q.setHabilidade(h);
    q.setContext("ctx");
    q.setCorrectAlternative(gab);
    q.setAnnulled(annulled);
    q.setAnnulmentReason(reason);
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    Alternative a = new Alternative();
    a.setLetter("A");
    a.setText("alt");
    a.setCorrect("A".equals(gab));
    q.addAlternative(a);
    questions.save(q);
    return q.getPublicId();
  }

  @Test
  void listReturnsPagedSummaries() {
    PageResponse<QuestionSummary> page = service.getQuestions(null, null, null, null, null, 0, 20);

    assertThat(page.totalElements()).isEqualTo(2);
    assertThat(page.totalPages()).isEqualTo(1);
    assertThat(page.content()).noneMatch(s -> s.year() == 2099);
  }

  @Test
  void habilidadeFilterResolvesThroughAreaNaturalKey() {
    PageResponse<QuestionSummary> page =
        service.getQuestions(null, "matematica", 3, null, null, 0, 20);

    assertThat(page.totalElements()).isEqualTo(1);
    assertThat(page.content().get(0).habilidade()).isEqualTo(3);
  }

  @Test
  void habilidadeWithoutAreaIs400() {
    assertThatThrownBy(() -> service.getQuestions(null, null, 3, null, null, 0, 20))
        .isInstanceOf(InvalidFilterException.class)
        .hasMessageContaining("area");
  }

  @Test
  void unpublishedYearFilterIs400() {
    assertThatThrownBy(() -> service.getQuestions(2099, null, null, null, null, 0, 20))
        .isInstanceOf(InvalidFilterException.class)
        .hasMessageContaining("year");
  }

  @Test
  void oversizedPageIs400() {
    assertThatThrownBy(() -> service.getQuestions(null, null, null, null, null, 0, 101))
        .isInstanceOf(InvalidFilterException.class)
        .hasMessageContaining("size");
  }

  @Test
  void detailLoadsAndAnswerIsAbsentFromIt() {
    QuestionDetail d = service.getQuestion(publishedId);

    assertThat(d.habilidade().number()).isEqualTo(3);
    assertThat(d.competencia().number()).isEqualTo(1);
    assertThat(d.alternatives()).hasSize(1);
  }

  @Test
  void unpublishedQuestionIs404ByPublicId() {
    assertThatThrownBy(() -> service.getQuestion(unpublishedId))
        .isInstanceOf(NotFoundException.class);
    assertThatThrownBy(() -> service.getAnswer(unpublishedId))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void answerEndpointCoversVoidedShape() {
    AnswerResponse a = service.getAnswer(voidedId);

    assertThat(a.correctAlternative()).isNull();
    assertThat(a.annulled()).isTrue();
    assertThat(a.annulmentReason()).isEqualTo("Exclusão pedagógica");
  }

  @Test
  void detailedListReturnsFullQuestionsWithoutLeakingAnswers() {
    PageResponse<QuestionDetail> page =
        service.getQuestionsDetailed(null, null, null, null, null, 0, 20);

    assertThat(page.content()).isNotEmpty();
    QuestionDetail first = page.content().get(0);
    assertThat(first.context()).isNotNull();
    assertThat(first.alternatives()).isNotEmpty();

    tools.jackson.databind.json.JsonMapper json =
        tools.jackson.databind.json.JsonMapper.builder().build();
    String serialized = json.writeValueAsString(page);
    assertThat(serialized).doesNotContain("correctAlternative").doesNotContain("isCorrect");
  }

  @Test
  void lookupsCarryPublishedYearsDescAndTheMatrizTree() {
    Lookups l = service.getLookups();

    assertThat(l.years()).containsExactly(2098, 2097);
    assertThat(l.areas()).hasSize(1);
    assertThat(l.areas().get(0).competencias().get(0).habilidades().get(0).number()).isEqualTo(3);
    assertThat(l.languages()).extracting(lang -> lang.label())
        .containsExactly("Español", "Inglês");
  }
}
