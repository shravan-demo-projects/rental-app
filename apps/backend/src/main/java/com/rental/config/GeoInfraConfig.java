package com.rental.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.*;
import reactor.netty.http.client.HttpClient;
import reactor.util.retry.Retry;
import java.time.Duration;

@Configuration
public class GeoInfraConfig {

  @Value("${geocode.nominatim.base-url}")
  private String nominatimBaseUrl;

  @Value("${geocode.nominatim.user-agent}")
  private String userAgent;

  @Value("${geocode.timeout-ms:4000}")
  private long timeoutMs;

  @Value("${geocode.max-retries:2}")
  private int maxRetries;

  @Bean
  public WebClient nominatimClient() {
    HttpClient http = HttpClient.create()
        .responseTimeout(Duration.ofMillis(timeoutMs));

    return WebClient.builder()
        .baseUrl(nominatimBaseUrl)
        .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
        .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
        .clientConnector(new ReactorClientHttpConnector(http))
        .filter((request, next) -> next.exchange(request)
            .retryWhen(Retry.backoff(maxRetries, Duration.ofMillis(300))
                .filter(e -> e instanceof WebClientResponseException wcre
                    && (wcre.getStatusCode().is5xxServerError() || wcre.getStatusCode().value()==429))))
        .build();
  }

}
