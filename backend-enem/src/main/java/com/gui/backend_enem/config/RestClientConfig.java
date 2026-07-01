package com.gui.backend_enem.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class RestClientConfig {

  @Bean
  RestClient enemRestClient(AppProperties props) {
    return RestClient.builder()
        .baseUrl(props.getEnem().getBaseUrl())
        .requestInterceptor(new RateLimitInterceptor(1000))
        .build();
  }
}
