package com.twithu.code0platform.langgraph4j.tools;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.twithu.code0platform.langgraph4j.enums.ImageCategoryEnum;
import com.twithu.code0platform.langgraph4j.model.ImageResource;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class ImageSearchTool {

    private static final String API_URL = "https://cn.apihz.cn/api/img/apihzimgbaidu.php";
    @Value("${tools.image-search.api-id}")
    private String API_ID;
    @Value("${tools.image-search.api-key}")
    private String API_KEY;

    /** 可能承载图片链接的字段名，按优先级尝试 */
    private static final String[] EXTRACT_KEYS = {"img", "url", "pic", "imgurl", "image"};

    // HttpClient 和 ObjectMapper 都是线程安全的，作为单例字段复用，避免每次请求都新建
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Tool("Search for images based on a text query. Returns a list of direct image URLs.")
    public List<ImageResource> searchContentImages(@P("The search query term (e.g., 'nature', 'office')") String words) {
        return searchImages(words, 1, 1);
    }

    /**
     * 搜索图片
     *
     * @param words 关键词（支持中文）
     * @param limit 每页数量
     * @param page  页码，从 1 开始
     * @return 图片 URL 列表；失败时抛出异常
     */
    public List<ImageResource> searchImages(String words, int limit, int page) {
        List<ImageResource> result = new ArrayList<>();
        if (words == null || words.isBlank()) {
            return result;
        }

        // 1. 拼接并编码 URL，中文通过 URLEncoder 按 UTF-8 编码
        String url = API_URL
                + "?id=" + encode(API_ID)
                + "&key=" + encode(API_KEY)
                + "&type=1"
                + "&limit=" + limit
                + "&page=" + page
                + "&words=" + encode(words);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .header("Accept", "application/json")
                .GET()
                .build();

        String body;
        try {
            // 2. 发送同步请求，显式指定 UTF-8 解析响应体
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() != 200) {
                throw new IllegalStateException("HTTP 状态码异常: " + response.statusCode());
            }
            body = response.body();
        } catch (InterruptedException e) {
            // 恢复中断状态，这是处理 InterruptedException 的规范做法
            Thread.currentThread().interrupt();
            throw new RuntimeException("图片搜索请求被中断", e);
        } catch (IOException e) {
            throw new RuntimeException("图片搜索网络请求失败: " + e.getMessage(), e);
        }

        if (body == null || body.isBlank()) {
            return result;
        }

        // 3. 解析 JSON
        JsonNode root;
        try {
            root = objectMapper.readTree(body);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("接口返回内容不是合法 JSON: " + body, e);
        }

        int code = root.path("code").asInt(-1);
        if (code != 200) {
            String msg = root.path("msg").asText("未知错误");
            throw new IllegalStateException("接口返回错误 code=" + code + ", msg=" + msg);
        }

        // 4. 定位图片列表节点，兼容 data 直接是数组 或 data.list 两种结构
        JsonNode listNode = root.path("res");
        if (listNode.isObject() && listNode.has("list")) {
            listNode = listNode.path("list");
        }

        if (listNode.isArray()) {
            for (JsonNode item : listNode) {
                String imageUrl = extractImageUrl(item);
                if (imageUrl != null && !imageUrl.isBlank()) {
                    result.add(ImageResource.builder()
                                    .category(ImageCategoryEnum.CONTENT)
                                    .description(words)
                                    .url(imageUrl)
                            .build());
                }
            }
        }

        return result;
    }

    /**
     * URL 参数编码：使用 UTF-8，并把 URLEncoder 产生的 "+" 替换为 "%20"
     * （query 参数中 "+" 虽通常被识别为空格，但 "%20" 才是 RFC 3986 的规范写法）
     */
    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * 从单个节点中提取图片 URL，兼容「元素是字符串」和「元素是对象」两种情况
     */
    private String extractImageUrl(JsonNode item) {
        if (item.isTextual()) {
            return item.asText();
        }
        if (item.isObject()) {
            for (String key : EXTRACT_KEYS) {
                JsonNode node = item.get(key);
                if (node != null && !node.isNull() && node.isValueNode()) {
                    String value = node.asText();
                    if (value != null && !value.isBlank()) {
                        return value;
                    }
                }
            }
        }
        return null;
    }

}
