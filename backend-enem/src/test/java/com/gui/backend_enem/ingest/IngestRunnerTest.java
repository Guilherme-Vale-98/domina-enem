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
    AppProperties props = new AppProperties();
    props.setTask("none");

    new IngestRunner(props, api, fetch, ingest).run();

    verifyNoInteractions(fetch, ingest, api);
  }

  @Test
  void fetchTaskWithYearFetchesThatYearOnly() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    AppProperties props = new AppProperties();
    props.setTask("fetch");
    props.setYear(2023);

    new IngestRunner(props, api, fetch, ingest).run();

    verify(fetch).fetchYear(2023);
    verify(api, never()).listExamYears();
    verifyNoInteractions(ingest);
  }

  @Test
  void fetchTaskWithoutYearFetchesAllYears() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    when(api.listExamYears()).thenReturn(java.util.List.of(2022, 2023));
    AppProperties props = new AppProperties();
    props.setTask("fetch");

    new IngestRunner(props, api, fetch, ingest).run();

    verify(fetch).fetchYear(2022);
    verify(fetch).fetchYear(2023);
    verifyNoInteractions(ingest);
  }

  @Test
  void ingestTaskCallsIngestAllWithSnapshotDir() throws Exception {
    FetchService fetch = Mockito.mock(FetchService.class);
    IngestService ingest = Mockito.mock(IngestService.class);
    EnemApiClient api = Mockito.mock(EnemApiClient.class);
    AppProperties props = new AppProperties();
    props.setTask("ingest");
    props.setSnapshotDir("/tmp/snapshots");

    new IngestRunner(props, api, fetch, ingest).run();

    verify(ingest).ingestAll(Path.of("/tmp/snapshots"));
    verifyNoInteractions(fetch, api);
  }
}
