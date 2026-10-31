package com.twithu.code0platform.core.builder;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Slf4j
@Component
public class VueProjectBuilder {

    /**
     * 异步构建，完成后在同一虚拟线程回调结果（失败修复循环跑在回调里）
     *
     * @param projectPath 项目根目录路径
     * @param callback    构建结果回调
     */
    public void buildProjectAsync(String projectPath, Consumer<BuildResult> callback) {
        Thread.ofVirtual().name("vue-builder-" + System.currentTimeMillis())
                .start(() -> {
                    BuildResult result;
                    try {
                        result = buildProjectWithResult(projectPath);
                    } catch (Exception e) {
                        log.error("异步构建 Vue 项目时发生异常:{}", e.getMessage(), e);
                        result = BuildResult.fail("exception", -1, String.valueOf(e.getMessage()));
                    }
                    try {
                        callback.accept(result);
                    } catch (Exception e) {
                        log.error("构建结果回调执行异常:{}", e.getMessage(), e);
                    }
                });
    }

    /**
     * 构建 Vue 项目（保留布尔签名，部署流程沿用）
     *
     * @param projectPath 项目根目录路径
     * @return 是否构建成功
     */
    public boolean buildProject(String projectPath) {
        return buildProjectWithResult(projectPath).success();
    }

    /**
     * 构建 Vue 项目，返回带失败阶段与输出尾部片段的结果，供失败反馈修复使用
     */
    public BuildResult buildProjectWithResult(String projectPath) {
        File projectDir = new File(projectPath);
        if (!projectDir.exists() || !projectDir.isDirectory()) {
            log.error("项目目录不存在: {}", projectPath);
            return BuildResult.fail("precheck", -1, "项目目录不存在: " + projectPath);
        }
        File packageJson = new File(projectDir, "package.json");
        if (!packageJson.exists()) {
            log.error("package.json 文件不存在: {}", packageJson.getAbsolutePath());
            return BuildResult.fail("precheck", -1, "package.json 文件不存在");
        }
        log.info("开始构建 Vue 项目: {}", projectPath);
        // 执行 npm install（5 分钟超时）
        CommandResult install = executeCommand(projectDir, buildCommand("npm") + " install", 300);
        if (install.exitCode() != 0) {
            log.error("npm install 执行失败，退出码: {}", install.exitCode());
            return BuildResult.fail("npm install", install.exitCode(), install.output());
        }
        // 执行 npm run build（3 分钟超时）
        CommandResult build = executeCommand(projectDir, buildCommand("npm") + " run build", 180);
        if (build.exitCode() != 0) {
            log.error("npm run build 执行失败，退出码: {}", build.exitCode());
            return BuildResult.fail("npm run build", build.exitCode(), build.output());
        }
        // 验证 dist 目录是否生成
        File distDir = new File(projectDir, "dist");
        if (!distDir.exists()) {
            log.error("构建完成但 dist 目录未生成: {}", distDir.getAbsolutePath());
            return BuildResult.fail("dist-check", 0, "构建完成但 dist 目录未生成");
        }
        log.info("Vue 项目构建成功，dist 目录: {}", distDir.getAbsolutePath());
        return BuildResult.ok();
    }

    /**
     * 命令执行结果：退出码 + 输出尾部
     */
    private record CommandResult(int exitCode, String output) {
    }

    /**
     * 执行命令并捕获输出（合并 stderr）。
     * 用虚拟线程持续消费输出，避免管道写满导致进程阻塞到超时；
     * 只保留尾部片段，错误信息通常在末尾。
     *
     * @param workingDir     工作目录
     * @param command        命令字符串
     * @param timeoutSeconds 超时时间（秒）
     */
    private CommandResult executeCommand(File workingDir, String command, int timeoutSeconds) {
        try {
            log.info("在目录 {} 中执行命令: {}", workingDir.getAbsolutePath(), command);
            Process process = new ProcessBuilder(command.split("\\s+"))
                    .directory(workingDir)
                    .redirectErrorStream(true)
                    .start();
            StringBuilder buffer = new StringBuilder();
            Thread reader = Thread.ofVirtual().start(() -> {
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        buffer.append(line).append('\n');
                        if (buffer.length() > 16000) {
                            buffer.delete(0, buffer.length() - 8000);
                        }
                    }
                } catch (Exception ignored) {
                    // 进程被强制终止时流会关闭，忽略读取异常
                }
            });
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                log.error("命令执行超时（{}秒），强制终止进程", timeoutSeconds);
                process.destroyForcibly();
                reader.join(1000);
                return new CommandResult(-1, "命令执行超时(" + timeoutSeconds + "s)\n" + buffer);
            }
            reader.join(2000);
            int exitCode = process.exitValue();
            if (exitCode == 0) {
                log.info("命令执行成功: {}", command);
            } else {
                log.error("命令执行失败，退出码: {}", exitCode);
            }
            return new CommandResult(exitCode, buffer.toString());
        } catch (Exception e) {
            log.error("执行命令失败: {}, 错误信息: {}", command, e.getMessage());
            return new CommandResult(-1, "执行异常: " + e.getMessage());
        }
    }

    private boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

    private String buildCommand(String baseCommand) {
        if (isWindows()) {
            return baseCommand + ".cmd";
        }
        return baseCommand;
    }
}
