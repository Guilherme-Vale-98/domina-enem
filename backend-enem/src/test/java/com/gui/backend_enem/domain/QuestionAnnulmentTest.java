package com.gui.backend_enem.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.repository.QuestionRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class QuestionAnnulmentTest {

  @Autowired QuestionRepository questions;
  @Autowired EntityManager em;

  private Question base(short index) {
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear((short) 2023);
    q.setQuestionIndex(index);
    q.setTitle("Questão " + index);
    q.setContext("ctx");
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    return q;
  }

  @Test
  void defaultsToNotAnnulled() {
    Question q = base((short) 1);
    q.setCorrectAlternative("A");
    questions.saveAndFlush(q);
    em.clear();

    Question found = questions.findById(q.getId()).orElseThrow();
    assertThat(found.isAnnulled()).isFalse();
    assertThat(found.getAnnulmentReason()).isNull();
  }

  @Test
  void statisticalAnnulmentKeepsItsGabarito() {
    Question q = base((short) 161);
    q.setCorrectAlternative("D");
    q.setAnnulled(true);
    q.setAnnulmentReason("Bis<0,01 e Problemas na convergência");
    questions.saveAndFlush(q);
    em.clear();

    Question found = questions.findById(q.getId()).orElseThrow();
    assertThat(found.isAnnulled()).isTrue();
    assertThat(found.getCorrectAlternative()).isEqualTo("D");
  }

  @Test
  void pedagogicalAnnulmentVoidsTheGabarito() {
    Question q = base((short) 164);
    q.setCorrectAlternative(null);
    q.setAnnulled(true);
    q.setAnnulmentReason("Exclusão pedagógica");
    questions.saveAndFlush(q);
    em.clear();

    Question found = questions.findById(q.getId()).orElseThrow();
    assertThat(found.getCorrectAlternative()).isNull();
    assertThat(found.getAnnulmentReason()).isEqualTo("Exclusão pedagógica");
  }

  @Test
  void reasonWithoutTheFlagIsRejected() {
    Question q = base((short) 2);
    q.setCorrectAlternative("A");
    q.setAnnulled(false);
    q.setAnnulmentReason("orphaned reason");

    assertThatThrownBy(() -> questions.saveAndFlush(q))
        .hasMessageContaining("ck_question_annulment_reason");
  }
}
