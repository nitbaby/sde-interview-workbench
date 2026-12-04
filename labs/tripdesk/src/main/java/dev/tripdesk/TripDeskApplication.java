package dev.tripdesk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TripDeskApplication {
    public static void main(String[] args) {
        SpringApplication.run(TripDeskApplication.class, args);
    }
}
