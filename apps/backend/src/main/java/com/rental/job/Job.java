//package com.rental.job;
//
//import com.rental.entity.RentalOrderItem;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//import com.rental.repository.RentalOrderItemRepository;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Component;
//
//import java.time.*;
//import java.util.EnumSet;
//import java.util.List;
//
//@Component
//public class Job {
//    private static final ZoneId TZ = ZoneId.of("America/New_York");
//
//    private final RentalOrderItemRepository itemRepo;
//    private final EmailService emailService;
//    private final RentalService rentalService;
//
//    public Job(RentalOrderItemRepository itemRepo, EmailService emailService, RentalService rentalService) {
//        this.itemRepo = itemRepo;
//        this.emailService = emailService;
//        this.rentalService = rentalService;
//    }
//
//    // Run hourly at minute 7 (avoid top-of-hour bursts)
//    @Scheduled(cron = "0 7 * * * *", zone = "America/New_York")
//    public void run() {
//        // 3-day reminder emails
//        LocalDate target = LocalDate.now(TZ).plusDays(3);
//        List<RentalOrderItem> items = itemRepo.findByReturnDateAndItemStatusIn(
//                target, EnumSet.of(RentalStatus.IN_RENTAL, RentalStatus.DELIVERED));
//        for (RentalOrderItem it : items) {
//            if (it.getReminder3dSentAt() != null) continue; // already sent
//            if (it.getRentalOrder()!=null && it.getRentalOrder().getUser()!=null) {
//                emailService.sendDueDateReminderEmail(it.getRentalOrder().getUser().getEmail(), it);
//                it.setReminder3dSentAt(Instant.now());
//                itemRepo.save(it);
//            }
//        }
//
//        // Fallback: auto-assign return pickup for due-tomorrow items not yet assigned
//        LocalDate autoAssignTarget = LocalDate.now(TZ).plusDays(1);
//        List<RentalOrderItem> tomorrow = itemRepo.findByReturnDateAndItemStatusIn(
//                autoAssignTarget, EnumSet.of(RentalStatus.IN_RENTAL, RentalStatus.DELIVERED));
//
//        for (RentalOrderItem it : tomorrow) {
//            if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) continue;
//            if (it.getReturnDriver() != null && it.getReturnPickupSlotLabel() != null) continue;
//
//            String code = (it.getReturnBarcode() != null) ? it.getReturnBarcode()
//                        : (it.getPickupBarcode() != null) ? it.getPickupBarcode()
//                        : it.getDispatchBarcode();
//            if (code == null || code.isBlank()) continue;
//
//            try {
//                rentalService.scheduleReturnPickupByBarcode(code, null);
//            } catch (Exception ex) {
//                // ignore and try again next hour
//            }
//        }
//    }
//}




package com.rental.job;

import com.rental.entity.RentalOrderItem;
import com.rental.enums.RentalStatus;
import com.rental.repository.RentalOrderItemRepository;
import com.rental.service.EmailService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.EnumSet;
import java.util.List;

@Component
public class Job {
    private static final ZoneId TZ = ZoneId.of("America/New_York");
    private final RentalOrderItemRepository itemRepo;
    private final EmailService emailService;

    public Job(RentalOrderItemRepository itemRepo, EmailService emailService) {
        this.itemRepo = itemRepo; this.emailService = emailService;
    }

    // Run hourly at minute 7 (avoid top-of-hour bursts)
    @Scheduled(cron = "0 7 * * * *", zone = "America/New_York")
    public void run() {
        LocalDate target = LocalDate.now(TZ).plusDays(3);
        List<RentalOrderItem> items = itemRepo.findByReturnDateAndItemStatusIn(
                target, EnumSet.of(RentalStatus.IN_RENTAL, RentalStatus.DELIVERED));
        for (RentalOrderItem it : items) {
            if (it.getReminder3dSentAt() != null) continue; // already sent
            if (it.getRentalOrder()!=null && it.getRentalOrder().getUser()!=null) {
                emailService.sendDueDateReminderEmail(it.getRentalOrder().getUser().getEmail(), it);
                it.setReminder3dSentAt(Instant.now());
                itemRepo.save(it);
            }
        }
    }
}
