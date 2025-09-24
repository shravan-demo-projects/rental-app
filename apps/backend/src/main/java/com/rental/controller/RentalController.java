package com.rental.controller;

import com.rental.dto.*;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.entity.RentalOrderItem;
import com.rental.repository.RentalOrderItemRepository;
import com.rental.service.BarcodeService;
import com.rental.service.RentalService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@RestController
@RequestMapping("/rentals")
public class RentalController {

    @Autowired private RentalService rentalService;
    @Autowired private BarcodeService barcodeService;
    @Autowired private RentalOrderItemRepository rentalOrderItemRepo;

    @Value("${app.public-base-url:}")
    private String publicBaseUrl;

    private static final int BARCODE_WIDTH      = 1400;
    private static final int BARCODE_BAR_HEIGHT = 300;
    private static final int BARCODE_FONT_SIZE  = 28;
    private static final int BARCODE_SCALE      = 3;

    @PostMapping("/initiate")
    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid @RequestBody RentalOrderRequest request) {
        return rentalService.initiateRentalOrder(request);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<SuccessResponse> getRentalOrderById(@PathVariable Long orderId) {
        return rentalService.getRentalOrderById(orderId);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<SuccessResponse> getRentalOrdersByUser(@PathVariable Long userId) {
        return rentalService.getRentalOrdersByUser(userId);
    }

    @GetMapping("/items/{itemId}")
    public ResponseEntity<SuccessResponse> getRentalItemByItemId(@PathVariable Long itemId) {
        return rentalService.getRentalItemByItemId(itemId);
    }

    @GetMapping("/{orderId}/items/{itemId}")
    public ResponseEntity<SuccessResponse> getRentalItemByOrderAndItem(@PathVariable Long orderId, @PathVariable Long itemId) {
        return rentalService.getRentalItemByOrderAndItem(orderId,itemId);
    }

    @GetMapping("/getallorders")
    public ResponseEntity<SuccessResponse> getAllRentalOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, userName, rentalDate, returnDate);
    }

    @PutMapping("/{orderId}/items/{itemId}/cancel")
    public ResponseEntity<SuccessResponse> cancelItem(@PathVariable Long orderId, @PathVariable Long itemId){
        return rentalService.cancelOrder(orderId, itemId);
    }

    @PostMapping("/{orderId}/items/{itemId}/extend")
    public ResponseEntity<SuccessResponse> extendItem(
            @PathVariable Long orderId, @PathVariable Long itemId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newReturnDate) {
        return ResponseBuilder.build(HttpStatus.OK, "Item extended", rentalService.extendRentalItem(orderId, itemId, newReturnDate));
    }

    @PostMapping("/{orderId}/items/{itemId}/collect-balance")
    public ResponseEntity<SuccessResponse> collectBalanceAtPickupItem(@PathVariable Long orderId, @PathVariable Long itemId){
        return rentalService.collectBalanceAtPickup(orderId, itemId);
    }

    @GetMapping("/barcodes/{code}")
    public ResponseEntity<SuccessResponse> getByBarcode(@PathVariable String code) {
        return rentalService.getItemByBarcode(code);
    }

    @PostMapping("/scan/store-pickup")
    public ResponseEntity<SuccessResponse> scanStorePickup(@Valid @RequestBody BarcodeScanRequest request) {
        return rentalService.scanStorePickupByCode(request);
    }

    @PostMapping("/scan/dispatch")
    public ResponseEntity<SuccessResponse> scanDispatch(@RequestParam("code") String code) {
        return rentalService.scanDispatchByCode(code);
    }

    @PostMapping(value = "/scan/proof", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SuccessResponse> uploadProof(
            @RequestParam("code") String code,
            @RequestParam("photo") MultipartFile photo,
            @RequestParam(value="signature", required=false) MultipartFile signature) {
        return rentalService.uploadProofByCode(code, photo, signature);
    }

    @PostMapping("/scan/return")
    public ResponseEntity<SuccessResponse> scanReturn(@RequestParam("code") String code) {
        return rentalService.scanReturnByCode(code);
    }

    // ---------- Image endpoints (payload=URL, HRI=generated code) ----------

    @GetMapping(value = "/items/{itemId}/dispatch-barcode.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> dispatchBarcode(@PathVariable Long itemId,
                                                  @RequestParam(defaultValue = "1400") int ignored,
                                                  HttpServletRequest req) {
        RentalOrderItem item = rentalOrderItemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        String base = effectiveBase(req);
        String payloadUrl  = base + "/scan/dispatch/" + itemId;
        String hri = item.getDispatchBarcode(); // show the generated dispatch code
        byte[] png  = code128WithHriPng(payloadUrl, hri);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    @GetMapping(value = "/items/{itemId}/pickup-barcode.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> pickupBarcode(@PathVariable Long itemId,
                                                @RequestParam(defaultValue = "1400") int ignored,
                                                HttpServletRequest req) {
        RentalOrderItem item = rentalOrderItemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        String base = effectiveBase(req);
        String payloadUrl  = base + "/scan/pickup/" + itemId;
        String hri = item.getPickupBarcode(); // show the generated pickup code
        byte[] png  = code128WithHriPng(payloadUrl, hri);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    @GetMapping(value = "/items/{itemId}/return-barcode.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> returnBarcode(@PathVariable Long itemId,
                                                @RequestParam(defaultValue = "1400") int ignored,
                                                HttpServletRequest req) {
        RentalOrderItem item = rentalOrderItemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        String base = effectiveBase(req);
        String payloadUrl  = base + "/scan/return/" + itemId;
        String hri = item.getReturnBarcode(); // show the generated return code
        byte[] png  = code128WithHriPng(payloadUrl, hri);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    @RequestMapping(
        value = "/items/{itemId}/proof-barcode.png",
        method = { RequestMethod.GET, RequestMethod.POST },
        produces = MediaType.IMAGE_PNG_VALUE
    )
    public ResponseEntity<byte[]> proofBarcode(@PathVariable Long itemId,
                                               @RequestParam(defaultValue = "1400") int ignored,
                                               HttpServletRequest req) {
        // If you want proof to show an HRI, choose which code to show.
        // Common choice: return barcode as the HRI for consistency.
        RentalOrderItem item = rentalOrderItemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        String base = effectiveBase(req);
        String payloadUrl  = base + "/scan/proof/" + itemId;
        String hri = item.getReturnBarcode(); // or null to hide text
        byte[] png  = code128WithHriPng(payloadUrl, hri);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    private byte[] code128WithHriPng(String payloadUrl, String hri) {
        return barcodeService.toCode128PngWithText(
                payloadUrl,
                BARCODE_WIDTH,
                BARCODE_BAR_HEIGHT,
                BARCODE_FONT_SIZE,
                (hri == null ? "" : hri),
                BARCODE_SCALE
        );
    }

    private String effectiveBase(HttpServletRequest req) {
        if (publicBaseUrl != null && !publicBaseUrl.isBlank()) return publicBaseUrl;
        String host = req.getServerName();
        int port = req.getServerPort();
        String scheme = req.getScheme();
        boolean std = (scheme.equals("http") && port==80) || (scheme.equals("https") && port==443);
        return scheme + "://" + host + (std ? "" : ":"+port);
    }
}


//====================================

//package com.rental.controller;
//
//import com.rental.dto.*;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.repository.RentalOrderItemRepository;
//import com.rental.service.BarcodeService;
//import com.rental.service.RentalService;
//import jakarta.servlet.http.HttpServletRequest;
//import jakarta.validation.Valid;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.format.annotation.DateTimeFormat;
//import org.springframework.http.*;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.multipart.MultipartFile;
//import java.time.LocalDate;
//
//@RestController
//@RequestMapping("/rentals")
//public class RentalController {
//
//    @Autowired private RentalService rentalService;
//    @Autowired private BarcodeService barcodeService;
//    @Autowired private RentalOrderItemRepository rentalOrderItemRepo;
//
//    @Value("${app.public-base-url:}")
//    private String publicBaseUrl;
//
//    private static final int BARCODE_WIDTH      = 1400;
//    private static final int BARCODE_BAR_HEIGHT = 300;
//    private static final int BARCODE_FONT_SIZE  = 28;
//    private static final int BARCODE_SCALE      = 3;
//
//    @PostMapping("/initiate")
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid @RequestBody RentalOrderRequest request) {
//        return rentalService.initiateRentalOrder(request);
//    }
//
//    @GetMapping("/{orderId}")
//    public ResponseEntity<SuccessResponse> getRentalOrderById(@PathVariable Long orderId) {
//        return rentalService.getRentalOrderById(orderId);
//    }
//
//    @GetMapping("/user/{userId}")
//    public ResponseEntity<SuccessResponse> getRentalOrdersByUser(@PathVariable Long userId) {
//        return rentalService.getRentalOrdersByUser(userId);
//    }
//    
//    @GetMapping("/items/{itemId}")
//    public ResponseEntity<SuccessResponse> getRentalItemByItemId(@PathVariable Long itemId) {
//    	 return rentalService.getRentalItemByItemId(itemId);
//       }
//
//    @GetMapping("/{orderId}/items/{itemId}")
//    public ResponseEntity<SuccessResponse> getRentalItemByOrderAndItem(@PathVariable Long orderId, @PathVariable Long itemId) {
//      
//    	 return rentalService.getRentalItemByOrderAndItem(orderId,itemId);
//   }
//    
//    @GetMapping("/getallorders")
//    public ResponseEntity<SuccessResponse> getAllRentalOrders(
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(defaultValue = "id") String sortBy,
//            @RequestParam(defaultValue = "asc") String direction,
//            @RequestParam(required = false) String status,
//            @RequestParam(required = false) Long userId,
//            @RequestParam(required = false) String userName,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId,userName, rentalDate, returnDate);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/cancel")
//    public ResponseEntity<SuccessResponse> cancelItem(@PathVariable Long orderId, @PathVariable Long itemId){
//        return rentalService.cancelOrder(orderId, itemId);
//    }
//
//    @PostMapping("/{orderId}/items/{itemId}/extend")
//    public ResponseEntity<SuccessResponse> extendItem(
//            @PathVariable Long orderId, @PathVariable Long itemId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newReturnDate) {
//        return ResponseBuilder.build(HttpStatus.OK, "Item extended", rentalService.extendRentalItem(orderId, itemId, newReturnDate));
//    }
//
//    @PostMapping("/{orderId}/items/{itemId}/collect-balance")
//    public ResponseEntity<SuccessResponse> collectBalanceAtPickupItem(@PathVariable Long orderId, @PathVariable Long itemId){
//        return rentalService.collectBalanceAtPickup(orderId, itemId);
//    }
//
//    @GetMapping("/barcodes/{code}")
//    public ResponseEntity<SuccessResponse> getByBarcode(@PathVariable String code) {
//        return rentalService.getItemByBarcode(code);
//    }
//
//    @PostMapping("/scan/store-pickup")
//    public ResponseEntity<SuccessResponse> scanStorePickup(@Valid @RequestBody BarcodeScanRequest request) {
//        return rentalService.scanStorePickupByCode(request);
//    }
//    @PostMapping("/scan/dispatch")
//    public ResponseEntity<SuccessResponse> scanDispatch(@RequestParam("code") String code) {
//        return rentalService.scanDispatchByCode(code);
//    }
//    @PostMapping(value = "/scan/proof", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    public ResponseEntity<SuccessResponse> uploadProof(
//            @RequestParam("code") String code,
//            @RequestParam("photo") MultipartFile photo,
//            @RequestParam(value="signature", required=false) MultipartFile signature) {
//        return rentalService.uploadProofByCode(code, photo, signature);
//    }
//    @PostMapping("/scan/return")
//    public ResponseEntity<SuccessResponse> scanReturn(@RequestParam("code") String code) {
//        return rentalService.scanReturnByCode(code);
//    }
//
//    @GetMapping(value = "/items/{itemId}/dispatch-barcode.png", produces = MediaType.IMAGE_PNG_VALUE)
//    public ResponseEntity<byte[]> dispatchBarcode(@PathVariable Long itemId,
//                                                  @RequestParam(defaultValue = "1400") int sizeIgnored,
//                                                  HttpServletRequest req) {
//        String base = effectiveBase(req);
//        String url  = base + "/scan/dispatch/" + itemId;
//        byte[] png  = code128WithHriPng(url);
//        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
//    }
//
//    @GetMapping(value = "/items/{itemId}/pickup-barcode.png", produces = MediaType.IMAGE_PNG_VALUE)
//    public ResponseEntity<byte[]> pickupBarcode(@PathVariable Long itemId,
//                                                @RequestParam(defaultValue = "1400") int sizeIgnored,
//                                                HttpServletRequest req) {
//        rentalOrderItemRepo.findById(itemId)
//                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
//        String base = effectiveBase(req);
//        String url  = base + "/scan/pickup/" + itemId;
//        byte[] png  = code128WithHriPng(url);
//        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
//    }
//
//    @GetMapping(value = "/items/{itemId}/return-barcode.png", produces = MediaType.IMAGE_PNG_VALUE)
//    public ResponseEntity<byte[]> returnBarcode(@PathVariable Long itemId,
//                                                @RequestParam(defaultValue = "1400") int sizeIgnored,
//                                                HttpServletRequest req) {
//        rentalOrderItemRepo.findById(itemId)
//                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
//        String base = effectiveBase(req);
//        String url  = base + "/scan/return/" + itemId;
//        byte[] png  = code128WithHriPng(url);
//        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
//    }
//
//    @RequestMapping(
//        value = "/items/{itemId}/proof-barcode.png",
//        method = { RequestMethod.GET, RequestMethod.POST },
//        produces = MediaType.IMAGE_PNG_VALUE
//    )
//    public ResponseEntity<byte[]> proofBarcode(@PathVariable Long itemId,
//                                               @RequestParam(defaultValue = "1400") int sizeIgnored,
//                                               HttpServletRequest req) {
//        rentalOrderItemRepo.findById(itemId)
//                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
//        String base = effectiveBase(req);
//        String url  = base + "/scan/proof/" + itemId;
//        byte[] png  = code128WithHriPng(url);
//        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
//    }
//
//    private byte[] code128WithHriPng(String longUrl) {
//        String hri = (longUrl.length() <= 72)
//                ? longUrl
//                : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));
//        return barcodeService.toCode128PngWithText(
//                longUrl,
//                BARCODE_WIDTH,
//                BARCODE_BAR_HEIGHT,
//                BARCODE_FONT_SIZE,
//                hri,
//                BARCODE_SCALE
//        );
//    }
//
//    private String effectiveBase(HttpServletRequest req) {
//        if (publicBaseUrl != null && !publicBaseUrl.isBlank()) return publicBaseUrl;
//        String host = req.getServerName();
//        int port = req.getServerPort();
//        String scheme = req.getScheme();
//        boolean std = (scheme.equals("http") && port==80) || (scheme.equals("https") && port==443);
//        return scheme + "://" + host + (std ? "" : ":"+port);
//    }
//}