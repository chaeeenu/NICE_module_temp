package com.practice.nice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NiceModuleApplication {

    public static void main(String[] args) {
        SpringApplication.run(NiceModuleApplication.class, args);
    }
}
