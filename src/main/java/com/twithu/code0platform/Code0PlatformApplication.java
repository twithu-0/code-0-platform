package com.twithu.code0platform;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.twithu.code0platform.mapper")
public class Code0PlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(Code0PlatformApplication.class, args);
    }

}
