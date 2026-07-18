package com.gui.backend_enem.catalog;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gui.backend_enem.catalog.dto.AnswerResponse;
import com.gui.backend_enem.catalog.dto.PageResponse;
import com.gui.backend_enem.config.AppProperties;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(QuestionCatalogController.class)
class QuestionCatalogControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean CatalogService service;

  @TestConfiguration
  static class Config {
    @Bean
    AppProperties appProperties() {
      return new AppProperties();
    }
  }

  @Test
  void listPassesFiltersAndReturnsPage() throws Exception {
    when(service.getQuestions(eq(2023), eq("matematica"), eq(17), eq(null), eq(null), eq(0), eq(20)))
        .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

    mvc.perform(get("/api/questions?year=2023&area=matematica&habilidade=17"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(0));
  }

  @Test
  void viewFullDelegatesToGetQuestionsDetailed() throws Exception {
    when(service.getQuestionsDetailed(eq(null), eq(null), eq(null), eq(null), eq(null), eq(0), eq(20)))
        .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

    mvc.perform(get("/api/questions?view=full"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(0));

    org.mockito.Mockito.verify(service)
        .getQuestionsDetailed(null, null, null, null, null, 0, 20);
  }

  @Test
  void unknownViewRendersProblemDetail() throws Exception {
    mvc.perform(get("/api/questions?view=banana"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
  }

  @Test
  void invalidFilterRendersProblemDetail() throws Exception {
    when(service.getQuestions(any(), any(), any(), any(), any(), eq(0), eq(20)))
        .thenThrow(new InvalidFilterException("habilidade requires area"));

    mvc.perform(get("/api/questions?habilidade=17"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").value("habilidade requires area"));
  }

  @Test
  void unknownQuestionRendersProblemDetail404() throws Exception {
    UUID id = UUID.randomUUID();
    when(service.getQuestion(id)).thenThrow(new NotFoundException("question not found: " + id));

    mvc.perform(get("/api/questions/" + id))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
  }

  @Test
  void malformedUuidIs400() throws Exception {
    mvc.perform(get("/api/questions/not-a-uuid"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void answerEndpointDelegates() throws Exception {
    UUID id = UUID.randomUUID();
    when(service.getAnswer(id)).thenReturn(new AnswerResponse("D", true, "Bis<0,01"));

    mvc.perform(get("/api/questions/" + id + "/answer"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.correctAlternative").value("D"))
        .andExpect(jsonPath("$.annulled").value(true));
  }
}
