package com.twithu.code0platform.langgraph4j.ai;

import com.twithu.code0platform.langgraph4j.model.QualityResult;
import dev.langchain4j.agent.tool.ToolMemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface CodeQualityCheckService {

    /**
     * 检查代码质量
     * AI 会分析代码并返回质量检查结果
     */
    @SystemMessage(fromResource = "prompt/code-quality-check-system-prompt.txt")
    @UserMessage("请检查以下代码目录: {{codeDir}}")
    QualityResult checkCodeQuality(@V("codeDir") String codeDir);
}

