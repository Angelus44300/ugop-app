package org.ugop.app.infrastructure.adapter;

import org.ugop.app.application.port.RoomReservationServicePort;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

public class DefaultRoomReservationAdapter implements RoomReservationServicePort {

    private final AtomicLong reservationIds = new AtomicLong();

    @Override
    public boolean isRoomAvailable(Long roomId, LocalDate startDate, LocalDate endDate) {
        return true;
    }

    @Override
    public Long reserveRoomForActivity(
            Long roomId,
            String activityTitle,
            LocalDate startDate,
            LocalDate endDate) {
        return reservationIds.incrementAndGet();
    }
}
