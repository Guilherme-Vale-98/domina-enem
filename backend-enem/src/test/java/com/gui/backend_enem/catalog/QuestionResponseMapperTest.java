package com.gui.backend_enem.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.gui.backend_enem.catalog.dto.QuestionDetail;
import com.gui.backend_enem.catalog.dto.QuestionSummary;
import com.gui.backend_enem.domain.Alternative;
import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Competencia;
import com.gui.backend_enem.domain.Habilidade;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.domain.QuestionFile;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class QuestionResponseMapperTest {

  private final QuestionResponseMapper mapper = new QuestionResponseMapper("/media");
  private final JsonMapper json = JsonMapper.builder().build();

  private Question question() {
    Area area = new Area("linguagens", "Linguagens");
    Competencia comp = new Competencia(area, (short) 2, "competência dois");
    Habilidade hab = new Habilidade(area, comp, (short) 7, "habilidade sete");
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear((short) 2011);
    q.setQuestionIndex((short) 95);
    q.setTitle("Questão 95 - ENEM 2011");
    q.setArea(area);
    q.setHabilidade(hab);
    q.setContext("![tira](https://enem.dev/2011/questions/95/x.png) e ![manual](/media/2011/questions/95/y.png)");
    q.setAlternativesIntroduction("intro");
    q.setCorrectAlternative("D");
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    Alternative a = new Alternative();
    a.setLetter("A");
    a.setText("alt a");
    a.setFile("https://enem.dev/2011/questions/95/alt.png");
    a.setCorrect(true);
    q.addAlternative(a);
    QuestionFile f = new QuestionFile();
    f.setUrl("https://enem.dev/2011/questions/95/x.png");
    f.setPosition((short) 0);
    q.addFile(f);
    return q;
  }

  @Test
  void rewritesEnemDevAndOverlayUrlsInContextFilesAndAlternatives() {
    QuestionDetail d = mapper.toDetail(question());

    assertThat(d.context())
        .contains("](/media/2011/questions/95/x.png)")
        .contains("](/media/2011/questions/95/y.png)")
        .doesNotContain("enem.dev");
    assertThat(d.files()).containsExactly("/media/2011/questions/95/x.png");
    assertThat(d.alternatives().get(0).file()).isEqualTo("/media/2011/questions/95/alt.png");
  }

  @Test
  void detailCarriesClassificationAndAnnulmentFields() {
    QuestionDetail d = mapper.toDetail(question());

    assertThat(d.area().value()).isEqualTo("linguagens");
    assertThat(d.habilidade().number()).isEqualTo(7);
    assertThat(d.competencia().number()).isEqualTo(2);
    assertThat(d.annulled()).isFalse();
    assertThat(d.language()).isNull();
  }

  @Test
  void untaggedQuestionYieldsNullHabilidadeAndCompetencia() {
    Question q = question();
    q.setHabilidade(null);

    QuestionDetail d = mapper.toDetail(q);
    QuestionSummary s = mapper.toSummary(q);

    assertThat(d.habilidade()).isNull();
    assertThat(d.competencia()).isNull();
    assertThat(s.habilidade()).isNull();
  }

  @Test
  void questionPayloadsNeverLeakAnswers() {
    Question q = question();

    String detail = json.writeValueAsString(mapper.toDetail(q));
    String summary = json.writeValueAsString(mapper.toSummary(q));

    assertThat(detail).doesNotContain("correctAlternative").doesNotContain("isCorrect").doesNotContain("\"correct\"");
    assertThat(summary).doesNotContain("correctAlternative").doesNotContain("isCorrect").doesNotContain("\"correct\"");
  }

  @Test
  void answerResponseCarriesTheThreeAnnulmentShapes() {
    Question normal = question();
    assertThat(mapper.toAnswer(normal).correctAlternative()).isEqualTo("D");
    assertThat(mapper.toAnswer(normal).annulled()).isFalse();

    Question statistical = question();
    statistical.setAnnulled(true);
    statistical.setAnnulmentReason("Bis<0,01");
    assertThat(mapper.toAnswer(statistical).correctAlternative()).isEqualTo("D");
    assertThat(mapper.toAnswer(statistical).annulled()).isTrue();

    Question voided = question();
    voided.setAnnulled(true);
    voided.setAnnulmentReason("Exclusão pedagógica");
    voided.setCorrectAlternative(null);
    assertThat(mapper.toAnswer(voided).correctAlternative()).isNull();
    assertThat(mapper.toAnswer(voided).annulmentReason()).isEqualTo("Exclusão pedagógica");
  }

  @Test
  void normalizesTrailingSlashesInMediaBaseUrl() {
    QuestionResponseMapper mapperWithTrailingSlash = new QuestionResponseMapper("https://bucket.example.com/");
    QuestionDetail d = mapperWithTrailingSlash.toDetail(question());

    assertThat(d.files().get(0)).isEqualTo("https://bucket.example.com/2011/questions/95/x.png");
    assertThat(d.context()).contains("](https://bucket.example.com/2011/questions/95/y.png)").doesNotContain(".com//");
  }
}
