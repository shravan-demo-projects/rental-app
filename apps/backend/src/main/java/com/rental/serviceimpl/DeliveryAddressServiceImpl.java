//package com.rental.serviceimpl;
//
//import com.rental.dto.DeliveryAddressDTO;
//import com.rental.entity.DeliveryAddress;
//import com.rental.entity.StoreLocation;
//import com.rental.entity.User;
//import com.rental.repository.DeliveryAddressRepository;
//import com.rental.repository.StoreLocationRepository;
//import com.rental.repository.UserRepository;
//import com.rental.service.DeliveryAddressService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.util.List;
//import java.util.Optional;
//import java.util.stream.Collectors;
//
//@Service
//public class DeliveryAddressServiceImpl implements DeliveryAddressService {
//
//    @Autowired
//    private DeliveryAddressRepository deliveryAddressRepo;
//
//    @Autowired
//    private UserRepository userRepo;
//
//    @Autowired
//    private StoreLocationRepository storeLocationRepo;
//
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//    private static final double DELIVERY_RADIUS_MILES = 20.0;
//
//    @Override
//    public ResponseEntity<String> addDeliveryAddressForUser(DeliveryAddressDTO dto) {
//        User user = userRepo.findById(dto.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            return ResponseEntity.badRequest().body("Zip code, latitude, and longitude are required.");
//        }
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Address is outside the delivery range of any store.");
//        }
//
//        DeliveryAddress address = mapDtoToEntity(dto);
//        address.setUser(user);
//        address.setSessionId(null);
//
//        deliveryAddressRepo.save(address);
//        return new ResponseEntity<>("Delivery address added for user", HttpStatus.CREATED);
//    }
//
//    @Override
//    public ResponseEntity<?> getAddressesByUser(Long userId) {
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found"));
//        List<DeliveryAddress> addresses = deliveryAddressRepo.findByUser(user);
//        List<DeliveryAddressDTO> dtos = addresses.stream()
//                .map(this::mapEntityToDto)
//                .collect(Collectors.toList());
//        return ResponseEntity.ok(dtos);
//    }
//
//    @Override
//    public ResponseEntity<String> addDeliveryAddressForGuest(DeliveryAddressDTO dto) {
//        if (dto.getSessionId() == null || dto.getSessionId().isEmpty()) {
//            return ResponseEntity.badRequest().body("Session ID is required for guest address");
//        }
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            return ResponseEntity.badRequest().body("Zip code, latitude, and longitude are required.");
//        }
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Address is outside the delivery range of any store.");
//        }
//
//        DeliveryAddress address = mapDtoToEntity(dto);
//        address.setSessionId(dto.getSessionId());
//        address.setUser(null);
//
//        deliveryAddressRepo.save(address);
//        return new ResponseEntity<>("Delivery address added for guest", HttpStatus.CREATED);
//    }
//
//    @Override
//    public ResponseEntity<?> getAddressBySessionId(String sessionId) {
//        List<DeliveryAddress> addresses = deliveryAddressRepo.findBySessionId(sessionId);
//        List<DeliveryAddressDTO> dtos = addresses.stream()
//                .map(this::mapEntityToDto)
//                .collect(Collectors.toList());
//        return ResponseEntity.ok(dtos);
//    }
//
//    @Override
//    public ResponseEntity<String> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto) {
//        Optional<DeliveryAddress> optionalAddress = deliveryAddressRepo.findById(addressId);
//        if (optionalAddress.isEmpty()) {
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Delivery address not found");
//        }
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            return ResponseEntity.badRequest().body("Zip code, latitude, and longitude are required.");
//        }
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Updated address is outside the delivery range of any store.");
//        }
//
//        DeliveryAddress existingAddress = optionalAddress.get();
//        existingAddress.setStreet(dto.getStreet());
//        existingAddress.setCity(dto.getCity());
//        existingAddress.setState(dto.getState());
//        existingAddress.setZipCode(dto.getZipCode());
//        existingAddress.setLatitude(dto.getLatitude());
//        existingAddress.setLongitude(dto.getLongitude());
//
//        deliveryAddressRepo.save(existingAddress);
//        return ResponseEntity.ok("Delivery address updated successfully");
//    }
//
//    @Override
//    public ResponseEntity<String> deleteDeliveryAddress(Long addressId) {
//        if (!deliveryAddressRepo.existsById(addressId)) {
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Delivery address not found");
//        }
//
//        deliveryAddressRepo.deleteById(addressId);
//        return ResponseEntity.ok("Delivery address deleted successfully");
//    }
//
//    private boolean isValidZipAndCoordinates(String zipCode, BigDecimal lat, BigDecimal lon) {
//        return zipCode != null && !zipCode.trim().isEmpty()
//                && lat != null && lon != null;
//    }
//
//    private boolean isZipAndLocationDeliverable(String zipCode, BigDecimal lat, BigDecimal lon) {
//        List<StoreLocation> stores = storeLocationRepo.findAll();
//
//        for (StoreLocation store : stores) {
//            boolean zipMatch = store.getDeliveryZipCodes().stream()
//                    .anyMatch(zip -> zip.getZipCode().equals(zipCode));
//
//            if (zipMatch && isWithinDeliveryRange(store, lat, lon)) {
//                return true;
//            }
//        }
//        return false;
//    }
//
//    private boolean isWithinDeliveryRange(StoreLocation store, BigDecimal lat, BigDecimal lon) {
//        if (store.getLatitude() == null || store.getLongitude() == null) {
//            return false;
//        }
//
//        double storeLat = Math.toRadians(store.getLatitude().doubleValue());
//        double storeLon = Math.toRadians(store.getLongitude().doubleValue());
//        double userLat = Math.toRadians(lat.doubleValue());
//        double userLon = Math.toRadians(lon.doubleValue());
//
//        double dLat = userLat - storeLat;
//        double dLon = userLon - storeLon;
//
//        double a = Math.pow(Math.sin(dLat / 2), 2)
//                + Math.cos(storeLat) * Math.cos(userLat)
//                * Math.pow(Math.sin(dLon / 2), 2);
//
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//        double distance = EARTH_RADIUS_MILES * c;
//
//        return distance <= DELIVERY_RADIUS_MILES;
//    }
//
//    private DeliveryAddress mapDtoToEntity(DeliveryAddressDTO dto) {
//        DeliveryAddress address = new DeliveryAddress();
//        address.setStreet(dto.getStreet());
//        address.setCity(dto.getCity());
//        address.setState(dto.getState());
//        address.setZipCode(dto.getZipCode());
//        address.setLatitude(dto.getLatitude());
//        address.setLongitude(dto.getLongitude());
//        return address;
//    }
//
//    private DeliveryAddressDTO mapEntityToDto(DeliveryAddress address) {
//        DeliveryAddressDTO dto = new DeliveryAddressDTO();
//        dto.setId(address.getId());
//        dto.setStreet(address.getStreet());
//        dto.setCity(address.getCity());
//        dto.setState(address.getState());
//        dto.setZipCode(address.getZipCode());
//        dto.setLatitude(address.getLatitude());
//        dto.setLongitude(address.getLongitude());
//        if (address.getUser() != null) {
//            dto.setUserId(address.getUser().getId());
//        }
//        dto.setSessionId(address.getSessionId());
//        return dto;
//    }
//}
//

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
        
        Optional<DeliveryAddress> existing = deliveryAddressRepo.findDuplicateAddress(
        	    dto.getStreet(),
        	    dto.getCity(),
        	    dto.getState(),
        	    dto.getZipCode(),
        	    dto.getLatitude(),
        	    dto.getLongitude(),
        	    dto.getUserId(),
        	    null
        	);

        	if (existing.isPresent()) {
        	    return ResponseEntity.status(HttpStatus.CONFLICT).body("Duplicate address already exists for the user.");
        	}


        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.badRequest().body("Zip code, latitude, and longitude are required.");
        }

        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Address is outside the delivery range of any store.");
        }

        DeliveryAddress address = mapDtoToEntity(dto);
        address.setUser(user);
        address.setSessionId(null);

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
        
        Optional<DeliveryAddress> existing = deliveryAddressRepo.findDuplicateAddress(
        	    dto.getStreet(),
        	    dto.getCity(),
        	    dto.getState(),
        	    dto.getZipCode(),
        	    dto.getLatitude(),
        	    dto.getLongitude(),
        	    null,
        	    dto.getSessionId()
        	);

        	if (existing.isPresent()) {
        	    return ResponseEntity.status(HttpStatus.CONFLICT).body("Duplicate address already exists for the guest.");
        	}


        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.badRequest().body("Zip code, latitude, and longitude are required.");
        }

        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Address is outside the delivery range of any store.");
        }

        DeliveryAddress address = mapDtoToEntity(dto);
        address.setSessionId(dto.getSessionId());
        address.setUser(null);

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
    
    @Override
    public ResponseEntity<String> updateGuestDeliveryAddress(Long addressId, String sessionId, DeliveryAddressDTO dto) {
        Optional<DeliveryAddress> optionalAddress = deliveryAddressRepo.findById(addressId);
        if (optionalAddress.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Delivery address not found");
        }

        DeliveryAddress existingAddress = optionalAddress.get();

        if (!sessionId.equals(existingAddress.getSessionId())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized access to guest address");
        }

        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.badRequest().body("Zip code, latitude, and longitude are required.");
        }

        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Updated address is outside the delivery range of any store.");
        }

        existingAddress.setStreet(dto.getStreet());
        existingAddress.setCity(dto.getCity());
        existingAddress.setState(dto.getState());
        existingAddress.setZipCode(dto.getZipCode());
        existingAddress.setLatitude(dto.getLatitude());
        existingAddress.setLongitude(dto.getLongitude());

        deliveryAddressRepo.save(existingAddress);
        return ResponseEntity.ok("Guest delivery address updated successfully");
    }

    @Override
    public ResponseEntity<String> deleteGuestDeliveryAddress(Long addressId, String sessionId) {
        Optional<DeliveryAddress> optionalAddress = deliveryAddressRepo.findById(addressId);
        if (optionalAddress.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Delivery address not found");
        }

        DeliveryAddress existingAddress = optionalAddress.get();

        if (!sessionId.equals(existingAddress.getSessionId())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized access to guest address");
        }

        deliveryAddressRepo.deleteById(addressId);
        return ResponseEntity.ok("Guest delivery address deleted successfully");
    }


    @Override
    public ResponseEntity<String> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto) {
        Optional<DeliveryAddress> optionalAddress = deliveryAddressRepo.findById(addressId);
        if (optionalAddress.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Delivery address not found");
        }

        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.badRequest().body("Zip code, latitude, and longitude are required.");
        }

        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Updated address is outside the delivery range of any store.");
        }

        DeliveryAddress existingAddress = optionalAddress.get();
        existingAddress.setStreet(dto.getStreet());
        existingAddress.setCity(dto.getCity());
        existingAddress.setState(dto.getState());
        existingAddress.setZipCode(dto.getZipCode());
        existingAddress.setLatitude(dto.getLatitude());
        existingAddress.setLongitude(dto.getLongitude());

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
     * Public method to check if a location is deliverable. This is the method
     * that is required by the DeliveryAddressService interface and is used by
     * other services like RentalServiceImpl.
     * It checks if the location is within the delivery range of any store,
     * regardless of zip code.
     *
     * @param latitude  The latitude of the customer's address.
     * @param longitude The longitude of the customer's address.
     * @return true if the location is deliverable by at least one store, false otherwise.
     */
    @Override
    public boolean isDeliverable(BigDecimal latitude, BigDecimal longitude) {
        List<StoreLocation> stores = storeLocationRepo.findAll();

        for (StoreLocation store : stores) {
            // Check if the location is within the store's defined radius
            if (isWithinDeliveryRange(store, latitude, longitude)) {
                return true; // Found a store that can deliver
            }
        }
        return false; // No store can deliver to this location
    }

    private boolean isValidZipAndCoordinates(String zipCode, BigDecimal lat, BigDecimal lon) {
        return zipCode != null && !zipCode.trim().isEmpty()
                && lat != null && lon != null;
    }

    private boolean isZipAndLocationDeliverable(String zipCode, BigDecimal lat, BigDecimal lon) {
        List<StoreLocation> stores = storeLocationRepo.findAll();

        for (StoreLocation store : stores) {
            boolean zipMatch = store.getDeliveryZipCodes().stream()
                    .anyMatch(zip -> zip.getZipCode().equals(zipCode));

            if (zipMatch && isWithinDeliveryRange(store, lat, lon)) {
                return true;
            }
        }
        return false;
    }

    private boolean isWithinDeliveryRange(StoreLocation store, BigDecimal lat, BigDecimal lon) {
        if (store.getLatitude() == null || store.getLongitude() == null) {
            return false;
        }

        double storeLat = Math.toRadians(store.getLatitude().doubleValue());
        double storeLon = Math.toRadians(store.getLongitude().doubleValue());
        double userLat = Math.toRadians(lat.doubleValue());
        double userLon = Math.toRadians(lon.doubleValue());

        double dLat = userLat - storeLat;
        double dLon = userLon - storeLon;

        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(storeLat) * Math.cos(userLat)
                * Math.pow(Math.sin(dLon / 2), 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double distance = EARTH_RADIUS_MILES * c;

        return distance <= DELIVERY_RADIUS_MILES;
    }

    private DeliveryAddress mapDtoToEntity(DeliveryAddressDTO dto) {
        DeliveryAddress address = new DeliveryAddress();
        address.setStreet(dto.getStreet());
        address.setCity(dto.getCity());
        address.setState(dto.getState());
        address.setZipCode(dto.getZipCode());
        address.setLatitude(dto.getLatitude());
        address.setLongitude(dto.getLongitude());
        return address;
    }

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
