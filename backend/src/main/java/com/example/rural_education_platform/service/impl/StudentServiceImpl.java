package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.rural_education_platform.assembler.StudentViewAssembler;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.dto.PsychologicalAssessmentDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.PsychologicalAssessment;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.PsychologicalAssessmentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.StudentService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import com.example.rural_education_platform.vo.teacher.TeacherStudentRowVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentServiceImpl extends AbstractRoleAwareService<StudentMapper, Student> implements StudentService {

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ParentMapper parentMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private PsychologicalAssessmentMapper psychologicalAssessmentMapper;

    @Autowired
    private StudentViewAssembler studentViewAssembler;

    @Override
    @Transactional(readOnly = true)
    public Result getStudents(String keyword) {
        Teacher teacher = requireTeacher();
        QueryWrapper<TeacherStudentMatch> matchQuery = new QueryWrapper<>();
        matchQuery.eq("teacher_id", teacher.getId())
                .in("status", MatchStatusConstants.ACTIVE_STATUSES)
                .orderByDesc("updated_at")
                .orderByDesc("id");
        List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(matchQuery);

        Map<Integer, String> matchStatusByStudentId = new LinkedHashMap<>();
        for (TeacherStudentMatch match : matches) {
            if (match.getStudentId() != null) {
                matchStatusByStudentId.putIfAbsent(match.getStudentId(), match.getStatus());
            }
        }

        if (matchStatusByStudentId.isEmpty()) {
            return Result.ok(new ArrayList<>());
        }

        QueryWrapper<Student> studentQuery = new QueryWrapper<>();
        studentQuery.in("id", matchStatusByStudentId.keySet());
        if (StringUtils.hasText(keyword)) {
            String trimmedKeyword = keyword.trim();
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
        Map<Integer, Student> studentById = new LinkedHashMap<>();
        for (Student student : students) {
            studentById.put(student.getId(), student);
        }

        List<TeacherStudentRowVO> rows = new ArrayList<>();
        for (Integer studentId : matchStatusByStudentId.keySet()) {
            Student student = studentById.get(studentId);
            if (student == null) {
                continue;
            }
            StudentDTO studentDTO = toStudentDTO(student);
            rows.add(studentViewAssembler.toTeacherStudentRow(studentDTO, matchStatusByStudentId.get(studentId)));
        }

        return Result.ok(rows);
    }

    @Override
    @Transactional(readOnly = true)
    public Result getStudentById(Integer id) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            throw AppException.notFound("学生不存在");
        }
        return Result.ok(toStudentDTO(student));
    }

    @Override
    @Transactional
    public Result updateStudent(Integer id, StudentDTO studentDTO) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            throw AppException.notFound("学生不存在");
        }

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
        student.setUpdatedAt(new Date());
        studentMapper.updateById(student);
        return getStudentById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Result getStudentAssessments(Integer id) {
        QueryWrapper<PsychologicalAssessment> query = new QueryWrapper<>();
        query.eq("student_id", id)
                .orderByDesc("assessment_date");
        List<PsychologicalAssessment> assessments = psychologicalAssessmentMapper.selectList(query);

        List<PsychologicalAssessmentDTO> dtoList = new ArrayList<>();
        for (PsychologicalAssessment assessment : assessments) {
            PsychologicalAssessmentDTO dto = new PsychologicalAssessmentDTO();
            BeanUtil.copyProperties(assessment, dto);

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

    private StudentDTO toStudentDTO(Student student) {
        StudentDTO dto = new StudentDTO();
        BeanUtil.copyProperties(student, dto);

        User user = userMapper.selectById(student.getUserId());
        if (user != null) {
            UserDTO userDTO = new UserDTO();
            BeanUtil.copyProperties(user, userDTO);
            dto.setUser(userDTO);
        }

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
        return dto;
    }
}
