package com.rental.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.annotation.EnableCaching;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

  @Bean
  public CacheManager cacheManager() {
    Caffeine<Object, Object> spec = Caffeine.newBuilder()
        .maximumSize(10_000)   
        .expireAfterWrite(Duration.ofDays(7));

    CaffeineCacheManager mgr = new CaffeineCacheManager(
        "geoZipCache",  
        "geo:search",  
        "geo:zip" 
    );
    mgr.setCaffeine(spec);
    return mgr;
  }
}
