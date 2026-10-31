package com.twithu.code0platform.langgraph4j.tools;

import cn.hutool.core.io.FileUtil;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.List;
import java.util.Set;

@Slf4j
public class QualityCheckDirReadTool {

    private static final Set<String> IGNORED_NAMES = Set.of(
            "node_modules", ".git", "dist", "build", ".DS_Store",
            ".env", "target", ".mvn", ".idea", ".vscode", "coverage"
    );

    private static final Set<String> IGNORED_EXTENSIONS = Set.of(
            ".log", ".tmp", ".cache", ".lock"
    );

    @Tool("读取目录结构，获取指定目录下的所有文件和子目录信息，用于代码质量检查")
    public String readDir(@P("目录的绝对路径") String absoluteDirPath) {
        try {
            File targetDir = new File(absoluteDirPath);
            if (!targetDir.exists() || !targetDir.isDirectory()) {
                return "错误：目录不存在或不是目录 - " + absoluteDirPath;
            }
            StringBuilder structure = new StringBuilder();
            structure.append("目录结构: ").append(absoluteDirPath).append("\n");
            List<File> allFiles = FileUtil.loopFiles(targetDir, file -> !shouldIgnore(file.getName()));
            allFiles.stream()
                    .sorted((f1, f2) -> f1.getPath().compareTo(f2.getPath()))
                    .forEach(file -> {
                        String relativePath = FileUtil.subPath(targetDir.getAbsolutePath(), file.getAbsolutePath());
                        structure.append("  ").append(relativePath).append("\n");
                    });
            return structure.toString();
        } catch (Exception e) {
            String errorMessage = "读取目录结构失败: " + absoluteDirPath + ", 错误: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    private boolean shouldIgnore(String fileName) {
        if (IGNORED_NAMES.contains(fileName)) {
            return true;
        }
        return IGNORED_EXTENSIONS.stream().anyMatch(fileName::endsWith);
    }
}