package com.twithu.code0platform.ai;

import com.twithu.code0platform.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Slf4j
class AiConcurrentTest {
    @Resource
    private AiCodeGenTypeRoutingServiceFactory routingServiceFactory;

    @Resource
    AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService; //单例


    @Test
    public void testConcurrentRoutingCalls() throws InterruptedException {
        String[] prompts = {
                "做一个简单的HTML网页",
                "做一个多页面网站",
                "做一个Vue管理系统"
        };

        Thread[] threads = new Thread[prompts.length];
        for (int i = 0; i < prompts.length; i++) {
            final String prompt = prompts[i];
            final int index = i + 1;
            threads[i] = Thread.startVirtualThread(() -> {
                AiCodeGenTypeRoutingService routingService = routingServiceFactory.createAiCodeGenTypeRoutingService();
                CodeGenTypeEnum codeGenTypeEnum = routingService.routeCodeGenType(prompt);
                log.info("线程 {}：{}  ->  {}", index, prompt, codeGenTypeEnum.getValue());
            });
        }

        //等待所有任务执行完成
        for (Thread thread : threads) {
            thread.join();
        }
    }

    @Test
    public void testRoutingCalls() throws InterruptedException {
        String[] prompts = {
                "做一个简单的HTML网页",
                "做一个多页面网站",
                "做一个Vue管理系统"
        };

        Thread[] threads = new Thread[prompts.length];
        for (int i = 0; i < prompts.length; i++) {
            final String prompt = prompts[i];
            final int index = i + 1;
            threads[i] = Thread.startVirtualThread(() -> {
                var codeGenTypeEnum = aiCodeGenTypeRoutingService.routeCodeGenType(prompt);
                log.info("线程 {}：{}  ->  {}", index, prompt, codeGenTypeEnum.getValue());
            });
        }

        //等待所有任务执行完成
        for (Thread thread : threads) {
            thread.join();
        }
    }



}