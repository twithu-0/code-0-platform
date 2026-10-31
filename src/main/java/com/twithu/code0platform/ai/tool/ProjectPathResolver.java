package com.twithu.code0platform.ai.tool;

import com.twithu.code0platform.constant.AppConstant;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 文件工具路径沙箱
 * 只允许 appId 对应项目目录（vue_project_{appId}）内的相对路径：
 * 1. 拒绝绝对路径
 * 2. normalize 消除 .. 后校验 startsWith(项目根)，防止相对路径逃逸
 */
public final class ProjectPathResolver {

    private ProjectPathResolver() {
    }

    /**
     * 解析工具入参到项目目录内的安全路径
     *
     * @param relativePath 相对路径，null/空串解析为项目根目录
     * @param appId        应用 id（由 @ToolMemoryId 注入）
     * @return 项目目录内的绝对路径
     * @throws IllegalArgumentException 绝对路径、越界路径或非法路径字符
     */
    public static Path resolveInProject(String relativePath, Long appId) {
        Path projectRoot = Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, "vue_project_" + appId);
        return resolveInRoot(relativePath, projectRoot);
    }

    /**
     * 根目录参数化版本，便于单元测试使用临时目录
     */
    public static Path resolveInRoot(String relativePath, Path projectRoot) {
        String rel = relativePath == null ? "" : relativePath;
        // 非法路径字符会抛 InvalidPathException（IllegalArgumentException 子类）
        Path input = Paths.get(rel);
        if (input.isAbsolute()) {
            throw new IllegalArgumentException("仅允许项目内的相对路径: " + rel);
        }
        Path root = projectRoot.toAbsolutePath().normalize();
        Path target = root.resolve(input).normalize();
        // Path.startsWith 按路径段比较，避免 vue_project_1 误匹配 vue_project_12 这类相邻目录
        // Windows 下 \foo、/etc/passwd 等盘符相对路径 isAbsolute() 为 false，由此兜底
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("路径越出项目目录: " + rel);
        }
        return target;
    }
}
