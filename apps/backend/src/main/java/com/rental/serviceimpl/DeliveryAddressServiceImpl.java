//package com.rental.serviceimpl;
//
//import com.rental.dto.DeliveryAddressDTO;
//import com.rental.entity.DeliveryAddress;
//import com.rental.entity.User;
//import com.rental.repository.DeliveryAddressRepository;
//import com.rental.repository.UserRepository;
//import com.rental.service.DeliveryAddressService;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//
//import java.util.List;
//
//@Service
//public class DeliveryAddressServiceImpl implements DeliveryAddressService {
//
//    @Autowired
//    private DeliveryAddressRepository deliveryRepo;
//
//    @Autowired
//    private UserRepository userRepo;
//
//    @Override
//    public ResponseEntity<String> addDeliveryAddressForUser(DeliveryAddressDTO dto) {
//        if (dto.getUserId() == null) {
//            return ResponseEntity.badRequest().body("User ID is required for logged-in users.");
//        }
//
//        User user = userRepo.findById(dto.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        DeliveryAddress address = new DeliveryAddress();
//        address.setUser(user);
//        address.setStreet(dto.getStreet());
//        address.setCity(dto.getCity());
//        address.setState(dto.getState());
//        address.setZipCode(dto.getZipCode());
//        address.setLatitude(dto.getLatitude());
//        address.setLongitude(dto.getLongitude());
//
//        deliveryRepo.save(address);
//        return new ResponseEntity<>("Delivery address added successfully for user", HttpStatus.CREATED);
//    }
//
//    @Override
//    public ResponseEntity<List<DeliveryAddress>> getAddressesByUser(Long userId) {
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found"));
//        List<DeliveryAddress> addresses = deliveryRepo.findByUser(user);
//        return new ResponseEntity<>(addresses, HttpStatus.OK);
//    }
//
//    @Override
//    public ResponseEntity<String> addDeliveryAddressForGuest(DeliveryAddressDTO dto) {
//        if (dto.getSessionId() == null || dto.getSessionId().isBlank()) {
//            return ResponseEntity.badRequest().body("Session ID is required for guest users.");
//        }
//
//        DeliveryAddress address = new DeliveryAddress();
//        address.setSessionId(dto.getSessionId());
//        address.setStreet(dto.getStreet());
//        address.setCity(dto.getCity());
//        address.setState(dto.getState());
//        address.setZipCode(dto.getZipCode());
//        address.setLatitude(dto.getLatitude());
//        address.setLongitude(dto.getLongitude());
//
//        deliveryRepo.save(address);
//        return new ResponseEntity<>("Delivery address added successfully for guest", HttpStatus.CREATED);
//    }
//
//    @Override
//    public ResponseEntity<DeliveryAddress> getAddressBySessionId(String sessionId) {
//        DeliveryAddress address = deliveryRepo.findTopBySessionIdOrderByIdDesc(sessionId)
//                .orElseThrow(() -> new RuntimeException("No address found for sessionId: " + sessionId));
//        return new ResponseEntity<>(address, HttpStatus.OK);
//    }
//}


 package com.rental.serviceimpl;

import com.rental.dto.DeliveryAddressDTO;
import com.rental.entity.DeliveryAddress;
import com.rental.entity.StoreLocation;
import com.rental.entity.User;
import com.rental.repository.DeliveryAddressRepository;
import com.rental.repository.StoreLocationRepository;
import com.rental.repository.UserRepository;
import com.rental.service.DeliveryAddressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DeliveryAddressServiceImpl implements DeliveryAddressService {

    @Autowired
    private DeliveryAddressRepository deliveryAddressRepo;

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private StoreLocationRepository storeLocationRepo;

    private static final double EARTH_RADIUS_MILES = 3958.8;
    private static final double DELIVERY_RADIUS_MILES = 20.0;

    @Override
    public ResponseEntity<String> addDeliveryAddressForUser(DeliveryAddressDTO dto) {
        User user = userRepo.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (dto.getLatitude() == null || dto.getLongitude() == null) {
            return ResponseEntity.badRequest().body("Latitude and Longitude are required for delivery address.");
        }

        // Check if the address is deliverable before adding
        if (!isDeliverable(dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Address is outside the delivery range of any store.");
        }

        DeliveryAddress address = mapDtoToEntity(dto);
        address.setUser(user); // Associate with the user
        address.setSessionId(null); // Ensure no session ID for user addresses

        deliveryAddressRepo.save(address);
        return new ResponseEntity<>("Delivery address added for user", HttpStatus.CREATED);
    }

    @Override
    public ResponseEntity<?> getAddressesByUser(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        List<DeliveryAddress> addresses = deliveryAddressRepo.findByUser(user);
        List<DeliveryAddressDTO> dtos = addresses.stream()
                .map(this::mapEntityToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @Override
    public ResponseEntity<String> addDeliveryAddressForGuest(DeliveryAddressDTO dto) {
        if (dto.getSessionId() == null || dto.getSessionId().isEmpty()) {
            return ResponseEntity.badRequest().body("Session ID is required for guest address");
        }
        if (dto.getLatitude() == null || dto.getLongitude() == null) {
            return ResponseEntity.badRequest().body("Latitude and Longitude are required for delivery address.");
        }

        // Check if the address is deliverable before adding
        if (!isDeliverable(dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Address is outside the delivery range of any store.");
        }

        DeliveryAddress address = mapDtoToEntity(dto);
        address.setSessionId(dto.getSessionId()); // Associate with the session
        address.setUser(null); // Ensure no user for guest addresses

        deliveryAddressRepo.save(address);
        return new ResponseEntity<>("Delivery address added for guest", HttpStatus.CREATED);
    }

    @Override
    public ResponseEntity<?> getAddressBySessionId(String sessionId) {
        List<DeliveryAddress> addresses = deliveryAddressRepo.findBySessionId(sessionId);
        List<DeliveryAddressDTO> dtos = addresses.stream()
                .map(this::mapEntityToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    /**
     * Checks if a given latitude and longitude is within a 20-mile radius of any active store.
     * This uses the Haversine formula for distance calculation.
     *
     * Haversine Formula:
     * a = sin^2(delta_phi/2) + cos(phi1) * cos(phi2) * sin^2(delta_lambda/2)
     * c = 2 * atan2(sqrt(a), sqrt(1-a))
     * d = R * c
     *
     * Where:
     * phi is latitude, lambda is longitude
     * R is the Earth's radius (mean radius = 3,958.8 miles)
     * delta_phi is the difference in latitude
     * delta_lambda is the difference in longitude
     *
     * @param lat The latitude of the delivery address.
     * @param lon The longitude of the delivery address.
     * @return True if deliverable, false otherwise.
     */
    @Override
    public boolean isDeliverable(BigDecimal lat, BigDecimal lon) {
        List<StoreLocation> stores = storeLocationRepo.findAll(); // Get all store locations

        if (stores.isEmpty()) {
            // No stores configured, cannot determine deliverability
            System.err.println("No store locations found to calculate delivery distance.");
            return false;
        }

        // Convert BigDecimal to double for calculation
        double deliveryLat = Math.toRadians(lat.doubleValue());
        double deliveryLon = Math.toRadians(lon.doubleValue());

        for (StoreLocation store : stores) {
            if (store.getLatitude() == null || store.getLongitude() == null) {
                System.err.println("Store ID " + store.getId() + " has null latitude or longitude. Skipping.");
                continue;
            }

            double storeLat = Math.toRadians(store.getLatitude().doubleValue());
            double storeLon = Math.toRadians(store.getLongitude().doubleValue());

            double dLat = deliveryLat - storeLat;
            double dLon = deliveryLon - storeLon;

            double a = Math.pow(Math.sin(dLat / 2), 2) +
                       Math.cos(storeLat) * Math.cos(deliveryLat) *
                       Math.pow(Math.sin(dLon / 2), 2);

            double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

            double distance = EARTH_RADIUS_MILES * c; // Distance in miles

            if (distance <= DELIVERY_RADIUS_MILES) {
                return true; // Found at least one store within delivery radius
            }
        }
        return false; // No store found within delivery radius
    }

    @Override
    public ResponseEntity<String> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto) {
        Optional<DeliveryAddress> optionalAddress = deliveryAddressRepo.findById(addressId);
        if (optionalAddress.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Delivery address not found");
        }

        DeliveryAddress existingAddress = optionalAddress.get();

        // Update fields
        existingAddress.setStreet(dto.getStreet());
        existingAddress.setCity(dto.getCity());
        existingAddress.setState(dto.getState());
        existingAddress.setZipCode(dto.getZipCode());

        if (dto.getLatitude() == null || dto.getLongitude() == null) {
            return ResponseEntity.badRequest().body("Latitude and Longitude are required for delivery address.");
        }
        existingAddress.setLatitude(dto.getLatitude());
        existingAddress.setLongitude(dto.getLongitude());

        // Re-check deliverability after update
        if (!isDeliverable(existingAddress.getLatitude(), existingAddress.getLongitude())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Updated address is outside the delivery range of any store.");
        }

        deliveryAddressRepo.save(existingAddress);
        return ResponseEntity.ok("Delivery address updated successfully");
    }

    @Override
    public ResponseEntity<String> deleteDeliveryAddress(Long addressId) {
        if (!deliveryAddressRepo.existsById(addressId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Delivery address not found");
        }
        deliveryAddressRepo.deleteById(addressId);
        return ResponseEntity.ok("Delivery address deleted successfully");
    }

    /**
     * Maps a DeliveryAddressDTO to a DeliveryAddress entity.
     * @param dto The DeliveryAddressDTO.
     * @return A DeliveryAddress entity.
     */
    private DeliveryAddress mapDtoToEntity(DeliveryAddressDTO dto) {
        DeliveryAddress address = new DeliveryAddress();
        address.setStreet(dto.getStreet());
        address.setCity(dto.getCity());
        address.setState(dto.getState());
        address.setZipCode(dto.getZipCode());
        address.setLatitude(dto.getLatitude());
        address.setLongitude(dto.getLongitude());
        // User and SessionId set in service methods based on context
        return address;
    }

    /**
     * Maps a DeliveryAddress entity to a DeliveryAddressDTO.
     * @param address The DeliveryAddress entity.
     * @return A DeliveryAddressDTO.
     */
    private DeliveryAddressDTO mapEntityToDto(DeliveryAddress address) {
        DeliveryAddressDTO dto = new DeliveryAddressDTO();
        dto.setId(address.getId());
        dto.setStreet(address.getStreet());
        dto.setCity(address.getCity());
        dto.setState(address.getState());
        dto.setZipCode(address.getZipCode());
        dto.setLatitude(address.getLatitude());
        dto.setLongitude(address.getLongitude());
        if (address.getUser() != null) {
            dto.setUserId(address.getUser().getId());
        }
        dto.setSessionId(address.getSessionId());
        return dto;
    }
}