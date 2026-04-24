package com.example.rural_education_platform;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@MapperScan("com.example.rural_education_platform.mapper")
@EnableTransactionManagement
@EnableScheduling
public class RuralEducationPlatformApplication {

	public static void main(String[] args) {
		SpringApplication.run(RuralEducationPlatformApplication.class, args);
	}

}
