package com.asc;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.asc.mapper")
public class AfterschoolApplication {

    public static void main(String[] args) {
        SpringApplication.run(AfterschoolApplication.class, args);
    }
}
