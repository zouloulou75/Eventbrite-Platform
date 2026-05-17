package com.eventbrite;

import com.eventbrite.config.JwtConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan(basePackageClasses = JwtConfig.class)
public class    EventbriteApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventbriteApplication.class, args);
    }
}
