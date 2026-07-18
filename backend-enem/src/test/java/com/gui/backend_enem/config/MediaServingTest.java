package com.gui.backend_enem.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gui.backend_enem.TestcontainersConfiguration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MediaServingTest {

  @TempDir static Path primary;
  @TempDir static Path secondary;

  @Autowired MockMvc mvc;
  @Autowired AppProperties props;

  @DynamicPropertySource
  static void mediaDirs(DynamicPropertyRegistry registry) {
    registry.add("app.media-locations", () -> primary + "," + secondary);
  }

  @BeforeAll
  static void seedFiles() throws IOException {
    Files.createDirectories(primary.resolve("2011/questions/95"));
    Files.writeString(primary.resolve("2011/questions/95/img.png"), "manual-bytes");
    Files.createDirectories(secondary.resolve("2011/questions/95"));
    Files.writeString(secondary.resolve("2011/questions/95/img.png"), "mirror-bytes");
    Files.createDirectories(secondary.resolve("2010/questions/1"));
    Files.writeString(secondary.resolve("2010/questions/1/only.png"), "mirror-only");
  }

  @Test
  void servesFromFirstLocationWhenBothHaveTheFile() throws Exception {
    mvc.perform(get("/media/2011/questions/95/img.png"))
        .andExpect(status().isOk())
        .andExpect(content().string("manual-bytes"));
  }

  @Test
  void fallsBackToSecondLocation() throws Exception {
    mvc.perform(get("/media/2010/questions/1/only.png"))
        .andExpect(status().isOk())
        .andExpect(content().string("mirror-only"));
  }

  @Test
  void unknownMediaIs404() throws Exception {
    mvc.perform(get("/media/nope.png")).andExpect(status().isNotFound());
  }

  @Test
  void propertiesBindPublishedYearsAndBase() {
    assertThat(props.getPublishedYears()).contains(2010, 2023).doesNotContain(2009);
    assertThat(props.getMediaBaseUrl()).isEqualTo("/media");
  }
}
