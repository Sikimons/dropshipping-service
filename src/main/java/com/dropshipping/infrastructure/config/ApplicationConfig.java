package com.dropshipping.infrastructure.config;

import com.dropshipping.application.port.out.NotificationPort;
import com.dropshipping.application.port.out.OrderRepositoryPort;
import com.dropshipping.application.usecase.AcceptOrderUseCase;
import com.dropshipping.application.usecase.GetProviderOrdersUseCase;
import com.dropshipping.application.usecase.RejectOrderUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfig {

    @Bean
    public GetProviderOrdersUseCase getProviderOrdersUseCase(OrderRepositoryPort orderRepository) {
        return new GetProviderOrdersUseCase(orderRepository);
    }

    @Bean
    public AcceptOrderUseCase acceptOrderUseCase(OrderRepositoryPort orderRepository,
                                                  NotificationPort notificationPort) {
        return new AcceptOrderUseCase(orderRepository, notificationPort);
    }

    @Bean
    public RejectOrderUseCase rejectOrderUseCase(OrderRepositoryPort orderRepository,
                                                  NotificationPort notificationPort) {
        return new RejectOrderUseCase(orderRepository, notificationPort);
    }
}
