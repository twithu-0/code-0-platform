package com.twithu.code0platform.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.twithu.code0platform.entity.App;
import com.twithu.code0platform.entity.User;
import com.twithu.code0platform.model.dto.app.AppQueryRequest;
import com.twithu.code0platform.model.vo.AppVO;
import reactor.core.publisher.Flux;

import java.io.Serializable;
import java.util.List;

/**
 * 应用 服务层。
 *
 * @author Twithu
 */
public interface AppService extends IService<App> {

    AppVO getAppVO(App app);

    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);

    List<AppVO> getAppVOList(List<App> appList);

    /**
     * 通过聊天生成业务代码
     * @param appId 应用id
     * @param message 生成提示词
     * @param loginUser 登录用户
     */
    Flux<String> chatToGenCode(Long appId, String message, User loginUser, boolean useAgent);

    String deployApp(Long appId, User loginUser);

    boolean removeById(Serializable id);
}
