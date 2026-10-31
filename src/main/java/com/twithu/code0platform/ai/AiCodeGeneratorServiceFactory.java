package com.twithu.code0platform.ai;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.twithu.code0platform.ai.tool.*;
import com.twithu.code0platform.exception.BusinessException;
import com.twithu.code0platform.exception.ErrorCode;
import com.twithu.code0platform.guardrail.PromptSafetyInputGuardrail;
import com.twithu.code0platform.model.enums.CodeGenTypeEnum;
import com.twithu.code0platform.service.ChatHistoryService;
import com.twithu.code0platform.utils.SpringContextUtil;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@Slf4j
public class AiCodeGeneratorServiceFactory {

    @Resource(name = "openAiChatModel")
    private ChatModel chatModel;

    @Resource
    private StreamingChatModel openAiStreamingChatModel;
    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;
    @Resource
    private ChatHistoryService chatHistoryService;


    // private ChatModel textChatModel;
    // // region 文本对话chatModel,不严格要求json输入输出
    // @Value("${langchain4j.open-ai.chat-model.base-url}")
    // private String baseUrl;
    //
    // @Value("${langchain4j.open-ai.chat-model.api-key}")
    // private String apiKey;
    //
    // @Value("${langchain4j.open-ai.chat-model.model-name}")
    // private String modelName;
    //
    // @PostConstruct
    // private void initTextChatModel() {
    //     this.textChatModel = OpenAiChatModel.builder()
    //             .baseUrl(baseUrl)
    //             .apiKey(apiKey)
    //             .modelName(modelName)
    //             .logRequests(true)
    //             .logResponses(true)
    //             .build();
    // }
    // // endregion

    /**
     * AI 服务实例本地缓存
     * 缓存策略：
     * -最大缓存1000个实例
     * -写入后 30 分钟过期
     * -访问后 10 分钟过期
     */
    private final Cache<String,AiCodeGeneratorService> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .expireAfterAccess(Duration.ofMinutes(10))
            .removalListener((key, value, cause) -> {
                log.debug("AI 服务实例被移出，缓存键：{}，原因：{}",key, cause);
            })
            .build();

    /**
     * 获取 或者 创建并写入 新的AI服务实例
     */
    public AiCodeGeneratorService getAiCodeGeneratorService(long appId){
        // 第一次请求某个 appId 时，缓存中没有对应条目 → 调用 create 创建新的 AiCodeGeneratorService 实例 → 自动写入缓存 → 返回
        return getAiCodeGeneratorService(appId,CodeGenTypeEnum.HTML);
    }

    public AiCodeGeneratorService getAiCodeGeneratorService(long appId, CodeGenTypeEnum codeGenType){
        // 第一次请求某个 appId 时，缓存中没有对应条目 → 调用 create 创建新的 AiCodeGeneratorService 实例 → 自动写入缓存 → 返回
        String cacheKey  = buildCacheKey(appId,codeGenType,false);
        return serviceCache.get(cacheKey, id -> createAiCodeGeneratorService(appId, codeGenType));
    }

    public AiCodeGeneratorService getFixCodeGeneratorService(long appId, CodeGenTypeEnum codeGenType){
        // 第一次请求某个 appId 时，缓存中没有对应条目 → 调用 create 创建新的 AiCodeGeneratorService 实例 → 自动写入缓存 → 返回
        String cacheKey  = buildCacheKey(appId,codeGenType,true);
        return serviceCache.get(cacheKey, id -> createFixCodeService(appId, codeGenType));
    }

    private AiCodeGeneratorService createFixCodeService(long appId, CodeGenTypeEnum codeGenType) {
        // 无状态修复：不挂记忆，磁盘是唯一事实源；
        // 原始需求与跨轮上下文由修复指令携带，避免与生成会话共用记忆窗口
        return AiServices.builder(AiCodeGeneratorService.class)
                .chatModel(chatModel)
                .tools(
                        ToolManager.getAllTools()
                )
                // 找不到工具类的策略处理
                .hallucinatedToolNameStrategy(toolExecutionRequest -> ToolExecutionResultMessage.from(
                        toolExecutionRequest, "Error: there is no tool called " + toolExecutionRequest.name()))
                .build();
    }

    private AiCodeGeneratorService createAiCodeGeneratorService(long appId, CodeGenTypeEnum codeGenType) {
        log.info("为 appId：{} 创建新的 AI 服务实例", appId);
        MessageWindowChatMemory chatMemory = getChatMemory(appId);
        // 从数据库加载历史对话到聊天记忆中
        chatHistoryService.loadChatHistoryToMemory(appId, chatMemory, 20);
        return switch (codeGenType) {
            case VUE_PROJECT -> {
                // 使用多例的流式推理模型 解决并发问题
                StreamingChatModel reasoningStreamingChatModelPrototype =
                        SpringContextUtil.getBean("reasoningStreamingChatModelPrototype", StreamingChatModel.class);

                yield AiServices.builder(AiCodeGeneratorService.class)
                        .chatModel(chatModel)
                        .streamingChatModel(reasoningStreamingChatModelPrototype)
                        // .chatMemory(chatMemory)
                        .chatMemoryProvider(memoryId -> chatMemory)
                        .tools(
                                ToolManager.getAllTools()
                        )
                        // 找不到工具类的策略处理
                        .hallucinatedToolNameStrategy(toolExecutionRequest -> ToolExecutionResultMessage.from(
                                toolExecutionRequest, "Error: there is no tool called " + toolExecutionRequest.name()))
                        .inputGuardrails(new PromptSafetyInputGuardrail()) // 添加输入护轨
                        .build();
            }

            case HTML, MULTI_FILE -> {
                // 使用多例的 StreamingChatModel 解决并发问题
                StreamingChatModel streamingChatModelPrototype =
                        SpringContextUtil.getBean("streamingChatModelPrototype", StreamingChatModel.class);

                yield AiServices.builder(AiCodeGeneratorService.class)
                        .chatModel(chatModel)
                        .streamingChatModel(streamingChatModelPrototype)
                        .chatMemory(chatMemory)
                        .build();
            }
            default -> throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的代码生成类型: " + codeGenType);
        };
    }

    public AiCodeGeneratorService getSummaryAiCodeGeneratorService(long appId){
        MessageWindowChatMemory chatMemory = getChatMemory(appId);
        return AiServices.builder(AiCodeGeneratorService.class)
                .chatModel(chatModel)// 文本语言模型，不要求json结构化输出
                .chatMemory(chatMemory)
                .build();
    }


    public MessageWindowChatMemory getChatMemory(long appId){
        return MessageWindowChatMemory.builder()
                .id(appId)
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(20)
                .build();
    }

    /**
     * 构造缓存键
     */
    private String buildCacheKey(long appId, CodeGenTypeEnum codeGenType, boolean isFixService) {
        String connect = isFixService ? "_fix_" : "_";
        return appId + connect + codeGenType;
    }


}

