package com.gui.backend_enem.ingest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SnapshotStore {

  private final ObjectMapper mapper = JsonMapper.builder()
      .findAndAddModules()
      .enable(SerializationFeature.INDENT_OUTPUT)
      .build();

  public Path write(Path dir, Snapshot snapshot) {
    try {
      Files.createDirectories(dir);
      Path file = dir.resolve("enem-" + snapshot.year() + ".json");
      mapper.writeValue(file.toFile(), snapshot);
      return file;
    } catch (JacksonException e) {
      throw new UncheckedIOException("Failed writing snapshot for " + snapshot.year(),
          new IOException(e));
    } catch (IOException e) {
      throw new UncheckedIOException("Failed writing snapshot for " + snapshot.year(), e);
    }
  }

  public Snapshot read(Path file) {
    try {
      return mapper.readValue(file.toFile(), Snapshot.class);
    } catch (JacksonException e) {
      throw new UncheckedIOException("Failed reading snapshot " + file, new IOException(e));
    }
  }

  public OverlayFile readOverlay(Path file) {
    try {
      return mapper.readValue(file.toFile(), OverlayFile.class);
    } catch (JacksonException e) {
      throw new UncheckedIOException("Failed reading overlay " + file, new IOException(e));
    }
  }

  public List<Snapshot> readAll(Path dir) {
    if (!Files.isDirectory(dir)) {
      return List.of();
    }
    try (Stream<Path> files = Files.list(dir)) {
      return files
          .filter(p -> p.getFileName().toString().matches("enem-\\d+\\.json"))
          .map(this::read)
          .sorted(Comparator.comparingInt(Snapshot::year))
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed listing snapshots in " + dir, e);
    }
  }
}
