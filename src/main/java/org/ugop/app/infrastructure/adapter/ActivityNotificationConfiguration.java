package org.ugop.app.infrastructure.adapter;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.ugop.app.application.port.ActivityNotificationPort;

@Configuration
public class ActivityNotificationConfiguration {

    @Bean
    @ConditionalOnMissingBean(ActivityNotificationPort.class)
    public ActivityNotificationPort defaultActivityNotificationAdapter() {
        return new DefaultActivityNotificationAdapter();
    }
}
