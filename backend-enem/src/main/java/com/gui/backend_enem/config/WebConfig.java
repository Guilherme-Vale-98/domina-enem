package com.gui.backend_enem.config;

import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

  private final AppProperties props;

  public WebConfig(AppProperties props) {
    this.props = props;
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    String[] locations = props.getMediaLocations().stream()
        .map(loc -> {
          String uri = Path.of(loc).toAbsolutePath().toUri().toString();
          return uri.endsWith("/") ? uri : uri + "/";
        })
        .toArray(String[]::new);
    registry.addResourceHandler("/media/**").addResourceLocations(locations);
  }

  @org.springframework.context.annotation.Bean
  com.gui.backend_enem.catalog.QuestionResponseMapper questionResponseMapper() {
    return new com.gui.backend_enem.catalog.QuestionResponseMapper(props.getMediaBaseUrl());
  }
}
