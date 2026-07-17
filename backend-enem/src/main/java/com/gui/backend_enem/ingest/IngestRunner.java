package com.gui.backend_enem.ingest;

import com.gui.backend_enem.config.AppProperties;
import java.nio.file.Path;
import java.util.List;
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
  private final MatrizStore matrizStore;
  private final MatrizService matriz;
  private final TaggingService tagging;

  public IngestRunner(AppProperties props, EnemApiClient api, FetchService fetch,
      IngestService ingest, MatrizStore matrizStore, MatrizService matriz, TaggingService tagging) {
    this.props = props;
    this.api = api;
    this.fetch = fetch;
    this.ingest = ingest;
    this.matrizStore = matrizStore;
    this.matriz = matriz;
    this.tagging = tagging;
  }

  @Override
  public void run(String... args) {
    switch (props.getTask()) {
      case "fetch" -> runFetch();
      case "ingest" -> runIngest();
      case "matriz" -> runMatriz();
      case "tag" -> runTag();
      case "overlay" -> runOverlay();
      default -> { }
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

  private void runMatriz() {
    Path file = Path.of(props.getMatrizFile());
    int count = matriz.ingest(matrizStore.read(file));
    log.info("Ingested {} habilidades from {}", count, file);
  }

  private void runTag() {
    Path dir = Path.of(props.getMicrodadosDir());
    List<TagResult> results = tagging.tagAll(dir);
    int tagged = results.stream().mapToInt(TagResult::tagged).sum();
    long failed = results.stream().filter(r -> !r.ok()).count();
    log.info("Tagged {} questions across {} area-years; {} failed to match", tagged, results.size(), failed);
    for (TagResult r : results) {
      if (!r.ok()) {
        log.warn("  unmatched: ENEM {} {} (best {}/{})", r.year(), r.area(), r.matched(), r.total());
      }
    }
  }

  private void runOverlay() {
    Path file = Path.of(props.getOverlayFile());
    int count = ingest.ingestOverlay(file);
    log.info("Ingested {} overlay questions from {}", count, file);
  }
}
