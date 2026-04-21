package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.DTO.*;
import com.example.rural_education_platform.VO.LoginResponseVO;
import com.example.rural_education_platform.entity.AuthRefreshToken;

public interface AuthRefreshTokenService extends IService<AuthRefreshToken> {
    /**
     * 用户登录
     * 
     * @param loginDTO 登录信息DTO
     * @return 登录结果，包含token和用户信息
     */
    Result login(LoginDTO loginDTO);

    /**
     * 用户注册
     * 
     * @param registerDTO 注册信息DTO
     * @return 注册结果
     */
    Result register(RegisterDTO registerDTO);

    /**
     * 修改用户信息
     * 
     * @param profileUpdateDTO 用户信息更新DTO
     * @param userContextDTO   当前用户上下文信息
     * @return 更新结果
     */
    Result updateProfile(ProfileUpdateDTO profileUpdateDTO, UserContextDTO userContextDTO);

    /**
     * 获取用户信息
     * 
     * @param userContextDTO 当前用户上下文信息
     * @return 用户信息
     */
    Result getUserInfo(UserContextDTO userContextDTO);

    /**
     * 刷新token
     * 
     * @param token 当前token
     * @return 新的token
     */
    Result refreshToken(String token);

    /**
     * 用户登出
     * 
     * @param token 当前token
     */
    void logout(String token);
}
