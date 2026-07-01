package com.gui.backend_enem.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;

class RateLimitInterceptorTest {

  @AfterEach
  void clearInterrupt() {
    // Safety net: clear any leftover interrupt flag so tests don't bleed into each other.
    Thread.interrupted();
  }

  // (a) First call does not block — elapsed must be well under minIntervalMs.
  @Test
  void firstCallReturnsQuickly() throws IOException {
    long minIntervalMs = 200;
    RateLimitInterceptor interceptor = new RateLimitInterceptor(minIntervalMs);

    HttpRequest request = mock(HttpRequest.class);
    ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
    ClientHttpResponse response = mock(ClientHttpResponse.class);
    when(execution.execute(any(), any())).thenReturn(response);

    long start = System.currentTimeMillis();
    interceptor.intercept(request, new byte[0], execution);
    long elapsed = System.currentTimeMillis() - start;

    // First call should not sleep at all — allow generous 300 ms for slow CI machines.
    assertThat(elapsed).isLessThan(300);
    verify(execution).execute(any(), any());
  }

  // (b) Back-to-back calls are spaced by at least minIntervalMs.
  @Test
  void backToBackCallsAreSpaced() throws IOException {
    long minIntervalMs = 200;
    RateLimitInterceptor interceptor = new RateLimitInterceptor(minIntervalMs);

    HttpRequest request = mock(HttpRequest.class);
    ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
    ClientHttpResponse response = mock(ClientHttpResponse.class);
    when(execution.execute(any(), any())).thenReturn(response);

    long start = System.currentTimeMillis();
    interceptor.intercept(request, new byte[0], execution);
    interceptor.intercept(request, new byte[0], execution);
    long elapsed = System.currentTimeMillis() - start;

    // Two calls must span at least one minIntervalMs gap.
    assertThat(elapsed).isGreaterThanOrEqualTo(minIntervalMs);
    // Generous upper-bound so CI doesn't false-positive: first call + sleep + second call
    // should complete well within 2× the interval plus 500 ms buffer.
    assertThat(elapsed).isLessThan(minIntervalMs * 2 + 500);
  }

  // (c) InterruptedException is converted to IOException and interrupt flag is preserved.
  @Test
  void interruptedCallThrowsIOExceptionAndSetsFlag() throws IOException {
    // Use a large interval so the second call will definitely sleep.
    long minIntervalMs = 60_000;
    RateLimitInterceptor interceptor = new RateLimitInterceptor(minIntervalMs);

    HttpRequest request = mock(HttpRequest.class);
    ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
    ClientHttpResponse response = mock(ClientHttpResponse.class);
    when(execution.execute(any(), any())).thenReturn(response);

    // Prime lastCallAt so the second call will try to sleep.
    interceptor.intercept(request, new byte[0], execution);

    // Set the interrupt flag before the second call.
    Thread.currentThread().interrupt();

    assertThatThrownBy(() -> interceptor.intercept(request, new byte[0], execution))
        .isInstanceOf(IOException.class)
        .hasMessageContaining("Interrupted");

    // The interceptor must have restored the interrupt flag.
    assertThat(Thread.interrupted()).isTrue(); // also clears the flag — satisfies @AfterEach
  }
}
