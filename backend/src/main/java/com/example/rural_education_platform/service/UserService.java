package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.*;
import com.example.rural_education_platform.entity.User;

import java.util.List;

public interface UserService extends IService<User> {
    /**
     * 获取用户列表
     * 
     * @param userPageQueryDTO 查询条件
     * @return 用户列表
     */
    PageDTO<UserDTO> getUserList(UserPageQueryDTO userPageQueryDTO);

    /**
     * 创建用户
     * 
     * @param createUserDTO 创建用户的DTO
     * @return 创建结果
     */
    Result createUser(CreateUserDTO createUserDTO);

    /**
     * 更新用户
     * 
     * @param updateUserDTO 更新用户的DTO
     * @param id 用户ID
     * @return 更新结果
     */
    Result updateUser(UpdateUserDTO updateUserDTO,Integer id);

    /**
     * 更新用户状态
     * 
     * @param id 用户ID
     * @param status 状态
     * @return 更新结果
     */
    Result updateUserStatus(Integer id,Boolean status);
}
