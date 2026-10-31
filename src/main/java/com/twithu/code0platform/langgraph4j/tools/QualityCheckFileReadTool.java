package com.twithu.code0platform.langgraph4j.tools;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
public class QualityCheckFileReadTool {

    @Tool("读取指定绝对路径的文件内容，用于代码质量检查")
    public String readFile(@P("文件的绝对路径") String absoluteFilePath) {
        try {
            Path path = Paths.get(absoluteFilePath);
            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                return "错误：文件不存在或不是文件 - " + absoluteFilePath;
            }
            return Files.readString(path);
        } catch (IOException e) {
            String errorMessage = "读取文件失败: " + absoluteFilePath + ", 错误: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }
}
