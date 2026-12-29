package com.dianshang.service.auth.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dianshang.common.BusinessException;
import com.dianshang.domain.dto.auth.LoginResponse;
import com.dianshang.domain.entity.SysUser;
import com.dianshang.domain.mapper.SysUserMapper;
import com.dianshang.service.auth.AuthService;
import com.dianshang.service.auth.PasswordUtil;
import com.dianshang.service.auth.TokenStore;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;
    private final TokenStore tokenStore;

    public AuthServiceImpl(SysUserMapper sysUserMapper, TokenStore tokenStore) {
        this.sysUserMapper = sysUserMapper;
        this.tokenStore = tokenStore;
    }

    @Override
    public LoginResponse login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BusinessException("请输入账号和密码");
        }
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim())
                .last("LIMIT 1"));
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException("账号不存在或已停用");
        }
        if (!PasswordUtil.hash(password).equals(user.getPassword())) {
            throw new BusinessException("密码错误");
        }
        LoginResponse resp = toResponse(user);
        resp.setToken(tokenStore.createToken(user.getId()));
        return resp;
    }

    @Override
    public LoginResponse me(String token) {
        Long userId = tokenStore.getUserId(token);
        if (userId == null) {
            return null;
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            return null;
        }
        return toResponse(user);
    }

    @Override
    public void logout(String token) {
        tokenStore.remove(token);
    }

    private LoginResponse toResponse(SysUser user) {
        LoginResponse resp = new LoginResponse();
        resp.setUsername(user.getUsername());
        resp.setDisplayName(user.getDisplayName());
        resp.setRole(user.getRole());
        return resp;
    }
}
