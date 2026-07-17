package com.gui.backend_enem.ingest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Component
public class MatrizStore {

  private final ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();

  public MatrizFile read(Path file) {
    try {
      return mapper.readValue(file.toFile(), MatrizFile.class);
    } catch (JacksonException e) {
      throw new UncheckedIOException("Failed reading matriz " + file, new IOException(e));
    }
  }
}
