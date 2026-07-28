package com.example.paymentreceiver.config;

import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 * Vert.x deploys verticles by reflectively instantiating them (or via a Supplier), so
 * they are NOT Spring beans themselves. This holder lets a plain (non-Spring) Verticle
 * reach into the live ApplicationContext to fetch Spring-managed beans.
 */
@Component
public class SpringContextHolder implements ApplicationContextAware {

    private static ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        context = applicationContext;
    }

    public static <T> T getBean(Class<T> beanClass) {
        if (context == null) {
            throw new IllegalStateException("Spring ApplicationContext not yet initialized");
        }
        return context.getBean(beanClass);
    }
}
