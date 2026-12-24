package com.project2.library_management.scheduler;

import com.project2.library_management.entity.BorrowRecord;
import com.project2.library_management.enums.BorrowStatus;
import com.project2.library_management.enums.NotificationType;
import com.project2.library_management.event.UserNotificationEvent;
import com.project2.library_management.repository.BorrowRecordRepository;
import com.project2.library_management.service.BorrowRecordService;
import com.project2.library_management.service.ReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
public class LibraryMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(LibraryMaintenanceScheduler.class);

    private final BorrowRecordService borrowRecordService;
    private final BorrowRecordRepository borrowRecordRepository;
    private final ReservationService reservationService;
    private final ApplicationEventPublisher eventPublisher;

    public LibraryMaintenanceScheduler(
            BorrowRecordService borrowRecordService,
            BorrowRecordRepository borrowRecordRepository,
            ReservationService reservationService,
            ApplicationEventPublisher eventPublisher) {
        this.borrowRecordService = borrowRecordService;
        this.borrowRecordRepository = borrowRecordRepository;
        this.reservationService = reservationService;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(cron = "${app.scheduling.daily-cron:0 0 8 * * *}")
    @Transactional
    public void runDailyMaintenance() {
        int overdueUpdated = processOverdueBorrows();
        int dueSoonNotified = notifyDueSoonBorrows();
        int expiredReservations = processExpiredReservations();
        log.info("Daily library maintenance finished: overdue={}, dueSoonNotified={}, expiredReservations={}",
                overdueUpdated, dueSoonNotified, expiredReservations);
    }

    public int processOverdueBorrows() {
        return borrowRecordService.updateOverdueBorrowRecords().size();
    }

    public int notifyDueSoonBorrows() {
        LocalDate today = LocalDate.now();
        LocalDate inTwoDays = today.plusDays(2);
        List<BorrowRecord> dueSoon = borrowRecordRepository
                .findByStatusAndDueDateBetween(BorrowStatus.BORROWED, today, inTwoDays);

        for (BorrowRecord record : dueSoon) {
            eventPublisher.publishEvent(new UserNotificationEvent(
                    record.getUser().getId(),
                    NotificationType.DUE_SOON,
                    record.getId(),
                    "Sách sắp đến hạn trả",
                    "Cuốn \"" + record.getBook().getTitle() + "\" (phiếu #" + record.getId()
                            + ") có hạn trả vào ngày " + record.getDueDate() + "."
            ));
        }
        return dueSoon.size();
    }

    public int processExpiredReservations() {
        return reservationService.expireReadyReservations();
    }
}
