package com.twithu.code0platform.ai;

import com.twithu.code0platform.ai.model.HtmlCodeResult;
import com.twithu.code0platform.ai.model.MultiFileCodeResult;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AiCodeGeneratorServiceTest {

    // @Resource
    private AiCodeGeneratorService aiCodeGeneratorService;

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Test
    void testSummaryChatHistory(){
        AiCodeGeneratorService summaryAiCodeGeneratorService = aiCodeGeneratorServiceFactory.getSummaryAiCodeGeneratorService(460727995269091328L);
        String text = summaryAiCodeGeneratorService.simplifyChatHistory("总结历史对话");
        Assertions.assertNotNull(text);
    }

    @Test
    void generateHtmlCode() {
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(1234567l);
        HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCode("做一个爱心形状页面，不超过20行");
        Assertions.assertNotNull(result);
    }

    @Test
    void generateMultiFileCode() {
        MultiFileCodeResult result = aiCodeGeneratorService.generateMultiFileCode("做一个留言板，不超过20行");
        Assertions.assertNotNull(result);
    }
}