package com.gui.backend_enem.config;

import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/** enem.dev's 1 req/s limit spacing calls at least minIntervalMs apart. */
public class RateLimitInterceptor implements ClientHttpRequestInterceptor {

  private final long minIntervalMs;
  private long lastCallAt = 0L;

  public RateLimitInterceptor(long minIntervalMs) {
    this.minIntervalMs = minIntervalMs;
  }

  @Override
  public synchronized ClientHttpResponse intercept(
      HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
    long now = System.currentTimeMillis();
    long wait = minIntervalMs - (now - lastCallAt);
    if (wait > 0) {
      try {
        Thread.sleep(wait);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted while rate limiting", e);
      }
    }
    lastCallAt = System.currentTimeMillis();
    return execution.execute(request, body);
  }
}
