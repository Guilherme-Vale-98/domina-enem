package com.gui.backend_enem.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Alternative;
import com.gui.backend_enem.domain.Discipline;
import com.gui.backend_enem.domain.Language;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.domain.QuestionFile;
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
class QuestionRepositoryTest {

  @Autowired DisciplineRepository disciplines;
  @Autowired LanguageRepository languages;
  @Autowired QuestionRepository questions;

  @Test
  void savesQuestionWithChildrenAndFindsByNaturalKey() {
    Discipline math = disciplines.save(new Discipline("matematica", "Matemática"));
    Question q = newQuestion((short) 2023, (short) 6, null, math);
    Alternative a = new Alternative();
    a.setLetter("A"); a.setText("opt"); a.setCorrect(true);
    q.addAlternative(a);
    QuestionFile f = new QuestionFile();
    f.setUrl("https://cdn/x.png"); f.setPosition((short) 0);
    q.addFile(f);
    questions.save(q);

    var found = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 6, null);
    assertThat(found).isPresent();
    assertThat(found.get().getAlternatives()).hasSize(1);
    assertThat(found.get().getFiles()).hasSize(1);
  }

  @Test
  void languageVariantsAreDistinctRows() {
    Language en = languages.save(new Language("ingles", "Inglês"));
    Language es = languages.save(new Language("espanhol", "Espanhol"));
    questions.save(newQuestion((short) 2023, (short) 1, en, null));
    questions.save(newQuestion((short) 2023, (short) 1, es, null));

    assertThat(questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 1, en)).isPresent();
    assertThat(questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 1, es)).isPresent();
  }

  private Question newQuestion(short year, short index, Language lang, Discipline disc) {
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear(year);
    q.setQuestionIndex(index);
    q.setTitle("Questão " + index);
    q.setLanguage(lang);
    q.setDiscipline(disc);
    q.setCorrectAlternative("A");
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    return q;
  }
}
