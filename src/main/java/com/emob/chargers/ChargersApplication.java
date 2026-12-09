package com.emob.chargers;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ChargersApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChargersApplication.class, args);
    }
}
