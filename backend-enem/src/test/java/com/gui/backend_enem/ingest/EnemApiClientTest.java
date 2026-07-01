package com.gui.backend_enem.ingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class EnemApiClientTest {

  @Test
  void listQuestionsParsesPage() {
    RestClient.Builder builder = RestClient.builder().baseUrl("https://api.enem.dev/v1");
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo("https://api.enem.dev/v1/exams/2023/questions?limit=50&offset=0"))
        .andRespond(withSuccess("""
            {"metadata":{"limit":50,"offset":0,"total":1,"hasMore":false},
             "questions":[{"title":"Questão 6","index":6,"discipline":"matematica",
               "language":null,"year":2023,"context":"c","files":[],
               "correctAlternative":"B","alternativesIntroduction":null,
               "alternatives":[{"letter":"A","text":"x","file":null,"isCorrect":false},
                               {"letter":"B","text":"y","file":null,"isCorrect":true}]}]}
            """, MediaType.APPLICATION_JSON));

    EnemApiClient client = new EnemApiClient(builder.build());
    EnemQuestionPage page = client.listQuestions(2023, 50, 0, null);

    assertThat(page.metadata().hasMore()).isFalse();
    assertThat(page.questions()).hasSize(1);
    assertThat(page.questions().get(0).index()).isEqualTo(6);
    assertThat(page.questions().get(0).alternatives()).hasSize(2);
    server.verify();
  }

  @Test
  void listQuestionsIncludesLanguageWhenProvided() {
    RestClient.Builder builder = RestClient.builder().baseUrl("https://api.enem.dev/v1");
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo("https://api.enem.dev/v1/exams/2023/questions?limit=50&offset=0&language=ingles"))
        .andRespond(withSuccess(
            "{\"metadata\":{\"limit\":50,\"offset\":0,\"total\":0,\"hasMore\":false},\"questions\":[]}",
            MediaType.APPLICATION_JSON));

    EnemApiClient client = new EnemApiClient(builder.build());
    client.listQuestions(2023, 50, 0, "ingles");
    server.verify();
  }
}
