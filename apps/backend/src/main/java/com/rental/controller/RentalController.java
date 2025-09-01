package com.rental.controller;

import com.rental.dto.*;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.service.BarcodeService;
import com.rental.service.RentalService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rentals")
public class RentalController {

    @Autowired private RentalService rentalService;
    @Autowired private BarcodeService barcodeService;

    // ===== Order creation & reads =====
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

    @GetMapping
    public ResponseEntity<SuccessResponse> getAllRentalOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long driverId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId, rentalDate, returnDate);
    }

    @GetMapping("/drivers/consolidated-available-slots")
    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return rentalService.getConsolidatedAvailableTimeSlots(startDate, endDate);
    }

    @GetMapping("/driver/{driverId}/available-slots-range")
    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
            @PathVariable Long driverId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return rentalService.getDriverAvailableTimeSlots(driverId, startDate, endDate);
    }

    @GetMapping("/available-timings")
    public ResponseEntity<List<Map<String, Object>>> getAvailableDriverTimings(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(rentalService.getAllDriverAvailableTimings(fromDate, toDate));
    }

    @GetMapping("/available-delivery-time-slots")
    public ResponseEntity<SuccessResponse> getAvailableDeliverySlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
        return rentalService.getAvailableDeliverySlotsForHomeDelivery(rentalDate, returnDate);
    }

    @GetMapping("/reports")
    public ResponseEntity<SuccessResponse> getReports(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String status) {
        Map<String, Object> report = rentalService.generateReport(startDate, endDate, status);
        return ResponseBuilder.build(HttpStatus.OK, "Report generated", report);
    }

    // ===== BARCODE-FIRST =====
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

    // ===== Driver live location & ETA =====
//    @PostMapping("/driver/{driverId}/location")
//    public ResponseEntity<SuccessResponse> updateDriverLocation(@PathVariable Long driverId,
//                                                                @Valid @RequestBody DriverLocationUpdateRequest req) {
//        return rentalService.updateDriverLocation(driverId, req.getLatitude(), req.getLongitude());
//    }
//
//    @GetMapping("/eta")
//    public ResponseEntity<SuccessResponse> etaForBarcode(@RequestParam("code") String code) {
//        return rentalService.computeEtaByBarcode(code);
//    }

    // ===== Admin helpers for barcodes =====
    @GetMapping(value = "/barcode.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> barcodePng(@RequestParam String code,
                                             @RequestParam(defaultValue = "CODE128") String format,
                                             @RequestParam(defaultValue = "600") int size) {
        return ResponseEntity.ok(barcodeService.toPng(code, format, size));
    }

//    @PostMapping("/admin/resend-barcode")
//    public ResponseEntity<SuccessResponse> resendBarcodeEmail(@RequestParam("code") String code,
//                                                              @RequestParam("type") String type) {
//        return rentalService.resendBarcodeEmailByCode(code, type);
//    }

    // ===== Legacy manual overrides (kept) =====
    @PutMapping("/{orderId}/items/{itemId}/dispatch") public ResponseEntity<SuccessResponse> dispatchItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.dispatch(orderId, itemId); }
    @PutMapping("/{orderId}/items/{itemId}/delivered") public ResponseEntity<SuccessResponse> markItemDelivered(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.markDelivered(orderId, itemId); }
    @PutMapping("/{orderId}/items/{itemId}/picked-up") public ResponseEntity<SuccessResponse> markItemPickedUp(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.markPickedUp(orderId, itemId); }
    @PutMapping("/{orderId}/items/{itemId}/start-rental") public ResponseEntity<SuccessResponse> startItemRental(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.startRental(orderId, itemId); }
    @PutMapping("/{orderId}/items/{itemId}/return") public ResponseEntity<SuccessResponse> returnItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.returnRental(orderId, itemId); }
    @PutMapping("/{orderId}/items/{itemId}/cancel") public ResponseEntity<SuccessResponse> cancelItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.cancelOrder(orderId, itemId); }
    @PostMapping("/{orderId}/items/{itemId}/extend") public ResponseEntity<SuccessResponse> extendItem(
            @PathVariable Long orderId, @PathVariable Long itemId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newReturnDate) {
        return ResponseBuilder.build(HttpStatus.OK, "Item extended", rentalService.extendRentalItem(orderId, itemId, newReturnDate));
    }
    @PutMapping("/{orderId}/close") public ResponseEntity<SuccessResponse> closeOrder(@PathVariable Long orderId){ rentalService.closeRentalOrder(orderId); return ResponseBuilder.build(HttpStatus.OK, "Order closed", null); }
    @PutMapping("/{orderId}/items/{itemId}/close") public ResponseEntity<SuccessResponse> closeItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.closeRentalItem(orderId, itemId); }
    @PostMapping("/{orderId}/items/{itemId}/collect-balance") public ResponseEntity<SuccessResponse> collectBalanceAtPickupItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.collectBalanceAtPickup(orderId, itemId); }
}




//package com.rental.controller;
//
//import com.rental.dto.*;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.service.BarcodeService;
//import com.rental.service.RentalService;
//import jakarta.validation.Valid;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.format.annotation.DateTimeFormat;
//import org.springframework.http.*;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.multipart.MultipartFile;
//
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//@RestController
//@RequestMapping("/rentals")
//public class RentalController {
//
//    @Autowired private RentalService rentalService;
//    @Autowired private BarcodeService barcodeService;
//
//    // ===== Order creation & reads =====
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
//    @GetMapping
//    public ResponseEntity<SuccessResponse> getAllRentalOrders(
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(defaultValue = "id") String sortBy,
//            @RequestParam(defaultValue = "asc") String direction,
//            @RequestParam(required = false) String status,
//            @RequestParam(required = false) Long userId,
//            @RequestParam(required = false) Long driverId,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId, rentalDate, returnDate);
//    }
//
//    @GetMapping("/drivers/consolidated-available-slots")
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getConsolidatedAvailableTimeSlots(startDate, endDate);
//    }
//
//    @GetMapping("/driver/{driverId}/available-slots-range")
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
//            @PathVariable Long driverId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getDriverAvailableTimeSlots(driverId, startDate, endDate);
//    }
//
//    @GetMapping("/available-timings")
//    public ResponseEntity<List<Map<String, Object>>> getAvailableDriverTimings(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
//        return ResponseEntity.ok(rentalService.getAllDriverAvailableTimings(fromDate, toDate));
//    }
//
//    @GetMapping("/available-delivery-time-slots")
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//        return rentalService.getAvailableDeliverySlotsForHomeDelivery(rentalDate, returnDate);
//    }
//
//    @GetMapping("/reports")
//    public ResponseEntity<SuccessResponse> getReports(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
//            @RequestParam(required = false) String status) {
//        Map<String, Object> report = rentalService.generateReport(startDate, endDate, status);
//        return ResponseBuilder.build(HttpStatus.OK, "Report generated", report);
//    }
//
//    // ===== BARCODE-FIRST =====
//    @GetMapping("/barcodes/{code}")
//    public ResponseEntity<SuccessResponse> getByBarcode(@PathVariable String code) {
//        return rentalService.getItemByBarcode(code);
//    }
//
//    @PostMapping("/scan/store-pickup")
//    public ResponseEntity<SuccessResponse> scanStorePickup(@Valid @RequestBody BarcodeScanRequest request) {
//        return rentalService.scanStorePickupByCode(request);
//    }
//
//    @PostMapping("/scan/dispatch")
//    public ResponseEntity<SuccessResponse> scanDispatch(@RequestParam("code") String code) {
//        return rentalService.scanDispatchByCode(code);
//    }
//
//    @PostMapping(value = "/scan/proof", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    public ResponseEntity<SuccessResponse> uploadProof(
//            @RequestParam("code") String code,
//            @RequestParam("photo") MultipartFile photo,
//            @RequestParam(value="signature", required=false) MultipartFile signature) {
//        return rentalService.uploadProofByCode(code, photo, signature);
//    }
//
//    @PostMapping("/scan/return")
//    public ResponseEntity<SuccessResponse> scanReturn(@RequestParam("code") String code) {
//        return rentalService.scanReturnByCode(code);
//    }
//
//    // ===== Driver live location & ETA =====
//    @PostMapping("/driver/{driverId}/location")
//    public ResponseEntity<SuccessResponse> updateDriverLocation(@PathVariable Long driverId,
//                                                                @Valid @RequestBody DriverLocationUpdateRequest req) {
//        return rentalService.updateDriverLocation(driverId, req.getLatitude(), req.getLongitude());
//    }
//
//    @GetMapping("/eta")
//    public ResponseEntity<SuccessResponse> etaForBarcode(@RequestParam("code") String code) {
//        return rentalService.computeEtaByBarcode(code);
//    }
//
//    // ===== Admin helpers for barcodes =====
//    @GetMapping(value = "/barcode.png", produces = MediaType.IMAGE_PNG_VALUE)
//    public ResponseEntity<byte[]> barcodePng(@RequestParam String code,
//                                             @RequestParam(defaultValue = "CODE128") String format,
//                                             @RequestParam(defaultValue = "600") int size) {
//        return ResponseEntity.ok(barcodeService.toPng(code, format, size));
//    }
//
////    @PostMapping("/admin/resend-barcode")
////    public ResponseEntity<SuccessResponse> resendBarcodeEmail(@RequestParam("code") String code,
////                                                              @RequestParam("type") String type) {
////        return rentalService.resendBarcodeEmailByCode(code, type);
////    }
//
//    // ===== Legacy manual overrides (kept) =====
//    @PutMapping("/{orderId}/items/{itemId}/dispatch") public ResponseEntity<SuccessResponse> dispatchItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.dispatch(orderId, itemId); }
//    @PutMapping("/{orderId}/items/{itemId}/delivered") public ResponseEntity<SuccessResponse> markItemDelivered(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.markDelivered(orderId, itemId); }
//    @PutMapping("/{orderId}/items/{itemId}/picked-up") public ResponseEntity<SuccessResponse> markItemPickedUp(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.markPickedUp(orderId, itemId); }
//    @PutMapping("/{orderId}/items/{itemId}/start-rental") public ResponseEntity<SuccessResponse> startItemRental(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.startRental(orderId, itemId); }
//    @PutMapping("/{orderId}/items/{itemId}/return") public ResponseEntity<SuccessResponse> returnItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.returnRental(orderId, itemId); }
//    @PutMapping("/{orderId}/items/{itemId}/cancel") public ResponseEntity<SuccessResponse> cancelItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.cancelOrder(orderId, itemId); }
//    @PostMapping("/{orderId}/items/{itemId}/extend") public ResponseEntity<SuccessResponse> extendItem(
//            @PathVariable Long orderId, @PathVariable Long itemId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newReturnDate) {
//        return ResponseBuilder.build(HttpStatus.OK, "Item extended", rentalService.extendRentalItem(orderId, itemId, newReturnDate));
//    }
//    @PutMapping("/{orderId}/close") public ResponseEntity<SuccessResponse> closeOrder(@PathVariable Long orderId){ rentalService.closeRentalOrder(orderId); return ResponseBuilder.build(HttpStatus.OK, "Order closed", null); }
//    @PutMapping("/{orderId}/items/{itemId}/close") public ResponseEntity<SuccessResponse> closeItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.closeRentalItem(orderId, itemId); }
//    @PostMapping("/{orderId}/items/{itemId}/collect-balance") public ResponseEntity<SuccessResponse> collectBalanceAtPickupItem(@PathVariable Long orderId, @PathVariable Long itemId){ return rentalService.collectBalanceAtPickup(orderId, itemId); }
//}


//=====================Keep Below one========================

//package com.rental.controller;
//
//import com.rental.dto.*;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.format.annotation.DateTimeFormat;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import jakarta.validation.Valid;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//@RestController
//@RequestMapping("/rentals")
//public class RentalController {
//
//    @Autowired
//    private RentalService rentalService;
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
//    @GetMapping
//    public ResponseEntity<SuccessResponse> getAllRentalOrders(
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(defaultValue = "id") String sortBy,
//            @RequestParam(defaultValue = "asc") String direction,
//            @RequestParam(required = false) String status,
//            @RequestParam(required = false) Long userId,
//            @RequestParam(required = false) Long driverId,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//
//        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId, rentalDate, returnDate);
//    }
//
//    @GetMapping("/drivers/consolidated-available-slots")
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getConsolidatedAvailableTimeSlots(startDate, endDate);
//    }
//
//    @GetMapping("/driver/{driverId}/available-slots-range")
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
//            @PathVariable Long driverId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getDriverAvailableTimeSlots(driverId, startDate, endDate);
//    }
//
//    @GetMapping("/available-timings")
//    public ResponseEntity<List<Map<String, Object>>> getAvailableDriverTimings(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
//        return ResponseEntity.ok(rentalService.getAllDriverAvailableTimings(fromDate, toDate));
//    }
//
//    @GetMapping("/available-delivery-time-slots")
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//        return rentalService.getAvailableDeliverySlotsForHomeDelivery(rentalDate, returnDate);
//    }
//
//    @GetMapping("/reports")
//    public ResponseEntity<SuccessResponse> getReports(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
//            @RequestParam(required = false) String status) {
//
//        Map<String, Object> report = rentalService.generateReport(startDate, endDate, status);
//        return ResponseBuilder.build(HttpStatus.OK, "Report generated", report);
//    }
//    @PutMapping("/{orderId}/items/{itemId}/dispatch")
//    public ResponseEntity<SuccessResponse> dispatchItem(@PathVariable Long orderId,
//                                                        @PathVariable Long itemId) {
//        return rentalService.dispatch(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/delivered")
//    public ResponseEntity<SuccessResponse> markItemDelivered(@PathVariable Long orderId,
//                                                             @PathVariable Long itemId) {
//        return rentalService.markDelivered(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/picked-up")
//    public ResponseEntity<SuccessResponse> markItemPickedUp(@PathVariable Long orderId,
//                                                            @PathVariable Long itemId) {
//        return rentalService.markPickedUp(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/start-rental")
//    public ResponseEntity<SuccessResponse> startItemRental(@PathVariable Long orderId,
//                                                           @PathVariable Long itemId) {
//        return rentalService.startRental(orderId, itemId);
//    }
//
//  
//    @PutMapping("/{orderId}/items/{itemId}/return")
//    public ResponseEntity<SuccessResponse> returnItem(@PathVariable Long orderId,
//                                                      @PathVariable Long itemId) {
//        return rentalService.returnRental(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/cancel")
//    public ResponseEntity<SuccessResponse> cancelItem(@PathVariable Long orderId,
//                                                      @PathVariable Long itemId) {
//        return rentalService.cancelOrder(orderId, itemId);
//    }
//    @PostMapping("/{orderId}/items/{itemId}/extend")
//    public ResponseEntity<SuccessResponse> extendItem(
//            @PathVariable Long orderId,
//            @PathVariable Long itemId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newReturnDate) {
//
//        RentalOrderDTO dto = rentalService.extendRentalItem(orderId, itemId, newReturnDate);
//        return ResponseBuilder.build(HttpStatus.OK, "Item extended", dto);
//    }
//
//    @PutMapping("/{orderId}/close")
//    public ResponseEntity<SuccessResponse> closeOrder(@PathVariable Long orderId) {
//        rentalService.closeRentalOrder(orderId);
//        return ResponseBuilder.build(HttpStatus.OK, "Order closed", null);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/close")
//    public ResponseEntity<SuccessResponse> closeItem(@PathVariable Long orderId,
//                                                     @PathVariable Long itemId) {
//        return rentalService.closeRentalItem(orderId, itemId);
//    }
//
//
//    @PostMapping("/{orderId}/items/{itemId}/collect-balance")
//    public ResponseEntity<SuccessResponse> collectBalanceAtPickupItem(@PathVariable Long orderId,
//                                                                      @PathVariable Long itemId) {
//        return rentalService.collectBalanceAtPickup(orderId, itemId);
//    }
//}


//======================================Keep above one===========


//package com.rental.controller;
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.service.RentalService;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.format.annotation.DateTimeFormat;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import jakarta.validation.Valid;
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//@RestController
//@RequestMapping("/rentals")
//public class RentalController {
//
//    @Autowired
//    private RentalService rentalService;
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
//    @GetMapping
//    public ResponseEntity<SuccessResponse> getAllRentalOrders(
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(defaultValue = "id") String sortBy,
//            @RequestParam(defaultValue = "asc") String direction,
//            @RequestParam(required = false) String status,
//            @RequestParam(required = false) Long userId,
//            @RequestParam(required = false) Long driverId,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//
//        return rentalService.getAllRentalOrders(page, size, sortBy, direction, status, userId, driverId, rentalDate, returnDate);
//    }
//
//    @GetMapping("/drivers/consolidated-available-slots")
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getConsolidatedAvailableTimeSlots(startDate, endDate);
//    }
//
//    @GetMapping("/driver/{driverId}/available-slots-range")
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(
//            @PathVariable Long driverId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
//        return rentalService.getDriverAvailableTimeSlots(driverId, startDate, endDate);
//    }
//
//
//    @PutMapping("/{orderId}/status")
//    public ResponseEntity<SuccessResponse> updateRentalOrderStatus(@PathVariable Long orderId, @RequestParam String newStatus) {
//        return rentalService.updateRentalOrderStatus(orderId, newStatus);
//    }
//
//    @GetMapping("/available-timings")
//    public ResponseEntity<List<Map<String, Object>>> getAvailableDriverTimings(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
//        return ResponseEntity.ok(rentalService.getAllDriverAvailableTimings(fromDate, toDate));
//    }
//
//    @GetMapping("/available-delivery-time-slots")
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlots(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate rentalDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate) {
//        return rentalService.getAvailableDeliverySlotsForHomeDelivery(rentalDate, returnDate);
//    }
//   
//    @GetMapping("/reports")
//    public ResponseEntity<SuccessResponse> getReports(
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
//            @RequestParam(required = false) String status) {
//
//        Map<String, Object> report = rentalService.generateReport(startDate, endDate, status);
//        return ResponseBuilder.build(
//            HttpStatus.OK,
//            "Report generated",
//            report
//        );
//    }
//
//
//    @PutMapping("/{orderId}/items/{itemId}/dispatch")
//    public ResponseEntity<SuccessResponse> dispatchItem(@PathVariable Long orderId,
//                                                        @PathVariable Long itemId) {
//        return rentalService.dispatch(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/delivered")
//    public ResponseEntity<SuccessResponse> markItemDelivered(@PathVariable Long orderId,
//                                                             @PathVariable Long itemId) {
//        return rentalService.markDelivered(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/picked-up")
//    public ResponseEntity<SuccessResponse> markItemPickedUp(@PathVariable Long orderId,
//                                                            @PathVariable Long itemId) {
//        return rentalService.markPickedUp(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/start-rental")
//    public ResponseEntity<SuccessResponse> startItemRental(@PathVariable Long orderId,
//                                                           @PathVariable Long itemId) {
//        return rentalService.startRental(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/mark-overdue")
//    public ResponseEntity<SuccessResponse> markItemOverdue(@PathVariable Long orderId,
//                                                           @PathVariable Long itemId) {
//        return rentalService.markOverdue(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/return")
//    public ResponseEntity<SuccessResponse> returnItem(@PathVariable Long orderId,
//                                                      @PathVariable Long itemId) {
//        return rentalService.returnRental(orderId, itemId);
//    }
//
//    @PutMapping("/{orderId}/items/{itemId}/cancel")
//    public ResponseEntity<SuccessResponse> cancelItem(@PathVariable Long orderId,
//                                                      @PathVariable Long itemId) {
//        return rentalService.cancelOrder(orderId, itemId);
//    }
//
//    @PostMapping("/{orderId}/extend")
//    public ResponseEntity<SuccessResponse> extendOrder(
//            @PathVariable Long orderId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newReturnDate) {
//
//        RentalOrderDTO dto = rentalService.extendRentalOrder(orderId, newReturnDate);
//        return ResponseBuilder.build(
//            HttpStatus.OK,
//            "Order extended",
//            dto
//        );
//    }
//
//    @PutMapping("/{orderId}/close")
//    public ResponseEntity<SuccessResponse> closeOrder(@PathVariable Long orderId) {
//        rentalService.closeRentalOrder(orderId);
//        return ResponseBuilder.build(
//            HttpStatus.OK,
//            "Order closed",
//            null
//        );
//    }
//    
//	@PostMapping("/items/{itemId}/assign-driver/{driverId}")
//	public ResponseEntity<SuccessResponse> assignDriverToItem(
//	        @PathVariable Long itemId,
//	        @PathVariable Long driverId) {
//	    return rentalService.assignDriverToItem(itemId, driverId);
//	}
//    
//    @PostMapping("/{orderId}/collect-balance")
//    public ResponseEntity<SuccessResponse> collectBalanceAtPickup(@PathVariable Long orderId) {
//        return rentalService.collectBalanceAtPickup(orderId);
//    }
//
//}