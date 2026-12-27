package com.sa.votacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class VotacionApplication {

	public static void main(String[] args) {
		SpringApplication.run(VotacionApplication.class, args);
	}

}
