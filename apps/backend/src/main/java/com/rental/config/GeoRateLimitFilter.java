package com.rental.config;

import io.github.bucket4j.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.time.Duration;

@Component
@Order(1)
public class GeoRateLimitFilter implements Filter {

  private final Bucket bucket;

  public GeoRateLimitFilter(
      @Value("${rate.limit.geo.capacity:1}") long capacity,
      @Value("${rate.limit.geo.refill-per-sec:1}") long refillPerSec
  ) {
    Refill refill = Refill.intervally(refillPerSec, Duration.ofSeconds(1));
    Bandwidth limit = Bandwidth.classic(capacity, refill);
    this.bucket = Bucket.builder().addLimit(limit).build();
  }

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletRequest req = (HttpServletRequest) request;
    String path = req.getRequestURI();
    if (path.startsWith("/geo/")) {
      if (!bucket.tryConsume(1)) {
        HttpServletResponse resp = (HttpServletResponse) response;
        resp.setStatus(429);
        resp.setContentType("application/json");
        resp.getWriter().write("{\"message\":\"Geocoding rate limit; try again shortly.\"}");
        return;
      }
    }
    chain.doFilter(request, response);
  }
}
