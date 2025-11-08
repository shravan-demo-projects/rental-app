package com.rental.service;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class GeoService {

  private final WebClient nominatim;
  private final CacheManager cacheManager;

  public GeoService(WebClient nominatimClient, CacheManager cacheManager) {
    this.nominatim = nominatimClient;
    this.cacheManager = cacheManager;
  }

  private Cache getCache(String name) {
    return (cacheManager != null) ? cacheManager.getCache(name) : null;
  }

  public List<Map<String, Object>> searchUS(String query) {
    final String key = "search::" + query;

    Cache cache = getCache("geo:search");
    if (cache != null) {
      @SuppressWarnings("unchecked")
      List<Map<String, Object>> cached = (List<Map<String, Object>>) cache.get(key, List.class);
      if (cached != null) return cached;
    }

    List<Map<String, Object>> out;
    try {
      // Ask WebClient for List<Map<String,Object>> explicitly
      out = nominatim.get()
          .uri(uri -> uri.path("/search")
              .queryParam("q", query)
              .queryParam("format", "json")
              .queryParam("addressdetails", "1")
              .queryParam("limit", "5")
              .queryParam("countrycodes", "us")
              .build())
          .accept(MediaType.APPLICATION_JSON)
          .retrieve()
          .bodyToMono(new ParameterizedTypeReference<List<Map<String, Object>>>() {})
          .block();
    } catch (WebClientResponseException e) {
      out = List.of();
    } catch (Exception e) {
      out = List.of();
    }

    if (out == null) out = List.of();
    if (cache != null) cache.put(key, out);
    return out;
  }

  private static String pick(Map<String, Object> a, String... keys) {
    for (var k : keys) {
      Object v = a.get(k);
      if (v != null) {
        String s = String.valueOf(v).trim();
        if (!s.isBlank()) return s;
      }
    }
    return "";
  }

  private static String first5(String s) {
    if (s == null) return "";
    String d = s.replaceAll("\\D", "");
    return d.length() >= 5 ? d.substring(0, 5) : "";
  }

  @SuppressWarnings("unchecked")
  public List<Map<String, Object>> normalize(List<Map<String, Object>> raw) {
    if (raw == null) return List.of();

    return raw.stream().map(m -> {
      Map<String, Object> addr = (Map<String, Object>) m.getOrDefault("address", Map.of());

      String display = String.valueOf(m.getOrDefault("display_name", ""));
      String road = String.valueOf(addr.getOrDefault("road", ""));
      String house = String.valueOf(addr.getOrDefault("house_number", ""));
      String street = ((house.isBlank() ? "" : house + " ") + road).trim();
      if (street.isBlank() && !display.isBlank()) {
        street = display.split(",")[0];
      }

      Map<String, Object> row = new LinkedHashMap<>();
      row.put("displayName", display);

      try { row.put("lat", Double.valueOf(String.valueOf(m.get("lat")))); }
      catch (Exception ignored) { row.put("lat", null); }

      try { row.put("lon", Double.valueOf(String.valueOf(m.get("lon")))); }
      catch (Exception ignored) { row.put("lon", null); }

      row.put("street", street);
      row.put("city", pick(addr, "city", "town", "village", "borough", "hamlet"));
      row.put("stateName", String.valueOf(addr.getOrDefault("state", "")));
      row.put("stateCode", String.valueOf(addr.getOrDefault("state_code", "")));
      row.put("zip", first5(String.valueOf(addr.getOrDefault("postcode", ""))));

      return row;
    }).collect(Collectors.toList());
  }
}
