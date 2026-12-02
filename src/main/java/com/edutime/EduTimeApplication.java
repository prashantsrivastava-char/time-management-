package com.edutime;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class EduTimeApplication {

    public static void main(String[] args) {
        SpringApplication.run(EduTimeApplication.class, args);
    }
}
