package org.ugop.app.infrastructure.adapter;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.ugop.app.application.port.RoomReservationServicePort;

@Configuration
public class RoomReservationConfiguration {

    @Bean
    @ConditionalOnMissingBean(RoomReservationServicePort.class)
    public RoomReservationServicePort defaultRoomReservationAdapter() {
        return new DefaultRoomReservationAdapter();
    }
}
