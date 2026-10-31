package com.twithu.code0platform.core.builder;

/**
 * Vue 项目构建结果
 *
 * @param success    是否构建成功
 * @param phase      失败阶段：precheck / npm install / npm run build / dist-check / exception
 * @param exitCode   进程退出码（-1 表示超时或异常）
 * @param outputTail 构建输出尾部片段（错误信息通常在末尾），用于喂回 AI 定向修复
 */
public record BuildResult(boolean success, String phase, int exitCode, String outputTail) {

    public static BuildResult ok() {
        return new BuildResult(true, "done", 0, "");
    }

    public static BuildResult fail(String phase, int exitCode, String outputTail) {
        return new BuildResult(false, phase, exitCode, outputTail == null ? "" : outputTail);
    }
}
