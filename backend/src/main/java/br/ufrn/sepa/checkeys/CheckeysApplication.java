package br.ufrn.sepa.checkeys;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class CheckeysApplication {

	public static void main(String[] args) {
		SpringApplication.run(CheckeysApplication.class, args);
	}

}
