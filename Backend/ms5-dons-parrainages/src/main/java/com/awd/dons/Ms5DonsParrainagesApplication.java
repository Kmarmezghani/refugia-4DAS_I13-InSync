package com.awd.dons;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients(basePackages = "com.awd.dons.client")
public class Ms5DonsParrainagesApplication {

	public static void main(String[] args) {
		SpringApplication.run(Ms5DonsParrainagesApplication.class, args);
	}

}