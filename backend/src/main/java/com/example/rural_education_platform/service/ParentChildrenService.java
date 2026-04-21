package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.BindChildDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UpdateChildDTO;
import com.example.rural_education_platform.entity.Student;

public interface ParentChildrenService extends IService<Student> {
    /**
     * 获取孩子列表
     * 
     * @param keyword  搜索关键词
     * @param page     页码
     * @param pageSize 每页数量
     * @return 孩子列表
     */
    Result getChildren(String keyword, Integer page, Integer pageSize);

    /**
     * 绑定孩子
     * 
     * @param bindChildDTO 绑定孩子的DTO
     * @return 绑定结果
     */
    Result bindChild(BindChildDTO bindChildDTO);

    /**
     * 更新孩子信息
     * 
     * @param studentId  学生ID
     * @param updateChildDTO 孩子资料更新参数
     * @return 更新结果
     */
    Result updateChild(Integer studentId, UpdateChildDTO updateChildDTO);

    /**
     * 解绑孩子
     * 
     * @param studentId 学生ID
     * @return 解绑结果
     */
    Result unbindChild(Integer studentId);
}
