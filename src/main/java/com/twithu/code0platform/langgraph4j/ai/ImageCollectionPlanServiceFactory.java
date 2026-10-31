package com.twithu.code0platform.langgraph4j.ai;

import com.twithu.code0platform.langgraph4j.tools.IllustrationTool;
import com.twithu.code0platform.langgraph4j.tools.ImageSearchTool;
import com.twithu.code0platform.langgraph4j.tools.MermaidDiagramTool;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@Setter
@ConfigurationProperties(prefix = "langchain4j.open-ai.chat-model")
public class ImageCollectionServiceFactory {

    @Resource(name = "openAiChatModel")
    private ChatModel chatModel;

    @Resource
    private ImageSearchTool imageSearchTool;

    @Resource
    private MermaidDiagramTool mermaidDiagramTool;

    @Resource
    private IllustrationTool illustrationTool;

    private String baseUrl;
    private String apiKey;
    private String modelName;
    private double temperature;

    /**
     * 创建图片收集 AI 服务
     */
    @Bean
    public ImageCollectionService createImageCollectionService() {
        // OpenAiChatModel model = OpenAiChatModel.builder()
        //         .baseUrl(baseUrl)
        //         .apiKey(apiKey)
        //         .modelName(modelName)
        //         .temperature(temperature)
        //         .strictJsonSchema(true)
        //         .build();
        return AiServices.builder(ImageCollectionService.class)
                .chatModel(chatModel)
                .tools(
                        imageSearchTool,
                        mermaidDiagramTool,
                        illustrationTool
                )
                .build();
    }
}
