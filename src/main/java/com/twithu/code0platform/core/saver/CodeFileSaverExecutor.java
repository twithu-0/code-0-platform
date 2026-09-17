package com.twithu.code0platform.core.saver;

import com.twithu.code0platform.ai.model.HtmlCodeResult;
import com.twithu.code0platform.ai.model.MultiFileCodeResult;
import com.twithu.code0platform.exception.BusinessException;
import com.twithu.code0platform.exception.ErrorCode;
import com.twithu.code0platform.model.enums.CodeGenTypeEnum;

import java.io.File;

public class CodeFileSaverExecutor {

    public static final HtmlCodeFileSaverTemplate htmlCodeFileSaverTemplate = new HtmlCodeFileSaverTemplate();
    public static final MultiFileCodeFileSaverTemplate multiFileCodeFileSaverTemplate = new MultiFileCodeFileSaverTemplate();

    public static File executeSaver(Object codeResult, CodeGenTypeEnum codeGenTypeEnum){
        return switch (codeGenTypeEnum){
            case HTML -> htmlCodeFileSaverTemplate.saveCode((HtmlCodeResult) codeResult);
            case MULTI_FILE -> multiFileCodeFileSaverTemplate.saveCode((MultiFileCodeResult) codeResult);
            default -> throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的生成代码类型: " + codeGenTypeEnum);
        };
    }
}
