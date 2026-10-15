package com.twithu.code0platform.config;


import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.region.Region;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 腾讯云COS配置类
 */
@Configuration
@ConfigurationProperties(prefix = "cos.client")
@Data
public class CosClientConfig {
    private String host; // 域名
    private String secretId; // 密钥ID
    private String secretKey; // 密钥
    private String bucket; // 桶名
    private String region;

    @Bean
    public COSClient cosClient(){
        // 初始化信息
        BasicCOSCredentials cred = new BasicCOSCredentials(secretId, secretKey);
        // 设置桶的区域
        ClientConfig clientConfig = new ClientConfig(new Region(region));
        // 生成COS客户端
        return new COSClient(cred, clientConfig);
    }
}
