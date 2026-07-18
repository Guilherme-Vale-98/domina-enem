package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import com.gui.backend_enem.TestcontainersConfiguration;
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
class OverlayIngestTest {

  @Autowired IngestService ingest;
  @Autowired QuestionRepository questions;
  @Autowired SnapshotStore store;

  private static final Path OVERLAY = Path.of("src/test/resources/fixtures/overlay-mini.json");
  private static final Path OVERLAY_MISSING_ANNULLED =
      Path.of("src/test/resources/fixtures/overlay-missing-annulled.json");
  private static final Path REAL_OVERLAY = Path.of("data/manual/enem-extra.json");

  @Test
  void insertsQuestionsEnemDevDoesNotHave() {
    int count = ingest.ingestOverlay(OVERLAY);

    assertThat(count).isEqualTo(2);
    var q = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 34, null).orElseThrow();
    assertThat(q.getCorrectAlternative()).isEqualTo("C");
    assertThat(q.isAnnulled()).isFalse();
    assertThat(q.getAnnulmentReason()).isNull();
    assertThat(q.getAlternatives()).hasSize(5);
    assertThat(q.getFiles()).hasSize(1);
    assertThat(q.getFiles().get(0).getUrl()).isEqualTo("/media/2023/questions/34/gira.png");
    assertThat(q.getContext()).contains("![](/media/2023/questions/34/gira.png)");
  }

  @Test
  void carriesAnnulmentThroughWithNoGabarito() {
    ingest.ingestOverlay(OVERLAY);

    var q = questions.findByYearAndQuestionIndexAndLanguage((short) 2009, (short) 101, null).orElseThrow();
    assertThat(q.isAnnulled()).isTrue();
    assertThat(q.getCorrectAlternative()).isNull();
    assertThat(q.getAnnulmentReason()).startsWith("PROVISÓRIO");
    assertThat(q.getAlternatives()).hasSize(5);
    assertThat(q.getAlternatives()).noneMatch(a -> a.isCorrect());
  }

  @Test
  void reingestingTheOverlayIsIdempotent() {
    ingest.ingestOverlay(OVERLAY);
    ingest.ingestOverlay(OVERLAY);

    assertThat(questions.count()).isEqualTo(2);
  }

  @Test
  void alternativesComeBackInLetterOrder() {
    ingest.ingestOverlay(OVERLAY);

    var q = questions.findByYearAndQuestionIndexAndLanguage((short) 2023, (short) 34, null).orElseThrow();
    assertThat(q.getAlternatives()).extracting(a -> a.getLetter()).containsExactly("A", "B", "C", "D", "E");
  }

  @Test
  void missingAnnulledKeyDeserializesToFalse() {
    int count = ingest.ingestOverlay(OVERLAY_MISSING_ANNULLED);

    assertThat(count).isEqualTo(1);
    var q = questions.findByYearAndQuestionIndexAndLanguage((short) 2017, (short) 55, null).orElseThrow();
    assertThat(q.isAnnulled()).isFalse();
    assertThat(q.getAnnulmentReason()).isNull();
    assertThat(q.getCorrectAlternative()).isNotNull();
  }

  @Test
  void realOverlayFileParsesAndIngestsAllQuestions() {
    var overlay = store.readOverlay(REAL_OVERLAY);

    assertThat(overlay.questions()).hasSize(21);
    assertThat(overlay.questions()).filteredOn(OverlayQuestion::annulled).hasSize(1);
    assertThat(overlay.questions())
        .filteredOn(q -> "ingles".equals(q.language()) || "espanhol".equals(q.language()))
        .hasSize(10);
    var annulled = overlay.questions().stream()
        .filter(OverlayQuestion::annulled)
        .findFirst()
        .orElseThrow();
    assertThat(annulled.year()).isEqualTo(2009);
    assertThat(annulled.index()).isEqualTo(101);
  }
}
