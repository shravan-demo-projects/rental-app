package com.rental.service;

import com.fasterxml.jackson.databind.*;
import com.rental.dto.GeoZipDataDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Component
public class GeoNamesClient {

  @Value("${geonames.api.username}")
  private String username;

  @Value("${geonames.api.url}")
  private String baseUrl;

  private final RestTemplate restTemplate;

  public GeoNamesClient() {
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(4000);
    factory.setReadTimeout(4000);
    this.restTemplate = new RestTemplate(factory);
  }

  @Cacheable(value = "geoZipCache", key = "#lat + '_' + #lng + '_' + #radius")
  public List<GeoZipDataDTO> fetchNearbyZipData(double lat, double lng, int radius) {
    List<GeoZipDataDTO> results = new ArrayList<>();
    try {
      String url = String.format("%s?lat=%f&lng=%f&radius=%d&username=%s", baseUrl, lat, lng, radius, username);
      String response = restTemplate.getForObject(url, String.class);
      ObjectMapper mapper = new ObjectMapper();
      JsonNode root = mapper.readTree(response);
      JsonNode postalCodes = root.path("postalCodes");
      if (postalCodes.isArray()) {
        for (JsonNode node : postalCodes) {
          results.add(new GeoZipDataDTO(
              node.path("postalCode").asText(),
              node.path("placeName").asText(),
              node.path("adminCode1").asText()
          ));
        }
      }
    } catch (Exception ignored) {}
    return results;
  }

  public String getCountryCode(double lat, double lng) {
    try {
      String url = String.format(
          "http://api.geonames.org/countryCodeJSON?lat=%f&lng=%f&username=%s",
          lat, lng, username
      );
      String response = restTemplate.getForObject(url, String.class);
      ObjectMapper mapper = new ObjectMapper();
      JsonNode root = mapper.readTree(response);
      return root.path("countryCode").asText(null);
    } catch (Exception e) {
      return null;
    }
  }

  /** ZIP centroid fallback */
  @Cacheable(value = "geo:zip", key = "#zip")
  public Optional<double[]> zipCentroid(String zip) {
    try {
      String url = String.format(
          "http://api.geonames.org/postalCodeSearchJSON?postalcode=%s&country=US&maxRows=1&username=%s",
          zip, username
      );
      String response = restTemplate.getForObject(url, String.class);
      ObjectMapper mapper = new ObjectMapper();
      JsonNode root = mapper.readTree(response);
      JsonNode codes = root.path("postalCodes");
      if (codes.isArray() && codes.size() > 0) {
        JsonNode n = codes.get(0);
        double lat = n.path("lat").asDouble();
        double lng = n.path("lng").asDouble();
        return Optional.of(new double[]{lat, lng});
      }
    } catch (Exception ignored) {}
    return Optional.empty();
  }
}
