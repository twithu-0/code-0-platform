package com.twithu.code0platform.core;

import cn.hutool.json.JSONUtil;
import com.twithu.code0platform.ai.AiCodeGeneratorService;
import com.twithu.code0platform.ai.AiCodeGeneratorServiceFactory;
import com.twithu.code0platform.ai.model.message.AiResponseMessage;
import com.twithu.code0platform.ai.model.message.ToolExecutedMessage;
import com.twithu.code0platform.ai.model.message.ToolRequestMessage;
import com.twithu.code0platform.constant.AppConstant;
import com.twithu.code0platform.core.builder.BuildResult;
import com.twithu.code0platform.core.builder.VueProjectBuilder;
import com.twithu.code0platform.core.parser.CodeParserExecutor;
import com.twithu.code0platform.core.saver.CodeFileSaverExecutor;
import com.twithu.code0platform.entity.App;
import com.twithu.code0platform.exception.BusinessException;
import com.twithu.code0platform.exception.ErrorCode;
import com.twithu.code0platform.mapper.AppMapper;
import com.twithu.code0platform.model.enums.ChatHistoryMessageTypeEnum;
import com.twithu.code0platform.model.enums.CodeGenTypeEnum;
import com.twithu.code0platform.service.ChatHistoryService;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.tool.ToolExecution;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 *  AI 代码生成门面类，组合代码生成和保存功能
 */
@Service
@Slf4j
public class AiCodeGeneratorFacade {

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private AppMapper appMapper;

    /**
     * 构建失败自动修复最大轮次
     */
    private static final int MAX_REPAIR_ROUNDS = 2;

    /**
     * 正在修复中的应用，防止同一应用并发触发多个修复循环
     */
    private final Set<Long> repairingApps = ConcurrentHashMap.newKeySet();


    /**
     * 统一入口，根据类型生成并保存代码
     * @param userMessage 用户提示词
     * @param codeGenTypeEnum 生成类型
     * @return 保存的目录
     */
    public File generateAndSaveCode(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId){
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId);
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成类型不能为空");
        }
        return switch (codeGenTypeEnum){
            case HTML -> CodeFileSaverExecutor.executeSaver(aiCodeGeneratorService.generateHtmlCode(userMessage), CodeGenTypeEnum.HTML, appId);
            case MULTI_FILE -> CodeFileSaverExecutor.executeSaver(aiCodeGeneratorService.generateMultiFileCode(userMessage), CodeGenTypeEnum.MULTI_FILE, appId);
            default -> {
                String errorMessage = "不支持的生成类型：" + codeGenTypeEnum.getValue();
                throw new BusinessException(ErrorCode.PARAMS_ERROR, errorMessage);
            }
        };
    }


    /**
     * 统一入口，根据类型生成并保存代码（流式）
     * @param userMessage 用户提示词
     * @param codeGenTypeEnum 生成类型
     * @return 保存的目录
     */
    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId, boolean useAgent){
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, codeGenTypeEnum);
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成类型不能为空");
        }
        switch (codeGenTypeEnum){
            case HTML -> {
                Flux<String> result = aiCodeGeneratorService.generateHtmlCodeStream(userMessage);
                return processCodeStream(result, codeGenTypeEnum, appId);
            }
            case MULTI_FILE -> {
                Flux<String> result = aiCodeGeneratorService.generateMultiFileCodeStream(userMessage);
                return processCodeStream(result, codeGenTypeEnum, appId);
            }
            case VUE_PROJECT -> {
                TokenStream tokenStream = aiCodeGeneratorService.generateVueProjectCodeStream(appId, userMessage);
                return processTokenStream(tokenStream, appId, useAgent);
            }
            default -> {
                String errorMessage = "不支持的生成类型：" + codeGenTypeEnum.getValue();
                throw new BusinessException(ErrorCode.PARAMS_ERROR, errorMessage);
            }
        }
    }

    /**
     * 通用流式代码处理方法
     */
    private Flux<String> processCodeStream(Flux<String> codeStream, CodeGenTypeEnum codeGenTypeEnum, Long appId){
        StringBuilder codeBuilder = new StringBuilder();
        // 返回流式
        return codeStream
                // 收集输出
                .doOnNext(chunk -> codeBuilder.append(chunk))
                // 输出完成后的处理
                .doOnComplete(() -> {
                    try {
                        String completedCode = codeBuilder.toString();
                        Object parseResult = CodeParserExecutor.executeParser(completedCode, codeGenTypeEnum);
                        File savedDir = CodeFileSaverExecutor.executeSaver(parseResult, codeGenTypeEnum, appId);
                        log.info("保存代码成功，路径：{}", savedDir.getAbsolutePath());
                    } catch (Exception e) {
                        log.error("保存代码失败", e);
                    }
                });
    }


    /**
     * 将 TokenStream 转换为 Flux<String>，并传递工具调用信息
     *
     * @param tokenStream TokenStream 对象
     * @return Flux<String> 流式响应
     */
    private Flux<String> processTokenStream(TokenStream tokenStream, Long appId, boolean useAgent) {
        return Flux.create(sink -> {
            tokenStream.onPartialResponse((String partialResponse) -> {
                        AiResponseMessage aiResponseMessage = new AiResponseMessage(partialResponse);
                        sink.next(JSONUtil.toJsonStr(aiResponseMessage));
                    })
                    .onPartialToolExecutionRequest((index, toolExecutionRequest) -> {
                        ToolRequestMessage toolRequestMessage = new ToolRequestMessage(toolExecutionRequest);
                        sink.next(JSONUtil.toJsonStr(toolRequestMessage));
                    })
                    .onToolExecuted((ToolExecution toolExecution) -> {
                        ToolExecutedMessage toolExecutedMessage = new ToolExecutedMessage(toolExecution);
                        sink.next(JSONUtil.toJsonStr(toolExecutedMessage));
                    })
                    .onCompleteResponse((ChatResponse response) -> {
                        String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
                        if(!useAgent){
                            vueProjectBuilder.buildProjectAsync(projectPath,
                                    result -> handleBuildResult(appId, projectPath, result));
                        }
                        sink.complete();
                    })
                    .onError((Throwable error) -> {
                        error.printStackTrace();
                        sink.error(error);
                    })
                    .start();
        });
    }

    /**
     * 构建结果处理：失败时把构建错误喂回 AI 定向修复，再重建，最多 MAX_REPAIR_ROUNDS 轮。
     * 跑在构建虚拟线程上（此时 SSE 已结束），轮次与结果记录到日志和对话历史。
     * 包级可见便于单元测试。
     */
    public void handleBuildResult(Long appId, String projectPath, BuildResult result) {
        if (result.success()) {
            recordBuildMessage(appId, "项目构建成功");
            return;
        }
        if (!repairingApps.add(appId)) {
            log.warn("appId={} 已有修复任务在进行，跳过本次修复", appId);
            return;
        }
        try {
            String initPrompt = loadInitPrompt(appId);
            String previousRepairSummary = null;
            int round = 0;
            while (!result.success() && round < MAX_REPAIR_ROUNDS) {
                round++;
                recordBuildMessage(appId, "构建失败(" + result.phase() + ")，开始第 " + round + " 轮自动修复");
                try {
                    AiCodeGeneratorService service = aiCodeGeneratorServiceFactory
                            .getFixCodeGeneratorService(appId, CodeGenTypeEnum.VUE_PROJECT);
                    String repairReply = service.repairVueProject(buildRepairMessage(result, round, initPrompt, previousRepairSummary));
                    previousRepairSummary = abbreviate(repairReply, 500);
                } catch (Exception e) {
                    log.error("修复调用失败 appId={} round={}", appId, round, e);
                    recordBuildMessage(appId, "第 " + round + " 轮修复调用失败: " + e.getMessage());
                    break;
                }
                result = vueProjectBuilder.buildProjectWithResult(projectPath);
                recordBuildMessage(appId, "第 " + round + " 轮修复后构建"
                        + (result.success() ? "成功" : "仍失败(" + result.phase() + ")"));
            }
            if (!result.success()) {
                recordBuildMessage(appId, "自动修复已达上限(" + MAX_REPAIR_ROUNDS + " 轮)，构建仍失败，请人工检查");
            }
        } finally {
            repairingApps.remove(appId);
        }
    }

    /**
     * 组装修复指令：原始需求 + 上轮摘要 + 失败阶段 + 退出码 + 构建输出尾部。
     * 无状态修复不挂记忆：意图与跨轮上下文由指令携带，磁盘是唯一事实源。
     */
    private String buildRepairMessage(BuildResult result, int round, String initPrompt, String previousRepairSummary) {
        String output = abbreviate(result.outputTail(), 3000);
        return """
                Vue 项目构建失败，这是第 %d 轮自动修复。
                用户原始需求（修复不得偏离或删除这些功能）：
                %s
                上一轮修复摘要：
                %s
                失败阶段：%s，退出码：%d
                构建输出（末尾片段）：
                %s
                请先用 readDir/readFile 定位问题文件，再用 modifyFile/writeFile 做最小修复。
                """.formatted(round,
                initPrompt == null ? "（未知）" : initPrompt,
                previousRepairSummary == null ? "（无，首轮修复）" : previousRepairSummary,
                result.phase(), result.exitCode(), output);
    }

    /**
     * 加载原始需求，失败不阻塞修复
     */
    private String loadInitPrompt(Long appId) {
        try {
            App app = appMapper.selectOneById(appId);
            return app == null ? null : app.getInitPrompt();
        } catch (Exception e) {
            log.warn("加载原始需求失败 appId={}", appId, e);
            return null;
        }
    }

    /**
     * 取尾部片段控制长度，null 安全
     */
    private static String abbreviate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() > max ? text.substring(text.length() - max) : text;
    }

    /**
     * 记录构建/修复轮次与结果到对话历史（前端刷新可见），失败不影响主流程
     */
    private void recordBuildMessage(Long appId, String message) {
        log.info("Vue构建修复 appId={} {}", appId, message);
        try {
            App app = appMapper.selectOneById(appId);
            if (app != null) {
                chatHistoryService.addChatMessage(appId, "[构建修复] " + message,
                        ChatHistoryMessageTypeEnum.AI.getValue(), app.getUserId());
            }
        } catch (Exception e) {
            log.warn("记录构建消息失败 appId={}", appId, e);
        }
    }

    /*
    private Flux<String> generateAndSaveHtmlCodeStream(String userMessage) {
        Flux<String> result = aiCodeGeneratorService.generateHtmlCodeStream(userMessage);
        StringBuilder codeBuilder = new StringBuilder();
        // 返回流式
        return result
                // 收集输出
                .doOnNext(chunk -> codeBuilder.append(chunk))
                // 输出完成后的处理
                .doOnComplete(() -> {
                    try {
                        String completedCode = codeBuilder.toString();
                        HtmlCodeResult htmlCodeResult = CodeParser.parseHtmlCode(completedCode);
                        File savedDir = CodeFileSaver.saveHtmlCodeResult(htmlCodeResult);
                        log.info("保存代码成功，路径：{}", savedDir.getAbsolutePath());
                    } catch (Exception e) {
                        log.error("保存代码失败", e);
                    }
                });
    }

    private Flux<String> generateAndSaveMultiFileCodeStream(String userMessage) {
        Flux<String> result = aiCodeGeneratorService.generateMultiFileCodeStream(userMessage);
        StringBuilder codeBuilder = new StringBuilder();
        return result.doOnNext(chunk -> codeBuilder.append(chunk))
                .doOnComplete(() -> {
                    try {
                        String completedCode = codeBuilder.toString();
                        MultiFileCodeResult multiFileCodeResult = CodeParser.parseMultiFileCode(completedCode);
                        File savedDir = CodeFileSaver.saveMultiFileCodeResult(multiFileCodeResult);
                        log.info("保存代码成功，路径：{}", savedDir.getAbsolutePath());
                    } catch (Exception e) {
                        log.error("保存代码失败", e);
                    }
                });

    }

    private File generateAndSaveHtmlCode(String userMessage) {
        HtmlCodeResult htmlCodeResult = aiCodeGeneratorService.generateHtmlCode(userMessage);
        return CodeFileSaver.saveHtmlCodeResult(htmlCodeResult);
    }

    private File generateAndSaveMultiFileCode(String userMessage) {
        MultiFileCodeResult multiFileCodeResult = aiCodeGeneratorService.generateMultiFileCode(userMessage);
        return CodeFileSaver.saveMultiFileCodeResult(multiFileCodeResult);
    }

     */

}
