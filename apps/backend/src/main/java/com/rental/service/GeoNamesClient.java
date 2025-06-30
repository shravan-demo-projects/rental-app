package com.rental.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rental.dto.GeoZipDataDTO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Component
public class GeoNamesClient {

    @Value("${geonames.api.username}")
    private String username;

    @Value("${geonames.api.url}")
    private String baseUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @Cacheable(value = "geoZipCache", key = "#lat + '_' + #lng + '_' + #radius")
    public List<GeoZipDataDTO> fetchNearbyZipData(double lat, double lng, int radius) {
        List<GeoZipDataDTO> results = new ArrayList<>();
        try {
            String url = String.format("%s?lat=%f&lng=%f&radius=%d&username=%s", baseUrl, lat, lng, radius, username);
            String response = restTemplate.getForObject(url, String.class);
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response);
            JsonNode postalCodes = root.get("postalCodes");
            if (postalCodes != null && postalCodes.isArray()) {
                for (JsonNode node : postalCodes) {
                    String zip = node.get("postalCode").asText();
                    String city = node.get("placeName").asText();
                    String state = node.get("adminCode1").asText();
                    results.add(new GeoZipDataDTO(zip, city, state));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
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
            return root.get("countryCode").asText(); // e.g., "US"
        } catch (Exception e) {
            e.printStackTrace();
            return null; // Fail-safe: let the main method handle this case
        }
    }

}
