package com.twithu.code0platform.core;

import com.twithu.code0platform.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AiCodeGeneratorFacadeTest {

    @Resource
    AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Test
    void generateAndSaveCode() {
        // File folderPath = aiCodeGeneratorFacade.generateAndSaveCode("生成一个简易计算器页面，不超过30行代码", CodeGenTypeEnum.HTML);
        File folderPath = aiCodeGeneratorFacade.generateAndSaveCode("生成一个登录页面，不超过20行代码", CodeGenTypeEnum.MULTI_FILE);
        System.out.println("生成文件目录为：" + folderPath.getAbsolutePath());
    }

    @Test
    void generateAndSaveCodeStream() {
        Flux<String> codeStream = aiCodeGeneratorFacade.generateAndSaveCodeStream("生成一个任务记录页面,不超过20行代码", CodeGenTypeEnum.HTML);
        //阻塞等待数据收集完成
        List<String> result = codeStream.collectList().block();
        Assertions.assertNotNull(result);
        String resultString = String.join("", result);
        Assertions.assertNotNull(resultString);

    }
}