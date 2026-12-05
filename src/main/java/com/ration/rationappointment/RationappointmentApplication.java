package com.ration.rationappointment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RationappointmentApplication {

	public static void main(String[] args) {
		SpringApplication.run(RationappointmentApplication.class, args);
	}

}
