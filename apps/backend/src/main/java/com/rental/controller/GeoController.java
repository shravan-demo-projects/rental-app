package com.rental.controller;

import com.rental.service.GeoNamesClient;
import com.rental.service.GeoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/geo")
public class GeoController {

  private final GeoService geo;
  private final GeoNamesClient geoNames;

  public GeoController(GeoService geo, GeoNamesClient geoNames) {
    this.geo = geo; this.geoNames = geoNames;
  }

  @GetMapping("/search")
  public ResponseEntity<?> search(@RequestParam String q,
                                  @RequestParam(required=false) String city,
                                  @RequestParam(required=false) String state,
                                  @RequestParam(required=false) String zip) {
    StringBuilder sb = new StringBuilder(q);
    if (city != null && !city.isBlank()) sb.append(", ").append(city);
    if (state != null && !state.isBlank()) sb.append(", ").append(state);
    if (zip != null && !zip.isBlank()) sb.append(", ").append(zip);

    var raw = geo.searchUS(sb.toString());
    var data = geo.normalize(raw);
    return ResponseEntity.ok(Map.of("data", data));
  }

  @GetMapping("/zip/{zip}")
  public ResponseEntity<?> centroid(@PathVariable String zip) {
    var c = geoNames.zipCentroid(zip);
    if (c.isEmpty()) return ResponseEntity.ok(Map.of("data", null));
    return ResponseEntity.ok(Map.of("data", Map.of("lat", c.get()[0], "lon", c.get()[1])));
  }
}
