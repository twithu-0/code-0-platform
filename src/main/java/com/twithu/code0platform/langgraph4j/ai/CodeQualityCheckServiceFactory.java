package com.twithu.code0platform.langgraph4j.ai;

import com.twithu.code0platform.langgraph4j.tools.QualityCheckDirReadTool;
import com.twithu.code0platform.langgraph4j.tools.QualityCheckFileReadTool;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class CodeQualityCheckServiceFactory {

    @Resource(name = "openAiChatModel")
    private ChatModel chatModel;

    /**
     * 创建代码质量检查 AI 服务
     */
    @Bean
    public CodeQualityCheckService createCodeQualityCheckService() {
        return AiServices.builder(CodeQualityCheckService.class)
                .chatModel(chatModel)
                .tools(new QualityCheckDirReadTool(), new QualityCheckFileReadTool())
                .build();
    }
}
