package com.example.rural_education_platform.service.impl;


import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.TeacherDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.vo.AIRecommendationVO;
import com.example.rural_education_platform.entity.AIRecommendation;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.AIRecommendationMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.AIRecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AIRecommendationServiceImpl extends ServiceImpl<AIRecommendationMapper, AIRecommendation> implements AIRecommendationService {
    @Autowired
    private AIRecommendationMapper aiRecommendationMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public Result getRecommendations() {
        QueryWrapper<AIRecommendation> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("created_at");
        List<AIRecommendation> recommendations = aiRecommendationMapper.selectList(queryWrapper);

        List<AIRecommendationVO> voList = new ArrayList<>();
        for (AIRecommendation recommendation : recommendations) {
            AIRecommendationVO vo = new AIRecommendationVO();
            BeanUtil.copyProperties(recommendation, vo);

            // 填充学生信息
            if (recommendation.getStudentId() != null) {
                Student student = studentMapper.selectById(recommendation.getStudentId());
                if (student != null) {
                    StudentDTO studentDTO = new StudentDTO();
                    BeanUtil.copyProperties(student, studentDTO);
                    User studentUser = userMapper.selectById(student.getUserId());
                    if (studentUser != null) {
                        UserDTO userDTO = new UserDTO();
                        BeanUtil.copyProperties(studentUser, userDTO);
                        studentDTO.setUser(userDTO);
                    }
                    vo.setStudent(studentDTO);
                }
            }

            // 填充教师信息
            if (recommendation.getRecommendedTeacherId() != null) {
                Teacher teacher = teacherMapper.selectById(recommendation.getRecommendedTeacherId());
                if (teacher != null) {
                    TeacherDTO teacherDTO = new TeacherDTO();
                    BeanUtil.copyProperties(teacher, teacherDTO);
                    User teacherUser = userMapper.selectById(teacher.getUserId());
                    if (teacherUser != null) {
                        UserDTO userDTO = new UserDTO();
                        BeanUtil.copyProperties(teacherUser, userDTO);
                        teacherDTO.setUser(userDTO);
                    }
                    vo.setTeacher(teacherDTO);
                }
            }

            voList.add(vo);
        }

        return Result.ok(voList);
    }
}
