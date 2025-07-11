package com.rental.serviceimpl;

import com.rental.dto.DeliveryAddressDTO;
import com.rental.dto.MergeAddressRequest;
import com.rental.dto.SuccessResponse;
import com.rental.dto.ResponseBuilder;
import com.rental.entity.DeliveryAddress;
import com.rental.entity.DeliveryDistanceRate;
import com.rental.entity.StoreLocation;
import com.rental.entity.User;
import com.rental.repository.DeliveryAddressRepository;
import com.rental.repository.DeliveryDistanceRateRepository;
import com.rental.repository.StoreLocationRepository;
import com.rental.repository.UserRepository;
import com.rental.service.DeliveryAddressService;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DeliveryAddressServiceImpl implements DeliveryAddressService {

    @Autowired 
    private DeliveryAddressRepository deliveryAddressRepo;
    
    @Autowired private UserRepository userRepo;
    
    @Autowired 
    private StoreLocationRepository storeLocationRepo;

    private static final double EARTH_RADIUS_MILES   = 3958.8;
    
    private int DELIVERY_RADIUS_MILES = 0;
    
    @Autowired
    private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
    
    @PostConstruct
    public void initDeliveryRadius() {
        Optional<DeliveryDistanceRate> latest = deliveryDistanceRateRepo.findTopByOrderByMaxMilesDesc();
        latest.ifPresent(rate -> DELIVERY_RADIUS_MILES = rate.getMaxMiles());
    }



    @Override
    public ResponseEntity<SuccessResponse> addDeliveryAddressForUser(DeliveryAddressDTO dto) {

        User user = userRepo.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
                dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
                dto.getLatitude(), dto.getLongitude(), dto.getUserId(), null);

        if (dup.isPresent())
            return ResponseBuilder.build(HttpStatus.CONFLICT,
                    "Duplicate address already exists for the user.", null);

        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Zip code, latitude, and longitude are required.", null);

        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Address is outside the delivery range of any store.", null);

        DeliveryAddress address = mapDtoToEntity(dto);
        address.setUser(user);

        DeliveryAddress saved = deliveryAddressRepo.save(address);
        return ResponseBuilder.build(HttpStatus.CREATED,
                "Delivery address added for user", toDto(saved));
    }

    @Override
    public ResponseEntity<SuccessResponse> getAddressesByUser(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<DeliveryAddressDTO> data = deliveryAddressRepo.findByUser(user)
                .stream().map(this::toDto).collect(Collectors.toList());

        return ResponseBuilder.build(HttpStatus.OK,
                "User addresses retrieved", data);
    }

    @Override
    public ResponseEntity<SuccessResponse> addDeliveryAddressForGuest(DeliveryAddressDTO dto) {

        if (dto.getSessionId() == null || dto.getSessionId().isEmpty())
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Session ID is required for guest address", null);

        Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
                dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
                dto.getLatitude(), dto.getLongitude(), null, dto.getSessionId());

        if (dup.isPresent())
            return ResponseBuilder.build(HttpStatus.CONFLICT,
                    "Duplicate address already exists for the guest.", null);

        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Zip code, latitude, and longitude are required.", null);

        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Address is outside the delivery range of any store.", null);

        DeliveryAddress address = mapDtoToEntity(dto);
        address.setSessionId(dto.getSessionId());

        DeliveryAddress saved = deliveryAddressRepo.save(address);
        return ResponseBuilder.build(HttpStatus.CREATED,
                "Delivery address added for guest", toDto(saved));
    }

    @Override
    public ResponseEntity<SuccessResponse> getAddressBySessionId(String sessionId) {
        List<DeliveryAddressDTO> data = deliveryAddressRepo.findBySessionId(sessionId)
                .stream().map(this::toDto).collect(Collectors.toList());

        return ResponseBuilder.build(HttpStatus.OK,
                "Guest addresses retrieved", data);
    }

    @Override
    public ResponseEntity<SuccessResponse> updateGuestDeliveryAddress(Long id, String sessionId,
                                                                      DeliveryAddressDTO dto) {
        DeliveryAddress existing = deliveryAddressRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Delivery address not found"));

        if (!sessionId.equals(existing.getSessionId()))
            return ResponseBuilder.build(HttpStatus.UNAUTHORIZED,
                    "Unauthorized access to guest address", null);

        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Zip code, latitude, and longitude are required.", null);

        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Updated address is outside the delivery range of any store.", null);

        existing.setStreet(dto.getStreet());
        existing.setCity(dto.getCity());
        existing.setState(dto.getState());
        existing.setZipCode(dto.getZipCode());
        existing.setLatitude(dto.getLatitude());
        existing.setLongitude(dto.getLongitude());

        deliveryAddressRepo.save(existing);
        return ResponseBuilder.build(HttpStatus.OK,
                "Guest delivery address updated successfully", toDto(existing));
    }

    @Override
    public ResponseEntity<SuccessResponse> deleteGuestDeliveryAddress(Long id, String sessionId) {
        DeliveryAddress existing = deliveryAddressRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Delivery address not found"));

        if (!sessionId.equals(existing.getSessionId()))
            return ResponseBuilder.build(HttpStatus.UNAUTHORIZED,
                    "Unauthorized access to guest address", null);

        deliveryAddressRepo.delete(existing);
        return ResponseBuilder.build(HttpStatus.OK,
                "Guest delivery address deleted successfully", toDto(existing));
    }
    
    @Override
    public ResponseEntity<SuccessResponse> mergeAddresses(MergeAddressRequest req) {

        if (req.getSessionId() == null || req.getUserId() == null)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "User ID and Session ID are required", null);

        User user = userRepo.findById(req.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<DeliveryAddress> guest = deliveryAddressRepo.findBySessionId(req.getSessionId());
        List<DeliveryAddress> userAddr = deliveryAddressRepo.findByUser(user);

        for (DeliveryAddress g : guest) {
            boolean duplicate = userAddr.stream().anyMatch(u ->
                    g.getStreet().equalsIgnoreCase(u.getStreet()) &&
                    g.getCity().equalsIgnoreCase(u.getCity()) &&
                    g.getState().equalsIgnoreCase(u.getState()) &&
                    g.getZipCode().equals(u.getZipCode()) &&
                    g.getLatitude().compareTo(u.getLatitude()) == 0 &&
                    g.getLongitude().compareTo(u.getLongitude()) == 0);

            if (!duplicate) {
                g.setUser(user);
                g.setSessionId(null);
                deliveryAddressRepo.save(g);
            }
        }
        deliveryAddressRepo.deleteBySessionId(req.getSessionId());

        List<DeliveryAddressDTO> finalList = deliveryAddressRepo.findByUser(user)
                .stream().map(this::toDto).toList();

        return ResponseBuilder.build(HttpStatus.OK,
                "Delivery addresses merged successfully", finalList);
    }

    @Override
    public ResponseEntity<SuccessResponse> updateDeliveryAddress(Long id, DeliveryAddressDTO dto) {

        DeliveryAddress existing = deliveryAddressRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Delivery address not found"));

        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Zip code, latitude, and longitude are required.", null);

        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Updated address is outside the delivery range of any store.", null);

        existing.setStreet(dto.getStreet());
        existing.setCity(dto.getCity());
        existing.setState(dto.getState());
        existing.setZipCode(dto.getZipCode());
        existing.setLatitude(dto.getLatitude());
        existing.setLongitude(dto.getLongitude());

        deliveryAddressRepo.save(existing);
        return ResponseBuilder.build(HttpStatus.OK,
                "Delivery address updated successfully", toDto(existing));
    }

    @Override
    public ResponseEntity<SuccessResponse> deleteDeliveryAddress(Long id) {

        DeliveryAddress existing = deliveryAddressRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Delivery address not found"));

        deliveryAddressRepo.delete(existing);
        return ResponseBuilder.build(HttpStatus.OK,
                "Delivery address deleted successfully", toDto(existing));
    }

    @Override
    public boolean isDeliverable(BigDecimal lat, BigDecimal lon) {
        return storeLocationRepo.findAll().stream()
                .anyMatch(store -> isWithinDeliveryRange(store, lat, lon));
    }

    private boolean isValidZipAndCoordinates(String zip, BigDecimal lat, BigDecimal lon) {
        return zip != null && !zip.trim().isEmpty() && lat != null && lon != null;
    }

    private boolean isZipAndLocationDeliverable(String zip, BigDecimal lat, BigDecimal lon) {
        for (StoreLocation store : storeLocationRepo.findAll()) {
            boolean zipMatch = store.getDeliveryZipCodes().stream()
                    .anyMatch(z -> z.getZipCode().equals(zip));
            if (zipMatch && isWithinDeliveryRange(store, lat, lon)) return true;
        }
        return false;
    }

    private boolean isWithinDeliveryRange(StoreLocation s, BigDecimal lat, BigDecimal lon) {
        if (s.getLatitude() == null || s.getLongitude() == null) return false;

        double slat = Math.toRadians(s.getLatitude().doubleValue());
        double slon = Math.toRadians(s.getLongitude().doubleValue());
        double ulat = Math.toRadians(lat.doubleValue());
        double ulon = Math.toRadians(lon.doubleValue());

        double dLat = ulat - slat, dLon = ulon - slon;
        double a = Math.pow(Math.sin(dLat/2),2) +
                   Math.cos(slat) * Math.cos(ulat) * Math.pow(Math.sin(dLon/2),2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
        return EARTH_RADIUS_MILES * c <= DELIVERY_RADIUS_MILES;
    }

    private DeliveryAddress mapDtoToEntity(DeliveryAddressDTO dto) {
        DeliveryAddress e = new DeliveryAddress();
        e.setStreet(dto.getStreet());
        e.setCity(dto.getCity());
        e.setState(dto.getState());
        e.setZipCode(dto.getZipCode());
        e.setLatitude(dto.getLatitude());
        e.setLongitude(dto.getLongitude());
        return e;
    }
    
    private DeliveryAddressDTO toDto(DeliveryAddress e) {
        DeliveryAddressDTO dto = new DeliveryAddressDTO();
        dto.setId(e.getId());
        dto.setStreet(e.getStreet());
        dto.setCity(e.getCity());
        dto.setState(e.getState());
        dto.setZipCode(e.getZipCode());
        dto.setLatitude(e.getLatitude());
        dto.setLongitude(e.getLongitude());
        if (e.getUser() != null) dto.setUserId(e.getUser().getId());
        dto.setSessionId(e.getSessionId());
        return dto;
    }
}
