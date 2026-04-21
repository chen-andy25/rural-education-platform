package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.*;
import com.example.rural_education_platform.entity.*;
import com.example.rural_education_platform.mapper.*;
import com.example.rural_education_platform.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class StudentServiceImpl extends ServiceImpl<StudentMapper, Student> implements StudentService {
    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ParentMapper parentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private PsychologicalAssessmentMapper psychologicalAssessmentMapper;

    /**
     * 获取学生列表
     * 
     * @param keyword 搜索关键词
     * @return 学生列表
     */
    @Override
    public Result getStudents(String keyword) {
        // 获取当前登录用户信息
        UserContextDTO currentUser = (UserContextDTO) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        if (currentUser == null) {
            return Result.fail("未登录");
        }

        // 获取教师信息
        QueryWrapper<Teacher> teacherQuery = new QueryWrapper<>();
        teacherQuery.eq("user_id", currentUser.getUserId());
        Teacher teacher = teacherMapper.selectOne(teacherQuery);

        List<StudentDTO> studentDTOList = new ArrayList<>();

        if (teacher != null) {
            // 先获取与该教师匹配的学生ID
            QueryWrapper<TeacherStudentMatch> matchQuery = new QueryWrapper<>();
            matchQuery.eq("teacher_id", teacher.getId())
                    .eq("status", "matched");
            List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(matchQuery);

            List<Integer> studentIds = new ArrayList<>();
            for (TeacherStudentMatch match : matches) {
                studentIds.add(match.getStudentId());
            }

            if (studentIds.isEmpty()) {
                return Result.ok(studentDTOList);
            }
            // 查询学生信息
            QueryWrapper<Student> studentQuery = new QueryWrapper<>();
            studentQuery.in("id", studentIds);
            if (StringUtils.hasText(keyword)) {
                String trimmedKeyword = keyword.trim();
                // 需要通过用户表查询姓名
                QueryWrapper<User> userQuery = new QueryWrapper<>();
                userQuery.and(wrapper -> wrapper.like("name", trimmedKeyword).or().like("username", trimmedKeyword));
                List<User> users = userMapper.selectList(userQuery);
                List<Integer> userIds = new ArrayList<>();
                for (User user : users) {
                    userIds.add(user.getId());
                }
                if (!userIds.isEmpty()) {
                    studentQuery.and(wrapper -> wrapper.like("school", trimmedKeyword).or().in("user_id", userIds));
                } else {
                    studentQuery.like("school", trimmedKeyword);
                }
            }

            List<Student> students = studentMapper.selectList(studentQuery);

            // 转换为DTO并填充用户信息
            for (Student student : students) {
                StudentDTO dto = new StudentDTO();
                BeanUtil.copyProperties(student, dto);

                // 填充用户信息
                User user = userMapper.selectById(student.getUserId());
                if (user != null) {
                    UserDTO userDTO = new UserDTO();
                    BeanUtil.copyProperties(user, userDTO);
                    dto.setUser(userDTO);
                }

                // 填充监护人信息
                if (student.getGuardianId() != null) {
                    Parent parent = parentMapper.selectById(student.getGuardianId());
                    if (parent != null) {
                        User guardianUser = userMapper.selectById(parent.getUserId());
                        if (guardianUser != null) {
                            UserDTO guardianDTO = new UserDTO();
                            BeanUtil.copyProperties(guardianUser, guardianDTO);
                            dto.setGuardian(guardianDTO);
                        }
                    }
                }

                studentDTOList.add(dto);
            }

        }

        return Result.ok(studentDTOList);
    }

    /**
     * 根据ID获取学生信息
     * 
     * @param id 学生ID
     * @return 学生信息
     */
    @Override
    public Result getStudentById(Integer id) {
        // 查询学生信息
        Student student = studentMapper.selectById(id);
        if (student == null) {
            return Result.fail("学生不存在");
        }

        // 转换为DTO
        StudentDTO dto = new StudentDTO();
        BeanUtil.copyProperties(student, dto);

        // 填充用户信息
        User user = userMapper.selectById(student.getUserId());
        if (user != null) {
            UserDTO userDTO = new UserDTO();
            BeanUtil.copyProperties(user, userDTO);
            dto.setUser(userDTO);
        }

        // 填充监护人信息
        if (student.getGuardianId() != null) {
            Parent parent = parentMapper.selectById(student.getGuardianId());
            if (parent != null) {
                User guardianUser = userMapper.selectById(parent.getUserId());
                if (guardianUser != null) {
                    UserDTO guardianDTO = new UserDTO();
                    BeanUtil.copyProperties(guardianUser, guardianDTO);
                    dto.setGuardian(guardianDTO);
                }
            }
        }

        return Result.ok(dto);
    }

    /**
     * 更新学生信息
     * 
     * @param id         学生ID
     * @param studentDTO 学生信息DTO
     * @return 更新结果
     */
    @Override
    public Result updateStudent(Integer id, StudentDTO studentDTO) {
        // 查询学生信息
        Student student = studentMapper.selectById(id);
        if (student == null) {
            return Result.fail("学生不存在");
        }

        // 只允许更新部分字段
        if (studentDTO.getAge() != null) {
            student.setAge(studentDTO.getAge());
        }
        if (StringUtils.hasText(studentDTO.getGrade())) {
            student.setGrade(studentDTO.getGrade());
        }
        if (StringUtils.hasText(studentDTO.getSchool())) {
            student.setSchool(studentDTO.getSchool());
        }
        if (StringUtils.hasText(studentDTO.getLearningNeeds())) {
            student.setLearningNeeds(studentDTO.getLearningNeeds());
        }
        if (StringUtils.hasText(studentDTO.getPsychologicalStatus())) {
            student.setPsychologicalStatus(studentDTO.getPsychologicalStatus());
        }

        // 更新时间
        student.setUpdatedAt(new Date());
        studentMapper.updateById(student);

        // 返回更新后的DTO
        return getStudentById(id);
    }

    /**
     * 获取学生的心理评估记录
     * 
     * @param id 学生ID
     * @return 评估记录
     */
    @Override
    public Result getStudentAssessments(Integer id) {
        // 查询学生的心理评估记录，按评估日期降序排列
        QueryWrapper<PsychologicalAssessment> query = new QueryWrapper<>();
        query.eq("student_id", id)
                .orderByDesc("assessment_date");
        List<PsychologicalAssessment> assessments = psychologicalAssessmentMapper.selectList(query);

        List<PsychologicalAssessmentDTO> dtoList = new ArrayList<>();
        for (PsychologicalAssessment assessment : assessments) {
            PsychologicalAssessmentDTO dto = new PsychologicalAssessmentDTO();
            BeanUtil.copyProperties(assessment, dto);

            // 填充评估者信息
            User assessor = userMapper.selectById(assessment.getAssessorId());
            if (assessor != null) {
                UserDTO assessorDTO = new UserDTO();
                BeanUtil.copyProperties(assessor, assessorDTO);
                dto.setAssessor(assessorDTO);
            }

            dtoList.add(dto);
        }

        return Result.ok(dtoList);
    }
}
