package com.dianshang.service.auth;

import com.dianshang.domain.dto.auth.LoginResponse;

/**
 * 登录认证：账号密码校验、token 签发与解析
 */
public interface AuthService {

    /** 登录，成功返回 token 与用户信息 */
    LoginResponse login(String username, String password);

    /** 根据 token 取当前用户（无效返回 null） */
    LoginResponse me(String token);

    /** 退出登录 */
    void logout(String token);
}
