package com.rental.repository;

import com.rental.entity.RentalOrder;
import com.rental.entity.RentalOrderItem;
import com.rental.entity.StoreLocation;
import com.rental.enums.DeliveryOption;
import com.rental.enums.RentalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RentalOrderItemRepository extends JpaRepository<RentalOrderItem, Long> {
	
    List<RentalOrderItem> findByRentalOrder(RentalOrder order);

    List<RentalOrderItem> findByReturnDateAndItemStatusIn(LocalDate date, Collection<RentalStatus> statuses);

    List<RentalOrderItem> findByStoreLocationAndDeliveryOption(StoreLocation storeLocation, DeliveryOption deliveryOption);

    Optional<RentalOrderItem> findByDispatchBarcode(String dispatchBarcode);
    Optional<RentalOrderItem> findByPickupBarcode(String pickupBarcode);
    Optional<RentalOrderItem> findByReturnBarcode(String returnBarcode);

    default Optional<RentalOrderItem> findByAnyBarcode(String code) {
        Optional<RentalOrderItem> a = findByPickupBarcode(code);
        if (a.isPresent()) return a;
        a = findByReturnBarcode(code);
        if (a.isPresent()) return a;
        return findByDispatchBarcode(code);
    }
}
