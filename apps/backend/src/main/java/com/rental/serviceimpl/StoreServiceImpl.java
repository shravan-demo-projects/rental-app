package com.rental.serviceimpl;

import com.rental.dto.*;

import com.rental.entity.*;
import com.rental.globalexception.*;
import com.rental.repository.ProductRepository;
import com.rental.repository.StoreLocationRepository;
import com.rental.service.GeoNamesClient;
import com.rental.service.StoreService;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;

import java.util.HashMap;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StoreServiceImpl implements StoreService {

    private static final Logger log = LoggerFactory.getLogger(StoreServiceImpl.class);

    @Autowired
    private StoreLocationRepository storeRepo;

    @Autowired
    private GeoNamesClient geoNamesClient;

    private static final String US_COUNTRY_CODE = "US";
    
    private static final double EARTH_RADIUS_MILES = 3958.8;

    @Autowired
    private ProductRepository productRepo;

    @Override
    @Transactional
    public Long addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
        log.info("Adding new store with name: {}, address: {}", dto.getName(), dto.getAddress());
        
        if (dto.getLatitude() == null || dto.getLongitude() == null) {
            throw new InvalidLocationException("Latitude and Longitude are required to add a store.");
        }

        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
        if (countryCode == null || !US_COUNTRY_CODE.equalsIgnoreCase(countryCode)) {
            throw new InvalidLocationException("Only US-based store locations are allowed.");
        }

        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();

        if (nameAddressExists || latLngExists) {
            throw new DuplicateStoreException("A store with the same name/address or location already exists.");
        }

        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
        if (zipData.isEmpty()) {
            throw new GeoDataFetchException("No ZIP codes found within " + radius + " miles of this store.");
        }

        StoreLocation store = new StoreLocation();
        store.setName(dto.getName());
        store.setAddress(dto.getAddress());
        store.setLatitude(dto.getLatitude());
        store.setLongitude(dto.getLongitude());
        store.setRadius(radius);

        List<StoreZipCode> zipEntities = zipData.stream().map(z -> {
            StoreZipCode zip = new StoreZipCode();
            zip.setZipCode(z.getZipCode());
            zip.setCity(z.getCity());
            zip.setState(z.getState());
            zip.setStore(store);
            return zip;
        }).collect(Collectors.toList());
        store.setDeliveryZipCodes(zipEntities);

        validateBusinessHours(dto.getBusinessHours());
        List<BusinessHour> hours = dto.getBusinessHours().stream().map(bhDto -> {
            BusinessHour bh = new BusinessHour();
            bh.setDay(capitalizeDay(bhDto.getDay()));
            bh.setOpenTime(bhDto.getOpenTime());
            bh.setCloseTime(bhDto.getCloseTime());
            bh.setStore(store);
            return bh;
        }).collect(Collectors.toList());
        store.setBusinessHours(hours);

        StoreLocation savedStore = storeRepo.save(store);
        log.info("Store saved successfully with ID: {}", savedStore.getId());
        return savedStore.getId();
    }

    @Override
    public List<StoreLocationDTO> getAllStores() {
        return storeRepo.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public Page<StoreLocationDTO> getAllStoresPaged(int page, int size, String sortBy, String sortDir, Map<String, String> filters) {
        Sort.Direction direction = Sort.Direction.fromString(sortDir);
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Specification<StoreLocation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            for (Map.Entry<String, String> entry : filters.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();
                if (value == null || value.isBlank()) {
                    continue;
                }
                switch (key.toLowerCase()){
                    case "name":
                    case "address":
                        predicates.add(cb.like(cb.lower(root.get(key)), "%" + value.toLowerCase() + "%"));
                        break;
                    case "city":
                    case "zipcode":
                    case "state":
                        Join<Object, Object> deliveryJoin = root.join("deliveryZipCodes", JoinType.LEFT);
                        predicates.add(cb.like(cb.lower(deliveryJoin.get(key)), "%" + value.toLowerCase() + "%"));
                        break;
                    case "opentime":
                    case "closetime":
                        Join<Object, Object> hoursJoin = root.join("businessHours", JoinType.LEFT);
                        // Normalize the key to match the entity field name
                        String fieldName = "openTime".equalsIgnoreCase(key) ? "openTime" :
                                           "closeTime".equalsIgnoreCase(key) ? "closeTime" : key;
                        predicates.add(cb.like(cb.lower(hoursJoin.get(fieldName)), "%" + value.toLowerCase() + "%"));
                        query.distinct(true); // Add distinct to avoid duplicate stores
                        break;
                    case "radius":
                        predicates.add(cb.greaterThanOrEqualTo(root.get("radius"), Integer.parseInt(value)));
                        break;
                    default: 
                        break;
                }

            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<StoreLocation> storePage = storeRepo.findAll(spec, pageable);
        if (storePage.isEmpty()) {
            throw new PaginationException("No stores found for the given criteria.");
        }
        return storePage.map(this::mapToDto);
    }

    @Override
    public StoreLocationDTO getStoreById(Long id) {
        return storeRepo.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));
    }

    @Override
    public List<StoreLocationDTO> getStoresByName(String name) {
        log.info("Searching for stores with name containing: {}", name);
        return storeRepo.findByNameContainingIgnoreCase(name)
                .orElse(Collections.emptyList())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<StoreLocationDTO> getStoresByAddress(String address) {
        log.info("Searching for stores with address containing: {}", address);
        return storeRepo.findByAddressContainingIgnoreCase(address)
                .orElse(Collections.emptyList())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<StoreLocationDTO> getStoresByCity(String city) {
        log.info("Searching for stores with city containing: {}", city);
        return storeRepo.findByDeliveryZipCodes_CityContainingIgnoreCase(city)
                .orElse(Collections.emptyList())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<StoreLocationDTO> getStoresByState(String state) {
        log.info("Searching for stores with state containing: {}", state);
        return storeRepo.findByDeliveryZipCodes_StateContainingIgnoreCase(state)
                .orElse(Collections.emptyList())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<StoreLocationDTO> getStoresByRadius(String radius) {
        log.info("Searching for stores with radius: {}", radius);
        int radiusValue = Integer.parseInt(radius);
        return storeRepo.findByRadius(radiusValue)
                .orElse(Collections.emptyList())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Long updateStore(Long id, StoreLocationDTO dto, Integer radius) {
        log.info("Updating store with ID: {}", id);
        StoreLocation existingStore = storeRepo.findById(id)
                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));

        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
            throw new DuplicateStoreException("Another store with the same name and address already exists.");
        }

        if (dto.getLatitude() != null && dto.getLongitude() != null) {
            Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
            if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
                throw new DuplicateStoreException("Another store with the same location already exists.");
            }
            String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
            if (countryCode == null || !US_COUNTRY_CODE.equalsIgnoreCase(countryCode)) {
                throw new InvalidLocationException("Only US-based store locations are allowed.");
            }
        }

        existingStore.setName(dto.getName());
        existingStore.setAddress(dto.getAddress());
        existingStore.setLatitude(dto.getLatitude());
        existingStore.setLongitude(dto.getLongitude());

        int effectiveRadius = (radius != null) ? radius : existingStore.getRadius();
        existingStore.setRadius(effectiveRadius);

        if (effectiveRadius > 0) {
            List<GeoZipDataDTO> newZipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), effectiveRadius);
            if (newZipData.isEmpty()) {
                throw new GeoDataFetchException("No ZIP codes found within " + effectiveRadius + " miles.");
            }

            Map<String, StoreZipCode> existingZipMap = existingStore.getDeliveryZipCodes().stream()
                    .collect(Collectors.toMap(StoreZipCode::getZipCode, Function.identity()));

            Set<String> geoZipCodes = newZipData.stream().map(GeoZipDataDTO::getZipCode).collect(Collectors.toSet());
            existingStore.getDeliveryZipCodes().removeIf(zip -> !geoZipCodes.contains(zip.getZipCode()));

            newZipData.forEach(zipDto -> {
                if (!existingZipMap.containsKey(zipDto.getZipCode())) {
                    StoreZipCode zip = new StoreZipCode();
                    zip.setZipCode(zipDto.getZipCode());
                    zip.setCity(zipDto.getCity());
                    zip.setState(zipDto.getState());
                    zip.setStore(existingStore);
                    existingStore.getDeliveryZipCodes().add(zip);
                }
            });
        } else {
            existingStore.getDeliveryZipCodes().clear();
        }

        validateBusinessHours(dto.getBusinessHours());

        Map<String, BusinessHourDTO> incoming = dto.getBusinessHours().stream()
                .collect(Collectors.toMap(b -> normDay(b.getDay()), Function.identity()));

        List<BusinessHour> hours = existingStore.getBusinessHours();
        Iterator<BusinessHour> it = hours.iterator();
        Set<String> seen = new HashSet<>();

        while (it.hasNext()) {
            BusinessHour bh = it.next();
            String key = normDay(bh.getDay());
            BusinessHourDTO in = incoming.get(key);

            if (in != null) {
                bh.setDay(capitalizeDay(in.getDay()));
                bh.setOpenTime(in.getOpenTime());
                bh.setCloseTime(in.getCloseTime());
                seen.add(key);
            } else {
                it.remove();
            }
        }

        for (Map.Entry<String, BusinessHourDTO> e : incoming.entrySet()) {
            if (!seen.contains(e.getKey())) {
                BusinessHourDTO in = e.getValue();
                BusinessHour bh = new BusinessHour();
                bh.setDay(capitalizeDay(in.getDay()));
                bh.setOpenTime(in.getOpenTime());
                bh.setCloseTime(in.getCloseTime());
                bh.setStore(existingStore);
                hours.add(bh);
            }
        }

        return storeRepo.save(existingStore).getId();
    }

    @Override
    @Transactional
    public void deleteStore(Long id) {
        StoreLocation store = storeRepo.findById(id)
                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));

        productRepo.deleteMappingsForStore(id);

        if (store.getDeliveryZipCodes() != null) store.getDeliveryZipCodes().clear();
        if (store.getBusinessHours() != null)    store.getBusinessHours().clear();
        storeRepo.save(store);

        storeRepo.delete(store);
        log.info("Store deleted with ID: {}", id);
    }

 // -------- NEW: deliverability pre-check --------

    @Override
    public DeliverabilityResponse checkDeliverability(String zip, Double lat, Double lon) {
        String zip5 = normZip(zip);
        if (zip5 == null || lat == null || lon == null) {
            return DeliverabilityResponse.notDeliverable();
        }

        List<StoreLocation> stores = storeRepo.findByDeliveryZipCodes_ZipCode(zip5)
                .orElse(Collections.emptyList());
        if (stores.isEmpty()) {
            return DeliverabilityResponse.notDeliverable();
        }

        StoreLocation nearest = null;
        double best = Double.MAX_VALUE;

        for (StoreLocation s : stores) {
            double d = haversineMiles(s.getLatitude(), s.getLongitude(), lat, lon);
            if (d < best) {
                best = d;
                nearest = s;
            }
        }

        if (nearest == null) {
            return DeliverabilityResponse.notDeliverable();
        }

        boolean ok = best <= nearest.getRadius();
        DeliverabilityResponse resp = new DeliverabilityResponse(ok);
        resp.setStoreId(nearest.getId());
        resp.setStoreName(nearest.getName());
        resp.setStoreLatitude(nearest.getLatitude());     // Double
        resp.setStoreLongitude(nearest.getLongitude());   // Double
        resp.setDistanceMiles(best);
        resp.setRadiusMiles(nearest.getRadius());
        return resp;
    }


    private double haversineMiles(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) return Double.MAX_VALUE;
        double rlat1 = Math.toRadians(lat1);
        double rlon1 = Math.toRadians(lon1);
        double rlat2 = Math.toRadians(lat2);
        double rlon2 = Math.toRadians(lon2);
        double dLat = rlat2 - rlat1;
        double dLon = rlon2 - rlon1;
        double a = Math.sin(dLat/2)*Math.sin(dLat/2)
                + Math.cos(rlat1)*Math.cos(rlat2)*Math.sin(dLon/2)*Math.sin(dLon/2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_MILES * c;
    }


 // -------- helpers --------
    private String normZip(String zip) {
        if (zip == null) return null;
        var m = java.util.regex.Pattern.compile("(\\d{5}).*").matcher(zip.trim());
        return m.matches() ? m.group(1) : zip.trim();
    }
    
    private StoreLocationDTO mapToDto(StoreLocation store) {
        StoreLocationDTO dto = new StoreLocationDTO();
        dto.setId(store.getId());
        dto.setName(store.getName());
        dto.setAddress(store.getAddress());
        dto.setLatitude(store.getLatitude());
        dto.setLongitude(store.getLongitude());
        dto.setRadius(store.getRadius());

        if (store.getDeliveryZipCodes() != null) {
            dto.setDeliveryZipCodes(store.getDeliveryZipCodes().stream().map(zip -> {
                StoreZipCodeDTO z = new StoreZipCodeDTO();
                z.setZipCode(zip.getZipCode());
                z.setCity(zip.getCity());
                z.setState(zip.getState());
                return z;
            }).collect(Collectors.toList()));
        }

        if (store.getBusinessHours() != null) {
            dto.setBusinessHours(store.getBusinessHours().stream().map(bh -> {
                BusinessHourDTO d = new BusinessHourDTO();
                d.setDay(bh.getDay());
                d.setOpenTime(bh.getOpenTime());
                d.setCloseTime(bh.getCloseTime());
                return d;
            }).collect(Collectors.toList()));
        }

        return dto;
    }

    private void validateBusinessHours(List<BusinessHourDTO> hours) {
        if (hours == null || hours.size() != 7) {
            throw new InvalidBusinessHoursException("Business hours must be provided for all 7 days.");
        }

        Set<String> requiredDays = new HashSet<>(Arrays.asList(
                "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
        ));

        Set<String> inputDays = new HashSet<>();
        for (BusinessHourDTO bhDto : hours) {
            String normalizedDay = capitalizeDay(bhDto.getDay());

            if (!inputDays.add(normalizedDay)) {
                throw new InvalidBusinessHoursException("Duplicate day found: " + normalizedDay);
            }

            String open = bhDto.getOpenTime();
            String close = bhDto.getCloseTime();

            if ((open == null || open.isBlank()) ^ (close == null || close.isBlank())) {
                throw new InvalidBusinessHoursException("Both open and close time must be provided or both must be blank for day: " + normalizedDay);
            }

            if ("00:00".equals(open) && "00:00".equals(close)) continue;

            try {
                LocalTime openTime = LocalTime.parse(open);
                LocalTime closeTime = LocalTime.parse(close);

                if (openTime.isAfter(closeTime) || openTime.equals(closeTime)) {
                    throw new InvalidBusinessHoursException("Open time must be before close time for day: " + normalizedDay);
                }
            } catch (DateTimeParseException e) {
                throw new InvalidBusinessHoursException("Invalid time format for day: " + normalizedDay);
            }
        }

        if (!inputDays.containsAll(requiredDays)) {
            requiredDays.removeAll(inputDays);
            throw new InvalidBusinessHoursException("Missing business hours for: " + String.join(", ", requiredDays));
        }
    }

    private String capitalizeDay(String day) {
        if (day == null || day.isBlank()) return day;
        return day.substring(0, 1).toUpperCase() + day.substring(1).toLowerCase();
    }

    private static String normDay(String d) {
        return d == null ? "" : d.trim().toLowerCase();
    }
}


//======================================================

//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//import com.rental.entity.*;
//import com.rental.globalexception.*;
//import com.rental.repository.ProductRepository;
//import com.rental.repository.StoreLocationRepository;
//import com.rental.service.GeoNamesClient;
//import com.rental.service.StoreService;
//import jakarta.transaction.Transactional;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import java.time.LocalTime;
//import java.time.format.DateTimeParseException;
//import java.util.*;
//import java.util.function.Function;
//import java.util.stream.Collectors;
//
//@Service
//public class StoreServiceImpl implements StoreService {
//	
//	 private static final Logger log = LoggerFactory.getLogger(StoreServiceImpl.class);
//
//    @Autowired
//    private StoreLocationRepository storeRepo;
//
//    @Autowired
//    private GeoNamesClient geoNamesClient;
//
//    private static final String US_COUNTRY_CODE = "US";
//    
//    @Autowired
//    private ProductRepository productRepo;
//
//    @Override
//    @Transactional
//    public Long addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
//        log.info("Adding new store with name: {}, address: {}", dto.getName(), dto.getAddress());
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !US_COUNTRY_CODE.equalsIgnoreCase(countryCode)) {
//            throw new InvalidLocationException("Only US-based store locations are allowed.");
//        }
//
//        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
//        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();
//
//        if (nameAddressExists || latLngExists) {
//            throw new DuplicateStoreException("A store with the same name/address or location already exists.");
//        }
//
//        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
//        if (zipData.isEmpty()) {
//            throw new GeoDataFetchException("No ZIP codes found within " + radius + " miles of this store.");
//        }
//
//        StoreLocation store = new StoreLocation();
//        store.setName(dto.getName());
//        store.setAddress(dto.getAddress());
//        store.setLatitude(dto.getLatitude());
//        store.setLongitude(dto.getLongitude());
//        store.setRadius(radius);
//
//        List<StoreZipCode> zipEntities = zipData.stream().map(z -> {
//            StoreZipCode zip = new StoreZipCode();
//            zip.setZipCode(z.getZipCode());
//            zip.setCity(z.getCity());
//            zip.setState(z.getState());
//            zip.setStore(store);
//            return zip;
//        }).collect(Collectors.toList());
//        store.setDeliveryZipCodes(zipEntities);
//
//        validateBusinessHours(dto.getBusinessHours());
//        List<BusinessHour> hours = dto.getBusinessHours().stream().map(bhDto -> {
//            BusinessHour bh = new BusinessHour();
//            bh.setDay(capitalizeDay(bhDto.getDay()));
//            bh.setOpenTime(bhDto.getOpenTime());
//            bh.setCloseTime(bhDto.getCloseTime());
//            bh.setStore(store);
//            return bh;
//        }).collect(Collectors.toList());
//        store.setBusinessHours(hours);
//
//        StoreLocation savedStore = storeRepo.save(store);
//        log.info("Store saved successfully with ID: {}", savedStore.getId());
//        return savedStore.getId();
//    }
//
//    @Override
//    public List<StoreLocationDTO> getAllStores() {
//        return storeRepo.findAll().stream()
//                .map(this::mapToDto)
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    public StoreLocationDTO getStoreById(Long id) {
//        return storeRepo.findById(id)
//                .map(this::mapToDto)
//                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));
//    }
//
//    @Override
//    @Transactional
//    public Long updateStore(Long id, StoreLocationDTO dto, Integer radius) {
//        log.info("Updating store with ID: {}", id);
//        StoreLocation existingStore = storeRepo.findById(id)
//                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));
//
//        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
//        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
//            throw new DuplicateStoreException("Another store with the same name and address already exists.");
//        }
//
//        Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
//        if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
//            throw new DuplicateStoreException("Another store with the same location already exists.");
//        }
//
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !US_COUNTRY_CODE.equalsIgnoreCase(countryCode)) {
//            throw new InvalidLocationException("Only US-based store locations are allowed.");
//        }
//
//        existingStore.setName(dto.getName());
//        existingStore.setAddress(dto.getAddress());
//        existingStore.setLatitude(dto.getLatitude());
//        existingStore.setLongitude(dto.getLongitude());
//
//        int effectiveRadius = (radius != null) ? radius : existingStore.getRadius();
//        existingStore.setRadius(effectiveRadius);
//
//        if (effectiveRadius > 0) {
//            List<GeoZipDataDTO> newZipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), effectiveRadius);
//            if (newZipData.isEmpty()) {
//                throw new GeoDataFetchException("No ZIP codes found within " + effectiveRadius + " miles.");
//            }
//
//            Map<String, StoreZipCode> existingZipMap = existingStore.getDeliveryZipCodes().stream()
//                    .collect(Collectors.toMap(StoreZipCode::getZipCode, Function.identity()));
//
//            Set<String> geoZipCodes = newZipData.stream().map(GeoZipDataDTO::getZipCode).collect(Collectors.toSet());
//            existingStore.getDeliveryZipCodes().removeIf(zip -> !geoZipCodes.contains(zip.getZipCode()));
//
//            newZipData.forEach(zipDto -> {
//                if (!existingZipMap.containsKey(zipDto.getZipCode())) {
//                    StoreZipCode zip = new StoreZipCode();
//                    zip.setZipCode(zipDto.getZipCode());
//                    zip.setCity(zipDto.getCity());
//                    zip.setState(zipDto.getState());
//                    zip.setStore(existingStore);
//                    existingStore.getDeliveryZipCodes().add(zip);
//                }
//            });
//        } else {
//            existingStore.getDeliveryZipCodes().clear();
//        }
//
////        validateBusinessHours(dto.getBusinessHours());
////
////        Map<String, BusinessHour> existingHours = existingStore.getBusinessHours().stream()
////                .collect(Collectors.toMap(bh -> bh.getDay().toLowerCase(), bh -> bh));
////
////        existingStore.getBusinessHours().clear();
////        for (BusinessHourDTO bhDto : dto.getBusinessHours()) {
////            BusinessHour bh = existingHours.getOrDefault(bhDto.getDay().toLowerCase(), new BusinessHour());
////            bh.setDay(capitalizeDay(bhDto.getDay()));
////            bh.setOpenTime(bhDto.getOpenTime());
////            bh.setCloseTime(bhDto.getCloseTime());
////            bh.setStore(existingStore);
////            existingStore.getBusinessHours().add(bh);
////        }
//        
//        validateBusinessHours(dto.getBusinessHours());
//
//     // incoming DTOs mapped by normalized day
//     Map<String, BusinessHourDTO> incoming = dto.getBusinessHours().stream()
//             .collect(Collectors.toMap(b -> normDay(b.getDay()), Function.identity()));
//
//     List<BusinessHour> hours = existingStore.getBusinessHours();
//     Iterator<BusinessHour> it = hours.iterator();
//     Set<String> seen = new HashSet<>();
//
//     // 1) update existing or remove ones not present in incoming
//     while (it.hasNext()) {
//         BusinessHour bh = it.next();
//         String key = normDay(bh.getDay());
//         BusinessHourDTO in = incoming.get(key);
//
//         if (in != null) {
//             // update in place
//             bh.setDay(capitalizeDay(in.getDay()));
//             bh.setOpenTime(in.getOpenTime());
//             bh.setCloseTime(in.getCloseTime());
//             seen.add(key);
//         } else {
//             // remove -> orphanRemoval deletes this row
//             it.remove();
//         }
//     }
//
//     // 2) add brand-new rows for days missing in existing
//     for (Map.Entry<String, BusinessHourDTO> e : incoming.entrySet()) {
//         if (!seen.contains(e.getKey())) {
//             BusinessHourDTO in = e.getValue();
//             BusinessHour bh = new BusinessHour();
//             bh.setDay(capitalizeDay(in.getDay()));
//             bh.setOpenTime(in.getOpenTime());
//             bh.setCloseTime(in.getCloseTime());
//             bh.setStore(existingStore); // owning side
//             hours.add(bh);
//         }
//     }
//
//
//       return storeRepo.save(existingStore).getId();
//    }
//
////    @Override
////    @Transactional
////    public void deleteStore(Long id) {
////        if (!storeRepo.existsById(id)) {
////            throw new StoreNotFoundException("Store not found with ID: " + id);
////        }
////        storeRepo.deleteById(id);
////        log.info("Store deleted with ID: {}", id);
////    }
//    
//    @Override
//    @Transactional
//    public void deleteStore(Long id) {
//        StoreLocation store = storeRepo.findById(id)
//            .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));
//
//        productRepo.deleteMappingsForStore(id);
//
//        if (store.getDeliveryZipCodes() != null) store.getDeliveryZipCodes().clear();
//        if (store.getBusinessHours() != null)    store.getBusinessHours().clear();
//        storeRepo.save(store);
//        
//        storeRepo.delete(store);
//        log.info("Store deleted with ID: {}", id);
//    }
//
//
//    private StoreLocationDTO mapToDto(StoreLocation store) {
//        StoreLocationDTO dto = new StoreLocationDTO();
//        dto.setId(store.getId());
//        dto.setName(store.getName());
//        dto.setAddress(store.getAddress());
//        dto.setLatitude(store.getLatitude());
//        dto.setLongitude(store.getLongitude());
//        dto.setRadius(store.getRadius());
//
//        if (store.getDeliveryZipCodes() != null) {
//            dto.setDeliveryZipCodes(store.getDeliveryZipCodes().stream().map(zip -> {
//                StoreZipCodeDTO z = new StoreZipCodeDTO();
//                z.setZipCode(zip.getZipCode());
//                z.setCity(zip.getCity());
//                z.setState(zip.getState());
//                return z;
//            }).collect(Collectors.toList()));
//        }
//
//        if (store.getBusinessHours() != null) {
//            dto.setBusinessHours(store.getBusinessHours().stream().map(bh -> {
//                BusinessHourDTO d = new BusinessHourDTO();
//                d.setDay(bh.getDay());
//                d.setOpenTime(bh.getOpenTime());
//                d.setCloseTime(bh.getCloseTime());
//                return d;
//            }).collect(Collectors.toList()));
//        }
//
//        return dto;
//    }
//
//    private void validateBusinessHours(List<BusinessHourDTO> hours) {
//        if (hours == null || hours.size() != 7) {
//            throw new InvalidBusinessHoursException("Business hours must be provided for all 7 days.");
//        }
//
//        Set<String> requiredDays = new HashSet<>(Arrays.asList(
//                "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
//        ));
//
//        Set<String> inputDays = new HashSet<>();
//        for (BusinessHourDTO bhDto : hours) {
//            String normalizedDay = capitalizeDay(bhDto.getDay());
//
//            if (!inputDays.add(normalizedDay)) {
//                throw new InvalidBusinessHoursException("Duplicate day found: " + normalizedDay);
//            }
//
//            String open = bhDto.getOpenTime();
//            String close = bhDto.getCloseTime();
//
//            if ((open == null || open.isBlank()) ^ (close == null || close.isBlank())) {
//                throw new InvalidBusinessHoursException("Both open and close time must be provided or both must be blank for day: " + normalizedDay);
//            }
//
//            if ("00:00".equals(open) && "00:00".equals(close)) continue;
//
//            try {
//                LocalTime openTime = LocalTime.parse(open);
//                LocalTime closeTime = LocalTime.parse(close);
//
//                if (openTime.isAfter(closeTime) || openTime.equals(closeTime)) {
//                    throw new InvalidBusinessHoursException("Open time must be before close time for day: " + normalizedDay);
//                }
//            } catch (DateTimeParseException e) {
//                throw new InvalidBusinessHoursException("Invalid time format for day: " + normalizedDay);
//            }
//        }
//
//        if (!inputDays.containsAll(requiredDays)) {
//            requiredDays.removeAll(inputDays);
//            throw new InvalidBusinessHoursException("Missing business hours for: " + String.join(", ", requiredDays));
//        }
//    }
//
//    private String capitalizeDay(String day) {
//        if (day == null || day.isBlank()) return day;
//        return day.substring(0, 1).toUpperCase() + day.substring(1).toLowerCase();
//    }
//    
//    private static String normDay(String d) {
//        return d == null ? "" : d.trim().toLowerCase();
//    }
//
//}
