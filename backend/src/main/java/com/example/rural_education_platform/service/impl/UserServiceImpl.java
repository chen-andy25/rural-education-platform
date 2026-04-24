package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.CreateUserDTO;
import com.example.rural_education_platform.dto.PageDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UpdateUserDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.dto.UserPageQueryDTO;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public PageDTO<UserDTO> getUserList(UserPageQueryDTO userPageQueryDTO) {
        int pageNum = userPageQueryDTO.getPage() != null && userPageQueryDTO.getPage() > 0
                ? userPageQueryDTO.getPage()
                : 1;
        int pageSize = userPageQueryDTO.getPageSize() != null && userPageQueryDTO.getPageSize() > 0
                ? userPageQueryDTO.getPageSize()
                : 10;
        String keyword = StringUtils.hasText(userPageQueryDTO.getKeyword()) ? userPageQueryDTO.getKeyword().trim() : null;
        String role = userPageQueryDTO.getRole();
        Boolean status = userPageQueryDTO.getStatus();

        Page<User> page = new Page<>(pageNum, pageSize);

        QueryWrapper<User> userQueryWrapper = new QueryWrapper<>();
        userQueryWrapper.eq(StringUtils.hasText(role), "role", role)
                .eq(status != null, "is_enabled", status)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like("name", keyword)
                        .or()
                        .like("username", keyword))
                .orderByDesc("created_at");
        IPage<User> usersPage = userMapper.selectPage(page, userQueryWrapper);

        List<UserDTO> userDTOS = new ArrayList<>();
        for (User user : usersPage.getRecords()) {
            UserDTO userDTO = new UserDTO();
            BeanUtils.copyProperties(user, userDTO);
            userDTOS.add(userDTO);
        }

        PageDTO<UserDTO> userDTOPage = new PageDTO<>();
        userDTOPage.setData(userDTOS);
        userDTOPage.setPageSize(pageSize);
        userDTOPage.setPage(pageNum);
        userDTOPage.setTotal(usersPage.getTotal());
        return userDTOPage;
    }

    @Override
    @Transactional
    public Result createUser(CreateUserDTO createUserDTO) {
        String username = createUserDTO.getUsername();
        QueryWrapper<User> userQueryWrapper = new QueryWrapper<>();
        userQueryWrapper.eq("username", username);
        User user = userMapper.selectOne(userQueryWrapper);
        if (user != null) {
            throw AppException.conflict("用户已存在");
        }

        String rawPassword = StringUtils.hasText(createUserDTO.getPassword()) ? createUserDTO.getPassword() : "123456";
        String passwordEncode = passwordEncoder.encode(rawPassword);
        user = new User();
        BeanUtils.copyProperties(createUserDTO, user);
        user.setPasswordHash(passwordEncode);
        user.setIsEnabled(createUserDTO.getIsEnabled() == null || createUserDTO.getIsEnabled() != 0);

        userMapper.insert(user);

        userQueryWrapper.eq("username", username);
        User userReturn = userMapper.selectOne(userQueryWrapper);
        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(userReturn, userDTO);

        return Result.ok(userDTO);
    }

    @Transactional
    public Result updateUser(UpdateUserDTO updateUserDTO, Integer id) {
        QueryWrapper<User> userQueryWrapper = new QueryWrapper<>();
        userQueryWrapper.eq("id", id);
        User user = userMapper.selectOne(userQueryWrapper);

        if (user == null) {
            throw AppException.notFound("该用户不存在");
        }

        BeanUtil.copyProperties(updateUserDTO, user, "isEnabled");
        if (updateUserDTO.getIsEnabled() != null) {
            user.setIsEnabled(updateUserDTO.getIsEnabled() != 0);
        }
        user.setUpdatedAt(new Date());
        userMapper.updateById(user);

        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        return Result.ok(userDTO);
    }

    @Override
    @Transactional
    public Result updateUserStatus(Integer id, Boolean status) {
        QueryWrapper<User> userQueryWrapper = new QueryWrapper<>();
        userQueryWrapper.eq("id", id);
        User user = userMapper.selectOne(userQueryWrapper);
        if (user == null) {
            throw AppException.notFound("该用户不存在");
        }

        user.setIsEnabled(status != null && status);
        user.setUpdatedAt(new Date());
        userMapper.updateById(user);

        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        return Result.ok(userDTO);
    }
}
