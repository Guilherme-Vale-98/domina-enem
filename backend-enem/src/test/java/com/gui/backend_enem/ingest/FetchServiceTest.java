package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

class FetchServiceTest {

  private EnemQuestion q(int index, String language) {
    return new EnemQuestion("Questão " + index, index, "linguagens", language, 2023,
        null, List.of(), "A", null, List.of(new EnemAlternative("A", "x", null, true)));
  }

  @Test
  void mergesLanguageVariantsAndDedupesSharedQuestions(@TempDir Path dir) {
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    when(api.getExam(2023)).thenReturn(new ExamMeta("ENEM 2023", List.of(),
        List.of(new LabelValue("Inglês", "ingles"), new LabelValue("Espanhol", "espanhol"))));
    // English pass: Q1 (ingles) + shared Q6 (null)
    when(api.listQuestions(eq(2023), eq(50), eq(0), eq("ingles")))
        .thenReturn(new EnemQuestionPage(new EnemPageMetadata(50, 0, 2, false),
            List.of(q(1, "ingles"), q(6, null))));
    // Spanish pass: Q1 (espanhol) + shared Q6 (null, duplicate)
    when(api.listQuestions(eq(2023), eq(50), eq(0), eq("espanhol")))
        .thenReturn(new EnemQuestionPage(new EnemPageMetadata(50, 0, 2, false),
            List.of(q(1, "espanhol"), q(6, null))));

    FetchService service = new FetchService(api, new SnapshotStore(), dir);
    Snapshot snap = service.fetchYear(2023);

    // Q1-ingles, Q1-espanhol, Q6-null => 3 unique, no duplicate Q6
    assertThat(snap.questions()).hasSize(3);
    assertThat(snap.questions()).filteredOn(x -> x.index() == 6).hasSize(1);
    assertThat(Path.of(dir.toString(), "enem-2023.json")).exists();
  }

  @Test
  void noLanguagesDoesSingleNullPass(@TempDir Path dir) {
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    when(api.getExam(2010)).thenReturn(new ExamMeta("ENEM 2010", List.of(), List.of()));
    when(api.listQuestions(eq(2010), eq(50), eq(0), eq(null)))
        .thenReturn(new EnemQuestionPage(new EnemPageMetadata(50, 0, 1, false), List.of(q(6, null))));

    FetchService service = new FetchService(api, new SnapshotStore(), dir);
    Snapshot snap = service.fetchYear(2010);

    assertThat(snap.questions()).hasSize(1);
  }

  @Test
  void nullPageEndsPassCleanlyWithoutNpe(@TempDir Path dir) {
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    when(api.getExam(2010)).thenReturn(new ExamMeta("ENEM 2010", List.of(), List.of()));
    when(api.listQuestions(eq(2010), eq(50), eq(0), eq(null))).thenReturn(null);

    FetchService service = new FetchService(api, new SnapshotStore(), dir);
    Snapshot snap = service.fetchYear(2010);

    assertThat(snap.questions()).isEmpty();
    assertThat(Path.of(dir.toString(), "enem-2010.json")).exists();
  }
}
