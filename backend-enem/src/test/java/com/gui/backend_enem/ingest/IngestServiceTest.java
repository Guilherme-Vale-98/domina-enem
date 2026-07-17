package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.QuestionRepository;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, IngestService.class, QuestionMapper.class, SnapshotStore.class})
class IngestServiceTest {

  @Autowired IngestService ingest;
  @Autowired SnapshotStore store;
  @Autowired QuestionRepository questions;

  private Snapshot fixture() {
    return store.read(Path.of("src/test/resources/fixtures/enem-2023.json"));
  }

  @Test
  void ingestsAllQuestionsWithChildren() {
    int count = ingest.ingestSnapshot(fixture());

    assertThat(count).isEqualTo(3);
    assertThat(questions.count()).isEqualTo(3);
    var math = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 6, null);
    assertThat(math).isPresent();
    assertThat(math.get().getAlternatives()).hasSize(1);
  }

  @Test
  void reingestingIsIdempotentAndAppliesUpdates() {
    Snapshot first = fixture();
    ingest.ingestSnapshot(first);

    var updatedQuestions = first.questions().stream()
        .map(q -> (q.index() == 6 && q.language() == null)
            ? new EnemQuestion(q.title(), q.index(), q.discipline(), q.language(), q.year(),
                "ctx-math-UPDATED", q.files(), q.correctAlternative(),
                q.alternativesIntroduction(), q.alternatives())
            : q)
        .toList();
    Snapshot second = new Snapshot(first.year(), first.fetchedAt(), first.exam(), updatedQuestions);
    ingest.ingestSnapshot(second);

    assertThat(questions.count()).isEqualTo(3);

    var math = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 6, null);
    assertThat(math).isPresent();
    assertThat(math.get().getContext()).isEqualTo("ctx-math-UPDATED");

    var en = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 1,
        questions.findAll().stream()
            .map(q -> q.getLanguage())
            .filter(l -> l != null && l.getValue().equals("ingles"))
            .findFirst().orElseThrow());
    assertThat(en).isPresent();
    assertThat(en.get().getContext()).isEqualTo("ctx-en");
  }

  @Test
  void overlayFillsGapsToReachTheYearsExpectedDistinctPositionCount() {
    Snapshot snapshot = store.read(Path.of("src/test/resources/fixtures/enem-archive-completeness.json"));
    ingest.ingestSnapshot(snapshot);
    ingest.ingestOverlay(Path.of("src/test/resources/fixtures/overlay-archive-completeness.json"));

    long distinctPositions = questions.findByYear((short) 2099).stream()
        .map(Question::getQuestionIndex)
        .distinct()
        .count();

    assertThat(distinctPositions).isEqualTo(4);
  }
}
