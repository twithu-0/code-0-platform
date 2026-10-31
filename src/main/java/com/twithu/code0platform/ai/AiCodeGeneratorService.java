package com.twithu.code0platform.ai;

import com.twithu.code0platform.ai.model.HtmlCodeResult;
import com.twithu.code0platform.ai.model.MultiFileCodeResult;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import reactor.core.publisher.Flux;

public interface AiCodeGeneratorService {

    /**
     * 生成html代码
     * @param userMessage
     * @return
     */
    @SystemMessage(fromResource = "prompt/codegen-html-system-prompt.txt")
    HtmlCodeResult generateHtmlCode(String userMessage);

    /**
     * 生成多文件代码
     * @param userMessage
     * @return
     */
    @SystemMessage(fromResource = "prompt/codegen-multi-file-system-prompt.txt")
    MultiFileCodeResult generateMultiFileCode(String userMessage);


    /**
     * 生成html代码（流式）
     * @param userMessage
     * @return
     */
    @SystemMessage(fromResource = "prompt/codegen-html-system-prompt.txt")
    Flux<String> generateHtmlCodeStream(String userMessage);

    /**
     * 生成多文件代码（流式）
     * @param userMessage
     * @return
     */
    @SystemMessage(fromResource = "prompt/codegen-multi-file-system-prompt.txt")
    Flux<String> generateMultiFileCodeStream(String userMessage);

    /**
     * 压缩历史对话
     */
    @SystemMessage(fromResource = "prompt/simplify-chat-history-system-prompt.txt")
    String simplifyChatHistory(String userMessage);

    /**
     * 生成Vue 项目代码（流式）
     * @param userMessage
     * @return
     */
    @SystemMessage(fromResource = "prompt/codegen-vue-project-system-prompt.txt")
    TokenStream generateVueProjectCodeStream(@MemoryId long appId, @UserMessage String userMessage);

    /**
     * 修复 Vue 项目构建失败（同步返回，由后台构建线程调用，复用文件工具，无状态不挂记忆）
     * @param repairMessage 包含构建错误输出的修复指令
     * @return AI 修复说明
     */
    @SystemMessage(fromResource = "prompt/codegen-vue-repair-system-prompt.txt")
    String repairVueProject(@UserMessage String repairMessage);

    @SystemMessage(fromResource = "prompt/codegen-repair-system-prompt.txt")
    String fixCode(@UserMessage String repairMessage);

}
