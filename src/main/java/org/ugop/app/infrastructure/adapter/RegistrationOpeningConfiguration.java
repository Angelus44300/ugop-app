package org.ugop.app.infrastructure.adapter;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.ugop.app.application.port.RegistrationOpeningPort;

@Configuration
public class RegistrationOpeningConfiguration {

    @Bean
    @ConditionalOnMissingBean(RegistrationOpeningPort.class)
    public RegistrationOpeningPort defaultRegistrationOpeningAdapter() {
        return new DefaultRegistrationOpeningAdapter();
    }
}
