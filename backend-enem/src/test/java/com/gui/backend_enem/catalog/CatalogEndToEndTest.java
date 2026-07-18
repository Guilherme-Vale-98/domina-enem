package com.gui.backend_enem.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gui.backend_enem.TestcontainersConfiguration;
import com.gui.backend_enem.domain.Area;
import com.gui.backend_enem.domain.Question;
import com.gui.backend_enem.repository.AreaRepository;
import com.gui.backend_enem.repository.QuestionRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.published-years=2097")
class CatalogEndToEndTest {

  @Autowired MockMvc mvc;
  @Autowired QuestionRepository questions;
  @Autowired AreaRepository areas;

  private UUID id;

  @BeforeEach
  void seed() {
    Area area = areas.findByValue("matematica")
        .orElseGet(() -> areas.save(new Area("matematica", "Matemática")));
    Question q = new Question();
    q.setPublicId(UUID.randomUUID());
    q.setYear((short) 2097);
    q.setQuestionIndex((short) 1);
    q.setTitle("Questão 1 - ENEM 2097");
    q.setArea(area);
    q.setContext("Sobre fotossíntese e interpretação");
    q.setCorrectAlternative("A");
    q.setCreatedAt(Instant.now());
    q.setUpdatedAt(Instant.now());
    questions.save(q);
    id = q.getPublicId();
  }

  @AfterEach
  void cleanup() {
    questions.findByYear((short) 2097).forEach(questions::delete);
  }

  @Test
  void listSearchDetailAndAnswerFlow() throws Exception {
    mvc.perform(get("/api/questions?q=fotossintese"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].publicId").value(id.toString()));

    mvc.perform(get("/api/questions?view=full&q=fotossintese"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].context").exists())
        .andExpect(jsonPath("$.content[0].correctAlternative").doesNotExist());

    mvc.perform(get("/api/questions/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.correctAlternative").doesNotExist())
        .andExpect(jsonPath("$.title").value("Questão 1 - ENEM 2097"));

    mvc.perform(get("/api/questions/" + id + "/answer"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.correctAlternative").value("A"));

    mvc.perform(get("/api/lookups"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.years[0]").value(2097));
  }
}
