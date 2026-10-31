package com.twithu.code0platform.langgraph4j.node;

import com.twithu.code0platform.ai.AiCodeGeneratorService;
import com.twithu.code0platform.ai.AiCodeGeneratorServiceFactory;
import com.twithu.code0platform.core.AiCodeGeneratorFacade;
import com.twithu.code0platform.langgraph4j.model.QualityResult;
import com.twithu.code0platform.langgraph4j.state.WorkflowContext;
import com.twithu.code0platform.model.enums.CodeGenTypeEnum;
import com.twithu.code0platform.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class CodeFixNode {
    public static AsyncNodeAction<MessagesState<String>> create() {
        return node_async(state -> {
            WorkflowContext context = WorkflowContext.getContext(state);
            String generatedCodeDir = context.getGeneratedCodeDir();
            Long appId = context.getAppId();
            // 增加修复尝试次数
            context.incrementFixAttemptCount();
            log.info("执行节点: 代码修复 (第 {} 次尝试)", context.getFixAttemptCount());

            String prompt = buildUserMessage(generatedCodeDir, context);
            //修复代码
            AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory = SpringContextUtil.getBean(AiCodeGeneratorServiceFactory.class);
            AiCodeGeneratorService service = aiCodeGeneratorServiceFactory
                    .getFixCodeGeneratorService(appId, context.getGenerationType());
            String res = service.fixCode(prompt);
            log.info("代码修复结束，结果: {}", res);
            return WorkflowContext.saveContext(context);
        });
    }

    /**
     * 构造用户消息，如果存在质检失败结果则添加错误修复信息
     */
    private static String buildUserMessage(String generatedCodeDir, WorkflowContext context) {
        String userMessage = context.getEnhancedPrompt();
        // 检查是否存在质检失败结果
        QualityResult qualityResult = context.getQualityResult();
        if (isQualityCheckFailed(qualityResult)) {
            // 直接将错误修复信息作为新的提示词（起到了修改的作用）
            userMessage = buildErrorFixPrompt(generatedCodeDir, qualityResult);
        }
        return userMessage;
    }

    /**
     * 判断质检是否失败
     */
    private static boolean isQualityCheckFailed(QualityResult qualityResult) {
        return qualityResult != null &&
                !qualityResult.getIsValid() &&
                qualityResult.getErrors() != null &&
                !qualityResult.getErrors().isEmpty();
    }

    /**
     * 构造错误修复提示词
     */
    private static String buildErrorFixPrompt(String generatedCodeDir, QualityResult qualityResult) {
        StringBuilder errorInfo = new StringBuilder();
        errorInfo.append("\n\n## 代码目录：").append(generatedCodeDir).append("。存在以下问题，请修复：");
        // 添加错误列表
        qualityResult.getErrors().forEach(error ->
                errorInfo.append("- ").append(error).append("\n"));
        // 添加修复建议（如果有）
        if (qualityResult.getSuggestions() != null && !qualityResult.getSuggestions().isEmpty()) {
            errorInfo.append("\n## 修复建议：\n");
            qualityResult.getSuggestions().forEach(suggestion ->
                    errorInfo.append("- ").append(suggestion).append("\n"));
        }
        errorInfo.append("\n请根据上述问题和建议重新生成代码，确保修复所有提到的问题。");
        return errorInfo.toString();
    }

}
