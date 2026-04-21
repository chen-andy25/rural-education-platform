package com.example.rural_education_platform.controller.admin;

import com.example.rural_education_platform.assembler.PageResponseAssembler;
import com.example.rural_education_platform.assembler.UserViewAssembler;
import com.example.rural_education_platform.dto.CreateUserDTO;
import com.example.rural_education_platform.dto.PageDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UpdateUserDTO;
import com.example.rural_education_platform.dto.UpdateUserStatusDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.dto.UserPageQueryDTO;
import com.example.rural_education_platform.service.UserService;
import com.example.rural_education_platform.vo.admin.AdminUserRowVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private PageResponseAssembler pageResponseAssembler;

    @Autowired
    private UserViewAssembler userViewAssembler;

    @GetMapping
    public Result getUserList(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        UserPageQueryDTO userPageQueryDTO = new UserPageQueryDTO();
        userPageQueryDTO.setRole(role);
        userPageQueryDTO.setKeyword(keyword);
        userPageQueryDTO.setStatus(status == null ? null : status != 0);
        userPageQueryDTO.setPage(page);
        userPageQueryDTO.setPageSize(pageSize);

        PageDTO<UserDTO> pageDTO = userService.getUserList(userPageQueryDTO);
        return Result.ok(pageResponseAssembler.toPageResponse(pageDTO, userViewAssembler::toAdminUserRow));
    }

    @PostMapping
    public Result createUser(@RequestBody CreateUserDTO createUserDTO) {
        return toRowResult(userService.createUser(createUserDTO));
    }

    @PutMapping("/{id}")
    public Result updateUser(@RequestBody UpdateUserDTO updateUserDTO, @PathVariable Integer id) {
        return toRowResult(userService.updateUser(updateUserDTO, id));
    }

    @PatchMapping("/{id}/status")
    public Result updateUserStatus(@PathVariable Integer id, @RequestBody UpdateUserStatusDTO statusDTO) {
        Integer status = statusDTO == null ? null : statusDTO.getIsEnabled();
        return toRowResult(userService.updateUserStatus(id, status == null ? null : status != 0));
    }

    private Result toRowResult(Result result) {
        if (Boolean.TRUE.equals(result.getSuccess()) && result.getData() instanceof UserDTO userDTO) {
            AdminUserRowVO row = userViewAssembler.toAdminUserRow(userDTO);
            return result.setDataAndReturn(row);
        }
        return result;
    }
}
