package org.ugop.app.application.port;

import java.time.LocalDate;

public interface RoomReservationServicePort {

    boolean isRoomAvailable(Long roomId, LocalDate startDate, LocalDate endDate);

    Long reserveRoomForActivity(Long roomId, String activityTitle, LocalDate startDate, LocalDate endDate);
}
