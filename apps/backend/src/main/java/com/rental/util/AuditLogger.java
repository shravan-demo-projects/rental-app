package com.rental.util;

import com.rental.entity.User;
import com.rental.enums.AuditAction;
import com.rental.enums.AuditStatus;
import com.rental.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Audit helper:
 * - extracts client IP (X-Forwarded-For / X-Real-IP preferred)
 * - normalizes IPv6 loopback to 127.0.0.1
 * - optional geo enrichment using configured provider
 *
 * IMPORTANT:
 * - In production ensure your proxy sets X-Forwarded-For and Spring is configured to honor forwarded headers.
 * - For local testing you can enable audit.geo.allow-local=true to allow geo lookup for loopback/local IPs (not recommended for prod).
 */
@Component
public class AuditLogger {

    private final AuditService auditService;
    private final RestTemplate restTemplate;

    @Value("${audit.geo.enabled:false}")
    private boolean geoEnabled;

    @Value("${audit.geo.url:https://ipapi.co}")
    private String geoUrl;

    // allow geo lookup for private/local IPs (only for local/test)
    @Value("${audit.geo.allow-local}")
    private boolean geoAllowLocal;

    // optional API key param if provider needs it (append as query param if non-empty)
    @Value("${audit.geo.api-key:}")
    private String geoApiKey;

    private static final Logger logger = LoggerFactory.getLogger(AuditLogger.class);

    public AuditLogger(AuditService auditService) {
        this.auditService = auditService;
        this.restTemplate = new RestTemplate();
    }

    public void logForUser(User actor,
                           AuditAction action,
                           AuditStatus status,
                           String details,
                           HttpServletRequest req) {
        if (actor == null) return;

        final String email = safe(actor.getEmail());
        final String display = buildActorDisplay(actor);
        final String rolesCsv = mergeRolesCsv(actor);
        final String ip = extractClientIp(req);
        final String ua = req != null ? safe(req.getHeader("User-Agent")) : null;

        logger.debug("AUDIT preparing log actor={} ip={} ua={}", email, ip, ua);

        final String location = tryEnrichLocation(ip);

        logger.debug("AUDIT location resolved={} for ip={}", location, ip);

        auditService.log(
                email,
                display,
                rolesCsv,
                action,
                status,
                safe(details),
                ip,
                location,
                ua
        );
    }

    public void logForUser(User actor,
                           AuditAction action,
                           AuditStatus status,
                           String details) {
        logForUser(actor, action, status, details, null);
    }

    // ---------------- helpers ----------------

    private String mergeRolesCsv(User actor) {
        if (actor == null) return "";

        Stream<String> enumRoles = actor.getRoles() == null
                ? Stream.empty()
                : actor.getRoles().stream()
                       .filter(Objects::nonNull)
                       .map(Enum::name);

        Stream<String> dynRoles = actor.getDynRoles() == null
                ? Stream.empty()
                : actor.getDynRoles().stream()
                       .filter(Objects::nonNull)
                       .map(r -> safe(r.getName()));

        Set<String> merged = Stream.concat(enumRoles, dynRoles)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return String.join(",", merged);
    }
    
    
    private String buildActorDisplay(User actor) {
        if (actor == null) return "";

        String first = safe(actor.getFirstName());
        String last = safe(actor.getLastName());

        if (!first.isEmpty() && !last.isEmpty()) {
        
            return capitalize(first) + " " + capitalize(last);
        }
        
        if(first.isEmpty() || last.isEmpty()) {
            if (!first.isEmpty()) {
                  return capitalize(first);
        }
            if (!last.isEmpty()) {
                  return capitalize(last);
        }
            
        }
        
        return "";
    }

    private String extractClientIp(HttpServletRequest req) {
        if (req == null) return "";

        String xff = safe(req.getHeader("X-Forwarded-For"));
        if (!xff.isEmpty()) {
            String first = xff.split(",")[0].trim();
            if (!first.isEmpty()) {
                logger.debug("AUDIT using X-Forwarded-For: {}", first);
                return normalizeIp(first);
            }
        }

        String xri = safe(req.getHeader("X-Real-IP"));
        if (!xri.isEmpty()) {
            logger.debug("AUDIT using X-Real-IP: {}", xri);
            return normalizeIp(xri);
        }

        String remote = safe(req.getRemoteAddr());
        logger.debug("AUDIT using remoteAddr: {}", remote);
        return normalizeIp(remote);
    }

    private String normalizeIp(String ip) {
        if (ip == null || ip.isBlank()) return "";
        ip = ip.trim();
        // handle common IPv6 loopback representations
        if (ip.equals("::1") || ip.equals("0:0:0:0:0:0:0:1")) {
            logger.debug("AUDIT normalizing IPv6 loopback to 127.0.0.1");
            return "127.0.0.1";
        }
        return ip;
    }

    private String tryEnrichLocation(String ip) {
        if (!geoEnabled) {
            logger.debug("AUDIT geo disabled (audit.geo.enabled=false)");
            return null;
        }
        if (ip == null || ip.isBlank()) {
            logger.debug("AUDIT geo skipped: ip empty");
            return null;
        }

        boolean isLocal = ip.startsWith("127.") || ip.startsWith("10.") || ip.startsWith("192.168.") || ip.startsWith("169.254.") || ip.equals("::1");
        if (isLocal && !geoAllowLocal) {
            logger.debug("AUDIT geo skipped for private/local ip={}", ip);
            return null;
        }

        try {
            // build url; ipapi.co endpoint returns JSON for {ip}/json
            String url;
            if (geoUrl.contains("{ip}")) {
                url = geoUrl.replace("{ip}", ip);
            } else if (geoUrl.endsWith("/")) {
                url = geoUrl + ip + "/json";
            } else {
                url = geoUrl + "/" + ip + "/json";
            }
            // append api-key if provided and provider expects query param "key" or "apiKey"
            if (geoApiKey != null && !geoApiKey.isBlank()) {
                if (url.contains("?")) url += "&";
                else url += "?";
                url += "key=" + geoApiKey;
            }

            logger.debug("AUDIT geo lookup url={}", url);
            @SuppressWarnings("unchecked")
            Map<String, Object> map = restTemplate.getForObject(url, Map.class);
            if (map == null) {
                logger.debug("AUDIT geo lookup returned null for ip={}", ip);
                return null;
            }
            logger.debug("AUDIT geo provider response keys={}", map.keySet());
            // ipapi.co keys: city, region, country_name (or country)
            String city = safeObj(map.get("city"));
            String region = safeObj(map.get("region"));
            String country = safeObj(map.getOrDefault("country_name", map.get("country")));
            String out = (city + (city.isEmpty() ? "" : ", ") + region + (region.isEmpty() ? "" : ", ") + country).replaceAll(", $", "");
            
            if (out.isBlank() && isLocal && geoAllowLocal) {
                // explicit fallback for localhost / private IPs when testing
                return "Local Environment";
            }
            
            return out.isBlank() ? null : out;
        } catch (Exception e) {
            logger.debug("AUDIT geo lookup failed for ip={} error={}", ip, e.toString());
            
            if (isLocal && geoAllowLocal) {
                return "Local Environment";
            }
            
            return null;
        }
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private String safeObj(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        String t = s.trim();
        return t.substring(0, 1).toUpperCase() + (t.length() > 1 ? t.substring(1) : "");
    }
}
