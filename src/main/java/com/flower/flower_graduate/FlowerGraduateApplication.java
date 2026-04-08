package com.flower.flower_graduate;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.flower.flower_graduate.mapper")
public class FlowerGraduateApplication {
    public static void main(String[] args) {
        SpringApplication.run(FlowerGraduateApplication.class, args);
    }
}