package com.twithu.code0platform.langgraph4j.state;

import com.twithu.code0platform.langgraph4j.model.ImageResource;
import com.twithu.code0platform.langgraph4j.model.QualityResult;
import com.twithu.code0platform.model.enums.CodeGenTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import reactor.core.publisher.Flux;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 工作流上下文 - 存储所有状态信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowContext implements Serializable {

    /**
     * WorkflowContext 在 MessagesState 中的存储key
     */
    public static final String WORKFLOW_CONTEXT_KEY = "workflowContext";

    private Long appId = 0L;

    /**
     * 当前执行步骤
     */
    private String currentStep;

    /**
     * 用户原始输入的提示词
     */
    private String originalPrompt;

    /**
     * 图片资源字符串
     */
    private String imageListStr;

    /**
     * 图片资源列表
     */
    private List<ImageResource> imageList;

    /**
     * 质量检查结果
     */
    private QualityResult qualityResult;


    /**
     * 增强后的提示词
     */
    private String enhancedPrompt;

    /**
     * 代码生成类型
     */
    private CodeGenTypeEnum generationType;

    /**
     * 生成的代码目录
     */
    private String generatedCodeDir;

    /**
     * 构建成功的目录
     */
    private String buildResultDir;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 代码修复尝试次数
     */
    private Integer fixAttemptCount = 0;

    /**
     * 最大修复尝试次数
     */
    private static final Integer MAX_FIX_ATTEMPTS = 2;

    @Serial
    private static final long serialVersionUID = 1L;

    // ========== 上下文操作方法 ==========

    /**
     * 从 MessagesState 中获取 WorkflowContext
     */
    public static WorkflowContext getContext(MessagesState<String> state) {
        return (WorkflowContext) state.data().get(WORKFLOW_CONTEXT_KEY);
    }

    /**
     * 将 WorkflowContext 保存到 MessagesState 中
     */
    public static Map<String, Object> saveContext(WorkflowContext context) {
        return Map.of(WORKFLOW_CONTEXT_KEY, context);
    }

    // ========== 修复次数操作方法 ==========

    /**
     * 增加修复尝试次数
     */
    public void incrementFixAttemptCount() {
        this.fixAttemptCount++;
    }

    /**
     * 是否已达到最大修复次数
     */
    public boolean isMaxFixAttemptsReached() {
        return fixAttemptCount >= MAX_FIX_ATTEMPTS;
    }

}
