package com.twithu.code0platform.core.saver;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.twithu.code0platform.constant.AppConstant;
import com.twithu.code0platform.exception.BusinessException;
import com.twithu.code0platform.exception.ErrorCode;
import com.twithu.code0platform.model.enums.CodeGenTypeEnum;

import java.io.File;
import java.nio.charset.StandardCharsets;

/**
 * 抽象代码文件保存器 - 模板方法模式
 * @param <T>
 */

public abstract class CodeFileSaverTemplate<T> {

    //文件保存的根目录
    protected static final String FILE_SAVE_ROOT_DIR = AppConstant.CODE_OUTPUT_ROOT_DIR;

    public final File saveCode(T result, Long appId){
        // 验证输入
        validateInput(result);
        // 构建唯一目录
        String baseDirPath = buildUniqueDir(appId);
        // 保存文件（子类提供实现）
        saveFiles(result, baseDirPath);
        // 返回保存目录文件对象
        return new File(baseDirPath);
    }

    protected void validateInput(T result){
        if (result == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "代码结果对象不能为空");
        }
    }

    protected final String buildUniqueDir(Long appId) {
        String codeType = getCodeType().getValue();
        String uniqueDirName = FILE_SAVE_ROOT_DIR + File.separator + codeType + "_" + appId;
        FileUtil.mkdir(uniqueDirName);
        return uniqueDirName;
    }

    protected final void writeToFile(String dirPath,String fileName, String content) {
        if (StrUtil.isNotBlank(content)){
            String filePath = dirPath + File.separator + fileName;
            FileUtil.writeString(content, filePath, StandardCharsets.UTF_8);
        }
    }

    /**
     * 获取代码类型-子类实现
     * @return
     */
    protected abstract CodeGenTypeEnum getCodeType();

    /**
     * 保存文件-子类实现
     * @param result
     * @param baseDirPath
     */
    protected abstract void saveFiles(T result, String baseDirPath);


}
