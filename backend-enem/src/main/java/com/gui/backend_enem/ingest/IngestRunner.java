package com.gui.backend_enem.ingest;

import com.gui.backend_enem.config.AppProperties;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class IngestRunner implements CommandLineRunner {

  private static final Logger log = LoggerFactory.getLogger(IngestRunner.class);

  private final AppProperties props;
  private final EnemApiClient api;
  private final FetchService fetch;
  private final IngestService ingest;

  public IngestRunner(AppProperties props, EnemApiClient api, FetchService fetch, IngestService ingest) {
    this.props = props;
    this.api = api;
    this.fetch = fetch;
    this.ingest = ingest;
  }

  @Override
  public void run(String... args) {
    switch (props.getTask()) {
      case "fetch" -> runFetch();
      case "ingest" -> runIngest();
      default -> { /* none: no-op */ }
    }
  }

  private void runFetch() {
    if (props.getYear() != null) {
      log.info("Fetching ENEM {}", props.getYear());
      fetch.fetchYear(props.getYear());
      return;
    }
    for (Integer year : api.listExamYears()) {
      log.info("Fetching ENEM {}", year);
      fetch.fetchYear(year);
    }
  }

  private void runIngest() {
    Path dir = Path.of(props.getSnapshotDir());
    int count = ingest.ingestAll(dir);
    log.info("Ingested {} questions from {}", count, dir);
  }
}
