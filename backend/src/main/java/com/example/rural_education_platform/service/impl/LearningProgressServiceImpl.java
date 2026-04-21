package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.LearningProgressDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.entity.LearningProgress;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.mapper.LearningProgressMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.service.LearningProgressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class LearningProgressServiceImpl extends ServiceImpl<LearningProgressMapper, LearningProgress> implements LearningProgressService {

    @Autowired
    private LearningProgressMapper learningProgressMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Override
    public Result getLearningProgress() {
        UserContextDTO currentUser = currentUser();
        Student student = requireStudent(currentUser);
        return Result.ok(toDTOList(findByStudentId(student.getId())));
    }

    @Override
    public Result getStudentLearningProgress(Integer studentId) {
        UserContextDTO currentUser = currentUser();
        Teacher teacher = requireTeacher(currentUser);
        if (!isMatchedStudent(teacher.getId(), studentId)) {
            return Result.fail("该学生与当前教师未匹配");
        }
        return Result.ok(toDTOList(findByStudentId(studentId)));
    }

    @Override
    @Transactional
    public Result saveStudentLearningProgress(Integer studentId, LearningProgressDTO learningProgressDTO) {
        UserContextDTO currentUser = currentUser();
        Teacher teacher = requireTeacher(currentUser);
        if (!isMatchedStudent(teacher.getId(), studentId)) {
            return Result.fail("该学生与当前教师未匹配");
        }
        if (learningProgressDTO == null || !StringUtils.hasText(learningProgressDTO.getSubject())) {
            return Result.fail("科目不能为空");
        }

        LearningProgress existing = learningProgressMapper.selectOne(
                new LambdaQueryWrapper<LearningProgress>()
                        .eq(LearningProgress::getStudentId, studentId)
                        .eq(LearningProgress::getSubject, learningProgressDTO.getSubject().trim())
                        .last("limit 1"));

        if (existing == null) {
            existing = new LearningProgress();
            existing.setStudentId(studentId);
            existing.setSubject(learningProgressDTO.getSubject().trim());
            existing.setCreatedAt(new Date());
        }

        existing.setProgress(learningProgressDTO.getProgress());
        existing.setTargetScore(learningProgressDTO.getTargetScore());
        existing.setNotes(learningProgressDTO.getNotes());
        existing.setLastUpdated(new Date());

        if (existing.getId() == null) {
            learningProgressMapper.insert(existing);
        } else {
            learningProgressMapper.updateById(existing);
        }

        LearningProgressDTO dto = new LearningProgressDTO();
        BeanUtil.copyProperties(learningProgressMapper.selectById(existing.getId()), dto);
        return Result.ok(dto);
    }

    private List<LearningProgress> findByStudentId(Integer studentId) {
        return learningProgressMapper.selectList(
                new LambdaQueryWrapper<LearningProgress>()
                        .eq(LearningProgress::getStudentId, studentId)
                        .orderByDesc(LearningProgress::getLastUpdated)
                        .orderByDesc(LearningProgress::getId));
    }

    private List<LearningProgressDTO> toDTOList(List<LearningProgress> progressList) {
        List<LearningProgressDTO> dtoList = new ArrayList<>();
        for (LearningProgress progress : progressList) {
            LearningProgressDTO dto = new LearningProgressDTO();
            BeanUtil.copyProperties(progress, dto);
            dtoList.add(dto);
        }
        return dtoList;
    }

    private boolean isMatchedStudent(Integer teacherId, Integer studentId) {
        if (studentId == null) {
            return false;
        }
        Long count = teacherStudentMatchMapper.selectCount(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacherId)
                        .eq(TeacherStudentMatch::getStudentId, studentId)
                        .eq(TeacherStudentMatch::getStatus, "matched"));
        return count != null && count > 0;
    }

    private UserContextDTO currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return principal instanceof UserContextDTO userContextDTO ? userContextDTO : null;
    }

    private Student requireStudent(UserContextDTO currentUser) {
        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getUserId, currentUser.getUserId())
                .last("limit 1"));
        if (student == null) {
            throw new IllegalStateException("学生信息不存在");
        }
        return student;
    }

    private Teacher requireTeacher(UserContextDTO currentUser) {
        Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getUserId, currentUser.getUserId())
                .last("limit 1"));
        if (teacher == null) {
            throw new IllegalStateException("教师信息不存在");
        }
        return teacher;
    }
}
