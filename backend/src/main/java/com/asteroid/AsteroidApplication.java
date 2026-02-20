package com.asteroid;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AsteroidApplication {

    public static void main(String[] args) {
        SpringApplication.run(AsteroidApplication.class, args);
    }
}
