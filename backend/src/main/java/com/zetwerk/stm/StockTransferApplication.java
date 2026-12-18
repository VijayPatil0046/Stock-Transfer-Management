package com.zetwerk.stm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class StockTransferApplication {

    public static void main(String[] args) {
        SpringApplication.run(StockTransferApplication.class, args);
    }
}
