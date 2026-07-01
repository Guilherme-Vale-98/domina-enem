package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SnapshotStoreTest {

  @Test
  void writesThenReadsBackEquivalentSnapshot(@TempDir Path dir) {
    SnapshotStore store = new SnapshotStore();
    EnemQuestion q = new EnemQuestion("Questão 6", 6, "matematica", null, 2023,
        "ctx", List.of("https://cdn/x.png"), "B", null,
        List.of(new EnemAlternative("A", "x", null, false),
                new EnemAlternative("B", "y", null, true)));
    Snapshot snap = new Snapshot(2023, "2026-06-29T00:00:00Z",
        new ExamMeta("ENEM 2023", List.of(), List.of()), List.of(q));

    Path file = store.write(dir, snap);
    assertThat(file.getFileName().toString()).isEqualTo("enem-2023.json");

    Snapshot back = store.read(file);
    assertThat(back.year()).isEqualTo(2023);
    assertThat(back.questions()).hasSize(1);
    assertThat(back.questions().get(0).correctAlternative()).isEqualTo("B");
  }

  @Test
  void readAllReturnsSnapshotsSortedByYear(@TempDir Path dir) {
    SnapshotStore store = new SnapshotStore();
    var meta = new ExamMeta("e", List.of(), List.of());
    store.write(dir, new Snapshot(2022, "t", meta, List.of()));
    store.write(dir, new Snapshot(2020, "t", meta, List.of()));

    List<Snapshot> all = store.readAll(dir);
    assertThat(all).extracting(Snapshot::year).containsExactly(2020, 2022);
  }
}
