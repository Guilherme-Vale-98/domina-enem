package com.gui.backend_enem.ingest;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.gui.backend_enem.config.AppProperties;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class IngestRunnerTest {

  @Test
  void taskNoneDoesNothing() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    MatrizStore matrizStore = Mockito.mock(MatrizStore.class);
    MatrizService matriz = Mockito.mock(MatrizService.class);
    TaggingService tagging = Mockito.mock(TaggingService.class);
    AppProperties props = new AppProperties();
    props.setTask("none");

    new IngestRunner(props, api, fetch, ingest, matrizStore, matriz, tagging).run();

    verifyNoInteractions(fetch, ingest, api, matrizStore, matriz, tagging);
  }

  @Test
  void fetchTaskWithYearFetchesThatYearOnly() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    MatrizStore matrizStore = Mockito.mock(MatrizStore.class);
    MatrizService matriz = Mockito.mock(MatrizService.class);
    TaggingService tagging = Mockito.mock(TaggingService.class);
    AppProperties props = new AppProperties();
    props.setTask("fetch");
    props.setYear(2023);

    new IngestRunner(props, api, fetch, ingest, matrizStore, matriz, tagging).run();

    verify(fetch).fetchYear(2023);
    verify(api, never()).listExamYears();
    verifyNoInteractions(ingest, matrizStore, matriz, tagging);
  }

  @Test
  void fetchTaskWithoutYearFetchesAllYears() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    MatrizStore matrizStore = Mockito.mock(MatrizStore.class);
    MatrizService matriz = Mockito.mock(MatrizService.class);
    TaggingService tagging = Mockito.mock(TaggingService.class);
    when(api.listExamYears()).thenReturn(java.util.List.of(2022, 2023));
    AppProperties props = new AppProperties();
    props.setTask("fetch");

    new IngestRunner(props, api, fetch, ingest, matrizStore, matriz, tagging).run();

    verify(fetch).fetchYear(2022);
    verify(fetch).fetchYear(2023);
    verifyNoInteractions(ingest, matrizStore, matriz, tagging);
  }

  @Test
  void ingestTaskCallsIngestAllWithSnapshotDir() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    MatrizStore matrizStore = Mockito.mock(MatrizStore.class);
    MatrizService matriz = Mockito.mock(MatrizService.class);
    TaggingService tagging = Mockito.mock(TaggingService.class);
    AppProperties props = new AppProperties();
    props.setTask("ingest");
    props.setSnapshotDir("/tmp/snapshots");

    new IngestRunner(props, api, fetch, ingest, matrizStore, matriz, tagging).run();

    verify(ingest).ingestAll(Path.of("/tmp/snapshots"));
    verifyNoInteractions(fetch, api, matrizStore, matriz, tagging);
  }

  @Test
  void matrizTaskIngestsTheMatrizFile() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    MatrizStore matrizStore = Mockito.mock(MatrizStore.class);
    MatrizService matriz = Mockito.mock(MatrizService.class);
    TaggingService tagging = Mockito.mock(TaggingService.class);
    MatrizFile file = new MatrizFile(java.util.List.of());
    Mockito.when(matrizStore.read(Path.of("data/matriz.json"))).thenReturn(file);
    AppProperties props = new AppProperties();
    props.setTask("matriz");

    new IngestRunner(props, api, fetch, ingest, matrizStore, matriz, tagging).run();

    verify(matriz).ingest(file);
    verifyNoInteractions(fetch, api, tagging);
  }

  @Test
  void tagTaskTagsFromTheMicrodadosDir() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    MatrizStore matrizStore = Mockito.mock(MatrizStore.class);
    MatrizService matriz = Mockito.mock(MatrizService.class);
    TaggingService tagging = Mockito.mock(TaggingService.class);
    Mockito.when(tagging.tagAll(Path.of("data/microdados"))).thenReturn(java.util.List.of());
    AppProperties props = new AppProperties();
    props.setTask("tag");

    new IngestRunner(props, api, fetch, ingest, matrizStore, matriz, tagging).run();

    verify(tagging).tagAll(Path.of("data/microdados"));
    verifyNoInteractions(fetch, api, matriz);
  }

  @Test
  void overlayTaskIngestsTheOverlayFile() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    MatrizStore matrizStore = Mockito.mock(MatrizStore.class);
    MatrizService matriz = Mockito.mock(MatrizService.class);
    TaggingService tagging = Mockito.mock(TaggingService.class);
    AppProperties props = new AppProperties();
    props.setTask("overlay");

    new IngestRunner(props, api, fetch, ingest, matrizStore, matriz, tagging).run();

    verify(ingest).ingestOverlay(Path.of("data/manual/enem-extra.json"));
    verifyNoInteractions(fetch, api, matriz, tagging);
  }
}
