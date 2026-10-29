package com.twithu.code0platform;

import dev.langchain4j.community.store.embedding.redis.spring.RedisEmbeddingStoreAutoConfiguration;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication(exclude = {RedisEmbeddingStoreAutoConfiguration.class })
@EnableCaching
@MapperScan("com.twithu.code0platform.mapper")
public class Code0PlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(Code0PlatformApplication.class, args);
    }

}
