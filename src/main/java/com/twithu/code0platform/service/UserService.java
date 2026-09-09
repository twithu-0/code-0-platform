package com.twithu.code0platform.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.twithu.code0platform.entity.User;
import com.twithu.code0platform.model.dto.user.UserQueryRequest;
import com.twithu.code0platform.model.vo.LoginUserVO;
import com.twithu.code0platform.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * 用户 服务层。
 *
 * @author Twithu
 */
public interface UserService extends IService<User> {

    /**
     * return 用户注册id
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);

    String getEncryptPassword(String password);

    LoginUserVO getLoginUserVO(User user);

    LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request);

    User getLoginUser(HttpServletRequest request);

    boolean userLogout(HttpServletRequest request);

    UserVO getUserVO(User user);

    List<UserVO> getUserVOList(List<User> userList);

    QueryWrapper getQueryWrapper(UserQueryRequest userQueryRequest);

}
