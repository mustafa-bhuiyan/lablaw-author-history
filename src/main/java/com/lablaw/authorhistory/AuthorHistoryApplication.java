package com.lablaw.authorhistory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class AuthorHistoryApplication {

	public static void main(String[] args) {
		SpringApplication.run(AuthorHistoryApplication.class, args);
	}

}
