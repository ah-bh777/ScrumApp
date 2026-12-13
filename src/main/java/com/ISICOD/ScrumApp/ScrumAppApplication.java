package com.ISICOD.ScrumApp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class ScrumAppApplication {

	public static void main(String[] args) {
		SpringApplication.run(ScrumAppApplication.class, args);
	}
    
}
