package com.sa.empadronamiento;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class EmpadronamientoApplication {

	public static void main(String[] args) {
		SpringApplication.run(EmpadronamientoApplication.class, args);
	}

}
