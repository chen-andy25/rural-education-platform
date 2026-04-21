package com.example.rural_education_platform.assembler;

import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.vo.admin.AdminUserRowVO;
import org.springframework.stereotype.Component;

@Component
public class UserViewAssembler {

    public AdminUserRowVO toAdminUserRow(UserDTO userDTO) {
        AdminUserRowVO row = new AdminUserRowVO();
        if (userDTO == null) {
            return row;
        }
        row.setId(userDTO.getId());
        row.setUsername(userDTO.getUsername());
        row.setRole(userDTO.getRole());
        row.setName(userDTO.getName());
        row.setPhone(userDTO.getPhone());
        row.setEmail(userDTO.getEmail());
        row.setIsEnabled(userDTO.getIsEnabled());
        return row;
    }
}
