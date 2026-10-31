package com.twithu.code0platform.langgraph4j.tools;

import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.twithu.code0platform.langgraph4j.enums.ImageCategoryEnum;
import com.twithu.code0platform.langgraph4j.model.ImageResource;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
@Slf4j
@Component
public class IllustrationTool {

    private static final String URL =  "https://pixabay.com/api/?&lang=zh&image_type=photo&pretty=true";

    @Value("${tools.pixabay.api-key}")
    private String apiKey;

    @Tool("搜索插画图片，用于网站美化和装饰")
    public List<ImageResource> searchIllustrations(@P("搜索关键词") String keyword) {
        List<ImageResource> resourceList = new ArrayList<>();
        int returnNum = 3;
        String searchUrl = URL + "&key=" + apiKey + "&per_page=" + returnNum + "&q=" + keyword;
        String res = HttpUtil.get(searchUrl);
        JSONObject jsonObject = JSONUtil.parseObj(res);
        JSONArray hits = jsonObject.getJSONArray("hits");
        JSONObject hitObj = (JSONObject) hits.getFirst();
        resourceList.add(ImageResource.builder()
                .url(hitObj.getStr("previewURL"))
                .description(keyword)
                .category(ImageCategoryEnum.ILLUSTRATION)
                .build());
        return resourceList;
    }


    public static void main(String[] args) {
        String url = "https://pixabay.com/api/?key=58854138-e5d4d8f0d4c1828b31b2b64b9&lang=zh&q=篮球&image_type=photo&pretty=true&per_page=5";
        String res = HttpUtil.get(url);
        JSONObject jsonObject = JSONUtil.parseObj(res);
        JSONArray hits = jsonObject.getJSONArray("hits");
        for (Object hit : hits) {
            JSONObject hitObj = (JSONObject) hit;
            System.out.println(hitObj.getStr("previewURL"));

        }
    }
}
