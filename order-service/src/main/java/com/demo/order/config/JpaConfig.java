package com.demo.order.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Kept out of the main application class so that slice tests (@WebMvcTest)
 * do not try to start JPA.
 */
@Configuration
@EnableJpaRepositories(basePackages = {
        "com.demo.order.repository",
        "com.demo.order.saga"
})
public class JpaConfig {
}
