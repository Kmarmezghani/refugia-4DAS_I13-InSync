package com.awd.visites;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class Ms6VisitesRendezvousApplication {

    public static void main(String[] args) {
        SpringApplication.run(Ms6VisitesRendezvousApplication.class, args);
    }

}
