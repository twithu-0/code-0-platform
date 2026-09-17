package com.twithu.code0platform.core.parser;

/**
 * 代码解析器策略接口
 * @param <T>
 */
public interface CodeParser<T> {

    T parseCode(String codeContent);
}
