package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.QuestionRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class IngestTransactionIntegrationTest {

  private static final short YEAR = 2099;

  @Autowired IngestService ingest;
  @Autowired QuestionRepository questions;

  @AfterEach
  void cleanup() {
    questions.findByYear(YEAR).forEach(questions::delete);
  }

  private static final String SNAPSHOT = """
      {
        "year": 2099,
        "fetchedAt": "2026-01-01T00:00:00Z",
        "exam": null,
        "questions": [
          {
            "title": "Q1", "index": 1, "discipline": "matematica", "language": null,
            "year": 2099, "context": "ctx", "files": [], "correctAlternative": "A",
            "alternativesIntroduction": null,
            "alternatives": [
              {"letter": "A", "text": "a", "file": null, "isCorrect": true},
              {"letter": "B", "text": "b", "file": null, "isCorrect": false},
              {"letter": "C", "text": "c", "file": null, "isCorrect": false},
              {"letter": "D", "text": "d", "file": null, "isCorrect": false},
              {"letter": "E", "text": "e", "file": null, "isCorrect": false}
            ]
          }
        ]
      }
      """;

  @Test
  void ingestAllReingestRunsInsideATransaction(@TempDir Path dir) throws Exception {
    Files.writeString(dir.resolve("enem-2099.json"), SNAPSHOT);

    ingest.ingestAll(dir);

    assertThatCode(() -> ingest.ingestAll(dir)).doesNotThrowAnyException();

    List<Question> found = questions.findByYear(YEAR);
    assertThat(found).hasSize(1);
    assertThat(found.get(0).getCorrectAlternative()).isEqualTo("A");
  }
}
