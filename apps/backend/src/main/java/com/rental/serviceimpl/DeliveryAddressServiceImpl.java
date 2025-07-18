//package com.rental.serviceimpl;

//
//import com.rental.dto.DeliveryAddressDTO;
//import com.rental.dto.MergeAddressRequest;
//import com.rental.dto.SuccessResponse;
//import com.rental.dto.ResponseBuilder;
//import com.rental.entity.DeliveryAddress;
//import com.rental.entity.DeliveryDistanceRate;
//import com.rental.entity.StoreLocation;
//import com.rental.entity.User;
//import com.rental.repository.DeliveryAddressRepository;
//import com.rental.repository.DeliveryDistanceRateRepository;
//import com.rental.repository.StoreLocationRepository;
//import com.rental.repository.UserRepository;
//import com.rental.service.DeliveryAddressService;
//
//import jakarta.annotation.PostConstruct;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.util.*;
//import java.util.stream.Collectors;
//
//@Service
//public class DeliveryAddressServiceImpl implements DeliveryAddressService {
//
//    @Autowired 
//    private DeliveryAddressRepository deliveryAddressRepo;
//    
//    @Autowired private UserRepository userRepo;
//    
//    @Autowired 
//    private StoreLocationRepository storeLocationRepo;
//
//    private static final double EARTH_RADIUS_MILES   = 3958.8;
//    
//    private int DELIVERY_RADIUS_MILES = 0;
//    
//    @Autowired
//    private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
//    
//    @PostConstruct
//    public void initDeliveryRadius() {
//        Optional<DeliveryDistanceRate> latest = deliveryDistanceRateRepo.findTopByOrderByMaxMilesDesc();
//        latest.ifPresent(rate -> DELIVERY_RADIUS_MILES = rate.getMaxMiles());
//    }
//
//
//
//    @Override
//    public ResponseEntity<SuccessResponse> addDeliveryAddressForUser(DeliveryAddressDTO dto) {
//
//        User user = userRepo.findById(dto.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
//                dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
//                dto.getLatitude(), dto.getLongitude(), dto.getUserId(), null);
//
//        if (dup.isPresent())
//            return ResponseBuilder.build(HttpStatus.CONFLICT,
//                    "Duplicate address already exists for the user.", null);
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Zip code, latitude, and longitude are required.", null);
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Address is outside the delivery range of any store.", null);
//
//        DeliveryAddress address = mapDtoToEntity(dto);
//        address.setUser(user);
//
//        DeliveryAddress saved = deliveryAddressRepo.save(address);
//        return ResponseBuilder.build(HttpStatus.CREATED,
//                "Delivery address added for user", toDto(saved));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAddressesByUser(Long userId) {
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        List<DeliveryAddressDTO> data = deliveryAddressRepo.findByUser(user)
//                .stream().map(this::toDto).collect(Collectors.toList());
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "User addresses retrieved", data);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> addDeliveryAddressForGuest(DeliveryAddressDTO dto) {
//
//        if (dto.getSessionId() == null || dto.getSessionId().isEmpty())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Session ID is required for guest address", null);
//
//        Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
//                dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
//                dto.getLatitude(), dto.getLongitude(), null, dto.getSessionId());
//
//        if (dup.isPresent())
//            return ResponseBuilder.build(HttpStatus.CONFLICT,
//                    "Duplicate address already exists for the guest.", null);
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Zip code, latitude, and longitude are required.", null);
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Address is outside the delivery range of any store.", null);
//
//        DeliveryAddress address = mapDtoToEntity(dto);
//        address.setSessionId(dto.getSessionId());
//
//        DeliveryAddress saved = deliveryAddressRepo.save(address);
//        return ResponseBuilder.build(HttpStatus.CREATED,
//                "Delivery address added for guest", toDto(saved));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAddressBySessionId(String sessionId) {
//        List<DeliveryAddressDTO> data = deliveryAddressRepo.findBySessionId(sessionId)
//                .stream().map(this::toDto).collect(Collectors.toList());
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Guest addresses retrieved", data);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> updateGuestDeliveryAddress(Long id, String sessionId,
//                                                                      DeliveryAddressDTO dto) {
//        DeliveryAddress existing = deliveryAddressRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Delivery address not found"));
//
//        if (!sessionId.equals(existing.getSessionId()))
//            return ResponseBuilder.build(HttpStatus.UNAUTHORIZED,
//                    "Unauthorized access to guest address", null);
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Zip code, latitude, and longitude are required.", null);
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Updated address is outside the delivery range of any store.", null);
//
//        existing.setStreet(dto.getStreet());
//        existing.setCity(dto.getCity());
//        existing.setState(dto.getState());
//        existing.setZipCode(dto.getZipCode());
//        existing.setLatitude(dto.getLatitude());
//        existing.setLongitude(dto.getLongitude());
//
//        deliveryAddressRepo.save(existing);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Guest delivery address updated successfully", toDto(existing));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> deleteGuestDeliveryAddress(Long id, String sessionId) {
//        DeliveryAddress existing = deliveryAddressRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Delivery address not found"));
//
//        if (!sessionId.equals(existing.getSessionId()))
//            return ResponseBuilder.build(HttpStatus.UNAUTHORIZED,
//                    "Unauthorized access to guest address", null);
//
//        deliveryAddressRepo.delete(existing);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Guest delivery address deleted successfully", toDto(existing));
//    }
//    
//    @Override
//    public ResponseEntity<SuccessResponse> mergeAddresses(MergeAddressRequest req) {
//
//        if (req.getSessionId() == null || req.getUserId() == null)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "User ID and Session ID are required", null);
//
//        User user = userRepo.findById(req.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        List<DeliveryAddress> guest = deliveryAddressRepo.findBySessionId(req.getSessionId());
//        List<DeliveryAddress> userAddr = deliveryAddressRepo.findByUser(user);
//
//        for (DeliveryAddress g : guest) {
//            boolean duplicate = userAddr.stream().anyMatch(u ->
//                    g.getStreet().equalsIgnoreCase(u.getStreet()) &&
//                    g.getCity().equalsIgnoreCase(u.getCity()) &&
//                    g.getState().equalsIgnoreCase(u.getState()) &&
//                    g.getZipCode().equals(u.getZipCode()) &&
//                    g.getLatitude().compareTo(u.getLatitude()) == 0 &&
//                    g.getLongitude().compareTo(u.getLongitude()) == 0);
//
//            if (!duplicate) {
//                g.setUser(user);
//                g.setSessionId(null);
//                deliveryAddressRepo.save(g);
//            }
//        }
//        deliveryAddressRepo.deleteBySessionId(req.getSessionId());
//
//        List<DeliveryAddressDTO> finalList = deliveryAddressRepo.findByUser(user)
//                .stream().map(this::toDto).toList();
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Delivery addresses merged successfully", finalList);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> updateDeliveryAddress(Long id, DeliveryAddressDTO dto) {
//
//        DeliveryAddress existing = deliveryAddressRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Delivery address not found"));
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Zip code, latitude, and longitude are required.", null);
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Updated address is outside the delivery range of any store.", null);
//
//        existing.setStreet(dto.getStreet());
//        existing.setCity(dto.getCity());
//        existing.setState(dto.getState());
//        existing.setZipCode(dto.getZipCode());
//        existing.setLatitude(dto.getLatitude());
//        existing.setLongitude(dto.getLongitude());
//
//        deliveryAddressRepo.save(existing);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Delivery address updated successfully", toDto(existing));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> deleteDeliveryAddress(Long id) {
//
//        DeliveryAddress existing = deliveryAddressRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Delivery address not found"));
//
//        deliveryAddressRepo.delete(existing);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Delivery address deleted successfully", toDto(existing));
//    }
//
//    @Override
//    public boolean isDeliverable(BigDecimal lat, BigDecimal lon) {
//        return storeLocationRepo.findAll().stream()
//                .anyMatch(store -> isWithinDeliveryRange(store, lat, lon));
//    }
//
//    private boolean isValidZipAndCoordinates(String zip, BigDecimal lat, BigDecimal lon) {
//        return zip != null && !zip.trim().isEmpty() && lat != null && lon != null;
//    }
//
//    private boolean isZipAndLocationDeliverable(String zip, BigDecimal lat, BigDecimal lon) {
//        for (StoreLocation store : storeLocationRepo.findAll()) {
//            boolean zipMatch = store.getDeliveryZipCodes().stream()
//                    .anyMatch(z -> z.getZipCode().equals(zip));
//            if (zipMatch && isWithinDeliveryRange(store, lat, lon)) return true;
//        }
//        return false;
//    }
//
//    private boolean isWithinDeliveryRange(StoreLocation s, BigDecimal lat, BigDecimal lon) {
//        if (s.getLatitude() == null || s.getLongitude() == null) return false;
//
//        double slat = Math.toRadians(s.getLatitude().doubleValue());
//        double slon = Math.toRadians(s.getLongitude().doubleValue());
//        double ulat = Math.toRadians(lat.doubleValue());
//        double ulon = Math.toRadians(lon.doubleValue());
//
//        double dLat = ulat - slat, dLon = ulon - slon;
//        double a = Math.pow(Math.sin(dLat/2),2) +
//                   Math.cos(slat) * Math.cos(ulat) * Math.pow(Math.sin(dLon/2),2);
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
//        return EARTH_RADIUS_MILES * c <= DELIVERY_RADIUS_MILES;
//    }
//
//    private DeliveryAddress mapDtoToEntity(DeliveryAddressDTO dto) {
//        DeliveryAddress e = new DeliveryAddress();
//        e.setStreet(dto.getStreet());
//        e.setCity(dto.getCity());
//        e.setState(dto.getState());
//        e.setZipCode(dto.getZipCode());
//        e.setLatitude(dto.getLatitude());
//        e.setLongitude(dto.getLongitude());
//        return e;
//    }
//    
//    private DeliveryAddressDTO toDto(DeliveryAddress e) {
//        DeliveryAddressDTO dto = new DeliveryAddressDTO();
//        dto.setId(e.getId());
//        dto.setStreet(e.getStreet());
//        dto.setCity(e.getCity());
//        dto.setState(e.getState());
//        dto.setZipCode(e.getZipCode());
//        dto.setLatitude(e.getLatitude());
//        dto.setLongitude(e.getLongitude());
//        if (e.getUser() != null) dto.setUserId(e.getUser().getId());
//        dto.setSessionId(e.getSessionId());
//        return dto;
//    }
//}


//=========================NEW==============

//
//package com.rental.serviceimpl;
//
//import com.rental.dto.DeliveryAddressDTO;
//import com.rental.dto.MergeAddressRequest;
//import com.rental.dto.SuccessResponse; 
//import com.rental.dto.ResponseBuilder; 
//import com.rental.entity.DeliveryAddress;
//import com.rental.entity.StoreLocation;
//import com.rental.entity.User;
//import com.rental.repository.DeliveryAddressRepository;
//import com.rental.repository.StoreLocationRepository;
//import com.rental.repository.UserRepository;
//import com.rental.service.DeliveryAddressService;
//import com.rental.globalexception.*;
//
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional; 
//
//import java.math.BigDecimal;
//import java.util.*;
//import java.util.stream.Collectors;
//
//@Service
//public class DeliveryAddressServiceImpl implements DeliveryAddressService {
//
//	@Autowired
//    private DeliveryAddressRepository deliveryAddressRepo;
//	
//	@Autowired
//    private UserRepository userRepo;
//	
//	@Autowired
//    private StoreLocationRepository storeLocationRepo;
//	
////	@Autowired
////    private DeliveryDistanceRateRepository deliveryDistanceRateRepo; 
//
//    private static final double EARTH_RADIUS_MILES = 3958.8;
////    private int DELIVERY_RADIUS_MILES = 0;
//
//   
//
////    @PostConstruct
////    public void initDeliveryRadius() {
////        Optional<DeliveryDistanceRate> latest = deliveryDistanceRateRepo.findTopByOrderByMaxMilesDesc();
////        DELIVERY_RADIUS_MILES = latest.map(DeliveryDistanceRate::getMaxMiles).orElse(20);
////    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> addDeliveryAddressForUser(DeliveryAddressDTO dto) {
//        User user = userRepo.findById(dto.getUserId())
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + dto.getUserId()));
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            throw new InvalidDeliveryAddressException("Zip code, latitude, and longitude are required.");
//        }
//
//        Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
//                dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
//                dto.getLatitude(), dto.getLongitude(), dto.getUserId(), null);
//
//        if (dup.isPresent()) {
//            throw new DuplicateDeliveryAddressException("Duplicate address already exists for the user.");
//        }
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            throw new InvalidDeliveryAddressException("Address is outside the delivery range of any store or the zip code is not served.");
//        }
//
//        DeliveryAddress address = mapDtoToEntity(dto);
//        address.setUser(user);
//
//        DeliveryAddress saved = deliveryAddressRepo.save(address);
//        return ResponseBuilder.build(HttpStatus.CREATED,
//                "Delivery address added for user", toDto(saved));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAddressesByUser(Long userId) {
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
//
//        List<DeliveryAddressDTO> data = deliveryAddressRepo.findByUser(user)
//                .stream().map(this::toDto).collect(Collectors.toList());
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "User addresses retrieved", data);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> addDeliveryAddressForGuest(DeliveryAddressDTO dto) {
//        if (dto.getSessionId() == null || dto.getSessionId().isEmpty()) {
//            throw new InvalidDeliveryAddressException("Session ID is required for guest address.");
//        }
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            throw new InvalidDeliveryAddressException("Zip code, latitude, and longitude are required.");
//        }
//
//        Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
//                dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
//                dto.getLatitude(), dto.getLongitude(), null, dto.getSessionId());
//
//        if (dup.isPresent()) {
//            throw new DuplicateDeliveryAddressException("Duplicate address already exists for the guest.");
//        }
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            throw new InvalidDeliveryAddressException("Address is outside the delivery range of any store or the zip code is not served.");
//        }
//
//        DeliveryAddress address = mapDtoToEntity(dto);
//        address.setSessionId(dto.getSessionId());
//
//        DeliveryAddress saved = deliveryAddressRepo.save(address);
//        return ResponseBuilder.build(HttpStatus.CREATED,
//                "Delivery address added for guest", toDto(saved));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAddressBySessionId(String sessionId) {
//        List<DeliveryAddressDTO> data = deliveryAddressRepo.findBySessionId(sessionId)
//                .stream().map(this::toDto).collect(Collectors.toList());
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Guest addresses retrieved", data);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateGuestDeliveryAddress(Long id, String sessionId,
//                                                                      DeliveryAddressDTO dto) {
//        DeliveryAddress existing = deliveryAddressRepo.findById(id)
//                .orElseThrow(() -> new DeliveryAddressNotFoundException("Delivery address not found with ID: " + id));
//
//        if (!sessionId.equals(existing.getSessionId())) {
//            throw new UnauthorizedAddressAccessException("Unauthorized access to guest address with ID: " + id);
//        }
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            throw new InvalidDeliveryAddressException("Zip code, latitude, and longitude are required.");
//        }
//
//        Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
//                dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
//                dto.getLatitude(), dto.getLongitude(), null, sessionId);
//
//        if (dup.isPresent() && !dup.get().getId().equals(id)) {
//            throw new DuplicateDeliveryAddressException("Another guest address with the same details already exists.");
//        }
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            throw new InvalidDeliveryAddressException("Updated address is outside the delivery range of any store or the zip code is not served.");
//        }
//
//        existing.setStreet(dto.getStreet());
//        existing.setCity(dto.getCity());
//        existing.setState(dto.getState());
//        existing.setZipCode(dto.getZipCode());
//        existing.setLatitude(dto.getLatitude());
//        existing.setLongitude(dto.getLongitude());
//
//        deliveryAddressRepo.save(existing);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Guest delivery address updated successfully", toDto(existing));
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> deleteGuestDeliveryAddress(Long id, String sessionId) {
//        DeliveryAddress existing = deliveryAddressRepo.findById(id)
//                .orElseThrow(() -> new DeliveryAddressNotFoundException("Delivery address not found with ID: " + id));
//
//        if (!sessionId.equals(existing.getSessionId())) {
//            throw new UnauthorizedAddressAccessException("Unauthorized access to guest address with ID: " + id);
//        }
//
//        deliveryAddressRepo.delete(existing);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Guest delivery address deleted successfully", null);
//    }
//    
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> mergeAddresses(MergeAddressRequest req) {
//        if (req.getSessionId() == null || req.getSessionId().isEmpty() || req.getUserId() == null) {
//            throw new MergeAddressException("User ID and Session ID are required for merging addresses.");
//        }
//
//        User user = userRepo.findById(req.getUserId())
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + req.getUserId()));
//
//        List<DeliveryAddress> guestAddresses = deliveryAddressRepo.findBySessionId(req.getSessionId());
//        List<DeliveryAddress> userAddresses = deliveryAddressRepo.findByUser(user);
//
//        for (DeliveryAddress guestAddress : guestAddresses) {
//            boolean duplicate = userAddresses.stream().anyMatch(userAddress ->
//                    guestAddress.getStreet().equalsIgnoreCase(userAddress.getStreet()) &&
//                    guestAddress.getCity().equalsIgnoreCase(userAddress.getCity()) &&
//                    guestAddress.getState().equalsIgnoreCase(userAddress.getState()) &&
//                    guestAddress.getZipCode().equals(userAddress.getZipCode()) &&
//                    guestAddress.getLatitude().compareTo(userAddress.getLatitude()) == 0 &&
//                    guestAddress.getLongitude().compareTo(userAddress.getLongitude()) == 0);
//
//            if (!duplicate) {
//                guestAddress.setUser(user);
//                guestAddress.setSessionId(null);
//                deliveryAddressRepo.save(guestAddress);
//            }
//        }
//        deliveryAddressRepo.deleteBySessionId(req.getSessionId());
//
//        List<DeliveryAddressDTO> finalList = deliveryAddressRepo.findByUser(user)
//                .stream().map(this::toDto).toList();
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Delivery addresses merged successfully", finalList);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateDeliveryAddress(Long id, DeliveryAddressDTO dto) {
//        DeliveryAddress existing = deliveryAddressRepo.findById(id)
//                .orElseThrow(() -> new DeliveryAddressNotFoundException("Delivery address not found with ID: " + id));
//
//        if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            throw new InvalidDeliveryAddressException("Zip code, latitude, and longitude are required.");
//        }
//
//        Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
//                dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
//                dto.getLatitude(), dto.getLongitude(), existing.getUser() != null ? existing.getUser().getId() : null, null); // Pass userId if exists
//
//        if (dup.isPresent() && !dup.get().getId().equals(id)) {
//            throw new DuplicateDeliveryAddressException("Another address with the same details already exists for this user.");
//        }
//
//        if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
//            throw new InvalidDeliveryAddressException("Updated address is outside the delivery range of any store or the zip code is not served.");
//        }
//
//        existing.setStreet(dto.getStreet());
//        existing.setCity(dto.getCity());
//        existing.setState(dto.getState());
//        existing.setZipCode(dto.getZipCode());
//        existing.setLatitude(dto.getLatitude());
//        existing.setLongitude(dto.getLongitude());
//
//        deliveryAddressRepo.save(existing);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Delivery address updated successfully", toDto(existing));
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> deleteDeliveryAddress(Long id) {
//        DeliveryAddress existing = deliveryAddressRepo.findById(id)
//                .orElseThrow(() -> new DeliveryAddressNotFoundException("Delivery address not found with ID: " + id));
//
//        deliveryAddressRepo.delete(existing);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Delivery address deleted successfully", null);
//    }
//
//    @Override
//    public boolean isDeliverable(BigDecimal lat, BigDecimal lon) {
//        return storeLocationRepo.findAll().stream()
//                .anyMatch(store -> isWithinDeliveryRange(store, lat, lon));
//    }
//
//    private boolean isValidZipAndCoordinates(String zip, BigDecimal lat, BigDecimal lon) {
//        return zip != null && !zip.trim().isEmpty() && lat != null && lon != null;
//    }
//
//    private boolean isZipAndLocationDeliverable(String zip, BigDecimal lat, BigDecimal lon) {
//        List<StoreLocation> storesWithThisZip = storeLocationRepo.findByDeliveryZipCodes_ZipCode(zip)
//                                                .orElse(Collections.emptyList());
//        
//        if (storesWithThisZip.isEmpty()) {
//            return false; 
//        }
//
//        for (StoreLocation store : storesWithThisZip) {
//            if (isWithinDeliveryRange(store, lat, lon)) {
//                return true;
//            }
//        }
//        return false;
//    }
//
//    private boolean isWithinDeliveryRange(StoreLocation s, BigDecimal lat, BigDecimal lon) {
//        if (s.getLatitude() == null || s.getLongitude() == null || s.getRadius() <0) {
//            return false;
//        }
//
//        double slat = Math.toRadians(s.getLatitude().doubleValue());
//        double slon = Math.toRadians(s.getLongitude().doubleValue());
//        double ulat = Math.toRadians(lat.doubleValue());
//        double ulon = Math.toRadians(lon.doubleValue());
//
//        double dLat = ulat - slat;
//        double dLon = ulon - slon;
//        double a = Math.pow(Math.sin(dLat / 2), 2) +
//                   Math.cos(slat) * Math.cos(ulat) * Math.pow(Math.sin(dLon / 2), 2);
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//        double distance = EARTH_RADIUS_MILES * c;
//        return distance <= s.getRadius();
//    }
//
//    private DeliveryAddress mapDtoToEntity(DeliveryAddressDTO dto) {
//        DeliveryAddress e = new DeliveryAddress();
//        e.setStreet(dto.getStreet());
//        e.setCity(dto.getCity());
//        e.setState(dto.getState());
//        e.setZipCode(dto.getZipCode());
//        e.setLatitude(dto.getLatitude());
//        e.setLongitude(dto.getLongitude());
//        return e;
//    }
//    
//    private DeliveryAddressDTO toDto(DeliveryAddress e) {
//        DeliveryAddressDTO dto = new DeliveryAddressDTO();
//        dto.setId(e.getId());
//        dto.setStreet(e.getStreet());
//        dto.setCity(e.getCity());
//        dto.setState(e.getState());
//        dto.setZipCode(e.getZipCode());
//        dto.setLatitude(e.getLatitude());
//        dto.setLongitude(e.getLongitude());
//        if (e.getUser() != null) dto.setUserId(e.getUser().getId());
//        dto.setSessionId(e.getSessionId());
//        return dto;
//    }
//}

//=============================NEW========================

package com.rental.serviceimpl;

import com.rental.dto.DeliveryAddressDTO;
import com.rental.dto.MergeAddressRequest;
import com.rental.dto.SuccessResponse;
import com.rental.dto.ResponseBuilder;
import com.rental.entity.DeliveryAddress;
import com.rental.entity.StoreLocation;
import com.rental.entity.User;
import com.rental.repository.DeliveryAddressRepository;
import com.rental.repository.StoreLocationRepository;
import com.rental.repository.UserRepository;
import com.rental.service.DeliveryAddressService;
import com.rental.globalexception.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DeliveryAddressServiceImpl implements DeliveryAddressService {

    private static final Logger logger = LoggerFactory.getLogger(DeliveryAddressServiceImpl.class);

    @Autowired
    private DeliveryAddressRepository deliveryAddressRepo;

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private StoreLocationRepository storeLocationRepo;

    private static final double EARTH_RADIUS_MILES = 3958.8;

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> addDeliveryAddressForUser(DeliveryAddressDTO dto) {
        logger.info("Entering addDeliveryAddressForUser with userId: {}", dto.getUserId());
        try {
            User user = userRepo.findById(dto.getUserId())
                    .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + dto.getUserId()));

            if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
                throw new InvalidDeliveryAddressException("Zip code, latitude, and longitude are required.");
            }

            Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
                    dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
                    dto.getLatitude(), dto.getLongitude(), dto.getUserId(), null);

            if (dup.isPresent()) {
                throw new DuplicateDeliveryAddressException("Duplicate address already exists for the user.");
            }

            if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
                throw new InvalidDeliveryAddressException("Address is outside the delivery range of any store or the zip code is not served.");
            }

            DeliveryAddress address = mapDtoToEntity(dto);
            address.setUser(user);

            DeliveryAddress saved = deliveryAddressRepo.save(address);
            logger.info("Delivery address successfully added for user: {}", dto.getUserId());
            return ResponseBuilder.build(HttpStatus.CREATED, "Delivery address added for user", toDto(saved));
        } catch (RuntimeException e) {
            logger.error("Error in addDeliveryAddressForUser: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public ResponseEntity<SuccessResponse> getAddressesByUser(Long userId) {
        logger.info("Fetching addresses for userId: {}", userId);
        try {
            User user = userRepo.findById(userId)
                    .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));

            List<DeliveryAddressDTO> data = deliveryAddressRepo.findByUser(user)
                    .stream().map(this::toDto).collect(Collectors.toList());

            return ResponseBuilder.build(HttpStatus.OK, "User addresses retrieved", data);
        } catch (RuntimeException e) {
            logger.error("Error in getAddressesByUser: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> addDeliveryAddressForGuest(DeliveryAddressDTO dto) {
        logger.info("Adding delivery address for guest sessionId: {}", dto.getSessionId());
        try {
            if (dto.getSessionId() == null || dto.getSessionId().isEmpty()) {
                throw new InvalidDeliveryAddressException("Session ID is required for guest address.");
            }

            if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
                throw new InvalidDeliveryAddressException("Zip code, latitude, and longitude are required.");
            }

            Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
                    dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
                    dto.getLatitude(), dto.getLongitude(), null, dto.getSessionId());

            if (dup.isPresent()) {
                throw new DuplicateDeliveryAddressException("Duplicate address already exists for the guest.");
            }

            if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
                throw new InvalidDeliveryAddressException("Address is outside the delivery range of any store or the zip code is not served.");
            }

            DeliveryAddress address = mapDtoToEntity(dto);
            address.setSessionId(dto.getSessionId());

            DeliveryAddress saved = deliveryAddressRepo.save(address);
            logger.info("Guest delivery address added successfully for sessionId: {}", dto.getSessionId());
            return ResponseBuilder.build(HttpStatus.CREATED, "Delivery address added for guest", toDto(saved));
        } catch (RuntimeException e) {
            logger.error("Error in addDeliveryAddressForGuest: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public ResponseEntity<SuccessResponse> getAddressBySessionId(String sessionId) {
        logger.info("Getting guest addresses for sessionId: {}", sessionId);
        try {
            List<DeliveryAddressDTO> data = deliveryAddressRepo.findBySessionId(sessionId)
                    .stream().map(this::toDto).collect(Collectors.toList());

            return ResponseBuilder.build(HttpStatus.OK, "Guest addresses retrieved", data);
        } catch (RuntimeException e) {
            logger.error("Error in getAddressBySessionId: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> updateGuestDeliveryAddress(Long id, String sessionId, DeliveryAddressDTO dto) {
        logger.info("Updating guest address with ID: {}", id);
        try {
            DeliveryAddress existing = deliveryAddressRepo.findById(id)
                    .orElseThrow(() -> new DeliveryAddressNotFoundException("Delivery address not found with ID: " + id));

            if (!sessionId.equals(existing.getSessionId())) {
                throw new UnauthorizedAddressAccessException("Unauthorized access to guest address with ID: " + id);
            }

            if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
                throw new InvalidDeliveryAddressException("Zip code, latitude, and longitude are required.");
            }

            Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
                    dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
                    dto.getLatitude(), dto.getLongitude(), null, sessionId);

            if (dup.isPresent() && !dup.get().getId().equals(id)) {
                throw new DuplicateDeliveryAddressException("Another guest address with the same details already exists.");
            }

            if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
                throw new InvalidDeliveryAddressException("Updated address is outside the delivery range.");
            }

            existing.setStreet(dto.getStreet());
            existing.setCity(dto.getCity());
            existing.setState(dto.getState());
            existing.setZipCode(dto.getZipCode());
            existing.setLatitude(dto.getLatitude());
            existing.setLongitude(dto.getLongitude());

            deliveryAddressRepo.save(existing);
            logger.info("Guest delivery address updated successfully for ID: {}", id);
            return ResponseBuilder.build(HttpStatus.OK, "Guest delivery address updated successfully", toDto(existing));
        } catch (RuntimeException e) {
            logger.error("Error in updateGuestDeliveryAddress: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> deleteGuestDeliveryAddress(Long id, String sessionId) {
        logger.info("Deleting guest address with ID: {}", id);
        try {
            DeliveryAddress existing = deliveryAddressRepo.findById(id)
                    .orElseThrow(() -> new DeliveryAddressNotFoundException("Delivery address not found with ID: " + id));

            if (!sessionId.equals(existing.getSessionId())) {
                throw new UnauthorizedAddressAccessException("Unauthorized access to guest address with ID: " + id);
            }

            deliveryAddressRepo.delete(existing);
            logger.info("Guest delivery address deleted successfully for ID: {}", id);
            return ResponseBuilder.build(HttpStatus.OK, "Guest delivery address deleted successfully", null);
        } catch (RuntimeException e) {
            logger.error("Error in deleteGuestDeliveryAddress: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> mergeAddresses(MergeAddressRequest req) {
        logger.info("Merging guest addresses for sessionId: {} with userId: {}", req.getSessionId(), req.getUserId());
        try {
            if (req.getSessionId() == null || req.getSessionId().isEmpty() || req.getUserId() == null) {
                throw new MergeAddressException("User ID and Session ID are required for merging addresses.");
            }

            User user = userRepo.findById(req.getUserId())
                    .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + req.getUserId()));

            List<DeliveryAddress> guestAddresses = deliveryAddressRepo.findBySessionId(req.getSessionId());
            List<DeliveryAddress> userAddresses = deliveryAddressRepo.findByUser(user);

            for (DeliveryAddress guestAddress : guestAddresses) {
                boolean duplicate = userAddresses.stream().anyMatch(userAddress ->
                        guestAddress.getStreet().equalsIgnoreCase(userAddress.getStreet()) &&
                                guestAddress.getCity().equalsIgnoreCase(userAddress.getCity()) &&
                                guestAddress.getState().equalsIgnoreCase(userAddress.getState()) &&
                                guestAddress.getZipCode().equals(userAddress.getZipCode()) &&
                                guestAddress.getLatitude().compareTo(userAddress.getLatitude()) == 0 &&
                                guestAddress.getLongitude().compareTo(userAddress.getLongitude()) == 0);

                if (!duplicate) {
                    guestAddress.setUser(user);
                    guestAddress.setSessionId(null);
                    deliveryAddressRepo.save(guestAddress);
                }
            }

            deliveryAddressRepo.deleteBySessionId(req.getSessionId());

            List<DeliveryAddressDTO> finalList = deliveryAddressRepo.findByUser(user)
                    .stream().map(this::toDto).toList();

            logger.info("Guest addresses merged successfully for sessionId: {}", req.getSessionId());
            return ResponseBuilder.build(HttpStatus.OK, "Delivery addresses merged successfully", finalList);
        } catch (RuntimeException e) {
            logger.error("Error in mergeAddresses: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> updateDeliveryAddress(Long id, DeliveryAddressDTO dto) {
        logger.info("Updating delivery address with ID: {}", id);
        try {
            DeliveryAddress existing = deliveryAddressRepo.findById(id)
                    .orElseThrow(() -> new DeliveryAddressNotFoundException("Delivery address not found with ID: " + id));

            if (!isValidZipAndCoordinates(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
                throw new InvalidDeliveryAddressException("Zip code, latitude, and longitude are required.");
            }

            Optional<DeliveryAddress> dup = deliveryAddressRepo.findDuplicateAddress(
                    dto.getStreet(), dto.getCity(), dto.getState(), dto.getZipCode(),
                    dto.getLatitude(), dto.getLongitude(), existing.getUser() != null ? existing.getUser().getId() : null, null);

            if (dup.isPresent() && !dup.get().getId().equals(id)) {
                throw new DuplicateDeliveryAddressException("Another address with the same details already exists.");
            }

            if (!isZipAndLocationDeliverable(dto.getZipCode(), dto.getLatitude(), dto.getLongitude())) {
                throw new InvalidDeliveryAddressException("Updated address is outside the delivery range.");
            }

            existing.setStreet(dto.getStreet());
            existing.setCity(dto.getCity());
            existing.setState(dto.getState());
            existing.setZipCode(dto.getZipCode());
            existing.setLatitude(dto.getLatitude());
            existing.setLongitude(dto.getLongitude());

            deliveryAddressRepo.save(existing);
            logger.info("Delivery address updated successfully for ID: {}", id);
            return ResponseBuilder.build(HttpStatus.OK, "Delivery address updated successfully", toDto(existing));
        } catch (RuntimeException e) {
            logger.error("Error in updateDeliveryAddress: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> deleteDeliveryAddress(Long id) {
        logger.info("Deleting delivery address with ID: {}", id);
        try {
            DeliveryAddress existing = deliveryAddressRepo.findById(id)
                    .orElseThrow(() -> new DeliveryAddressNotFoundException("Delivery address not found with ID: " + id));

            deliveryAddressRepo.delete(existing);
            logger.info("Delivery address deleted successfully for ID: {}", id);
            return ResponseBuilder.build(HttpStatus.OK, "Delivery address deleted successfully", null);
        } catch (RuntimeException e) {
            logger.error("Error in deleteDeliveryAddress: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public boolean isDeliverable(BigDecimal lat, BigDecimal lon) {
        return storeLocationRepo.findAll().stream()
                .anyMatch(store -> isWithinDeliveryRange(store, lat, lon));
    }

    // Utility methods remain unchanged below
    private boolean isValidZipAndCoordinates(String zip, BigDecimal lat, BigDecimal lon) {
        return zip != null && !zip.trim().isEmpty() && lat != null && lon != null;
    }

    private boolean isZipAndLocationDeliverable(String zip, BigDecimal lat, BigDecimal lon) {
        List<StoreLocation> storesWithThisZip = storeLocationRepo.findByDeliveryZipCodes_ZipCode(zip)
                .orElse(Collections.emptyList());

        for (StoreLocation store : storesWithThisZip) {
            if (isWithinDeliveryRange(store, lat, lon)) {
                return true;
            }
        }
        return false;
    }

    private boolean isWithinDeliveryRange(StoreLocation s, BigDecimal lat, BigDecimal lon) {
        if (s.getLatitude() == null || s.getLongitude() == null || s.getRadius() < 0) {
            return false;
        }

        double slat = Math.toRadians(s.getLatitude().doubleValue());
        double slon = Math.toRadians(s.getLongitude().doubleValue());
        double ulat = Math.toRadians(lat.doubleValue());
        double ulon = Math.toRadians(lon.doubleValue());

        double dLat = ulat - slat;
        double dLon = ulon - slon;
        double a = Math.pow(Math.sin(dLat / 2), 2) +
                Math.cos(slat) * Math.cos(ulat) * Math.pow(Math.sin(dLon / 2), 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double distance = EARTH_RADIUS_MILES * c;
        return distance <= s.getRadius();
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

