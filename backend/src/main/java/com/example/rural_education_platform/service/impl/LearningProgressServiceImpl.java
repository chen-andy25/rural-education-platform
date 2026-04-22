package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.dto.LearningProgressDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.LearningProgress;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.LearningProgressMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.service.DashboardRefreshService;
import com.example.rural_education_platform.service.LearningProgressService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class LearningProgressServiceImpl extends AbstractRoleAwareService<LearningProgressMapper, LearningProgress>
        implements LearningProgressService {

    private static final List<String> DASHBOARD_REFRESH_SCOPES = List.of("dashboard");

    @Autowired
    private LearningProgressMapper learningProgressMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private DashboardRefreshService dashboardRefreshService;

    @Override
    @Transactional(readOnly = true)
    public Result getLearningProgress() {
        return Result.ok(toDTOList(findByStudentId(requireStudent().getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Result getStudentLearningProgress(Integer studentId) {
        Integer teacherId = requireTeacher().getId();
        if (!hasActiveRelationship(teacherId, studentId)) {
            throw AppException.forbidden("该学生与当前教师未建立有效关系");
        }
        return Result.ok(toDTOList(findByStudentId(studentId)));
    }

    @Override
    @Transactional
    public Result saveStudentLearningProgress(Integer studentId, LearningProgressDTO learningProgressDTO) {
        Integer teacherId = requireTeacher().getId();
        if (!hasActiveRelationship(teacherId, studentId)) {
            throw AppException.forbidden("该学生与当前教师未建立有效关系");
        }
        if (learningProgressDTO == null || !StringUtils.hasText(learningProgressDTO.getSubject())) {
            throw AppException.badRequest("科目不能为空");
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
        dashboardRefreshService.refreshForTeacherStudent(teacherId, studentId, DASHBOARD_REFRESH_SCOPES);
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

    private boolean hasActiveRelationship(Integer teacherId, Integer studentId) {
        if (studentId == null) {
            return false;
        }
        Long count = teacherStudentMatchMapper.selectCount(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacherId)
                        .eq(TeacherStudentMatch::getStudentId, studentId)
                        .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES));
        return count != null && count > 0;
    }
}
