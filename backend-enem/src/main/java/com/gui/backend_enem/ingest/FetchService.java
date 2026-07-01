package com.gui.backend_enem.ingest;

import com.gui.backend_enem.config.AppProperties;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class FetchService {

  private static final int PAGE_SIZE = 50;

  private final EnemApiClient api;
  private final SnapshotStore store;
  private final Path snapshotDir;

  @Autowired
  public FetchService(EnemApiClient api, SnapshotStore store, AppProperties props) {
    this(api, store, Path.of(props.getSnapshotDir()));
  }

  // Test-friendly constructor.
  FetchService(EnemApiClient api, SnapshotStore store, Path snapshotDir) {
    this.api = api;
    this.store = store;
    this.snapshotDir = snapshotDir;
  }

  public Snapshot fetchYear(int year) {
    ExamMeta exam = api.getExam(year);
    Map<String, EnemQuestion> byKey = new LinkedHashMap<>();

    List<String> languages = exam.languages() == null || exam.languages().isEmpty()
        ? new ArrayList<>() : exam.languages().stream().map(LabelValue::value).toList();

    if (languages.isEmpty()) {
      collect(year, null, byKey);
    } else {
      for (String lang : languages) {
        collect(year, lang, byKey);
      }
    }

    Snapshot snapshot = new Snapshot(
        year, Instant.now().toString(), exam, new ArrayList<>(byKey.values()));
    store.write(snapshotDir, snapshot);
    return snapshot;
  }

  private void collect(int year, String language, Map<String, EnemQuestion> byKey) {
    int offset = 0;
    boolean hasMore = true;
    while (hasMore) {
      EnemQuestionPage page = api.listQuestions(year, PAGE_SIZE, offset, language);
      if (page == null || page.questions() == null) {
        break;
      }
      for (EnemQuestion q : page.questions()) {
        byKey.putIfAbsent(q.index() + "|" + q.language(), q);
      }
      hasMore = page.metadata() != null && page.metadata().hasMore();
      offset += PAGE_SIZE;
    }
  }
}
