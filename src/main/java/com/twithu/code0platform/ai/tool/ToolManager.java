package com.twithu.code0platform.ai.tool;

import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

@Slf4j
public class ToolManager {
    // 工具名称和工具实例的映射
    private static final Map<String, BaseTool> toolMap = new HashMap<>();

    static{
        toolMap.put(new FileDeleteTool().getToolName(), new FileDeleteTool());
        toolMap.put(new FileDirReadTool().getToolName(), new FileDirReadTool());
        toolMap.put(new FileModifyTool().getToolName(), new FileModifyTool());
        toolMap.put(new FileReadTool().getToolName(), new FileReadTool());
        toolMap.put(new FileWriteTool().getToolName(), new FileWriteTool());
    }

    public static BaseTool getTool(String toolName) {
        return toolMap.get(toolName);
    }

    /**
     * 获取所有工具，需返回数组，不能是集合，不然LangChain4j的AI Service无法正确注入工具
     */
    public static BaseTool[] getAllTools(){
        return toolMap.values().toArray(new BaseTool[0]);
    }


}
