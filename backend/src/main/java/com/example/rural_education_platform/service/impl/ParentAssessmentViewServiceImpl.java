package com.example.rural_education_platform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.PsychologicalAssessment;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.PsychologicalAssessmentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.ParentAssessmentViewService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import com.example.rural_education_platform.vo.parent.ParentPsychologyRowVO;
import com.example.rural_education_platform.vo.parent.ParentReportRowVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ParentAssessmentViewServiceImpl extends AbstractRoleAwareService<com.example.rural_education_platform.mapper.ParentMapper, Parent>
        implements ParentAssessmentViewService {

    private final StudentMapper studentMapper;
    private final PsychologicalAssessmentMapper psychologicalAssessmentMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public Result getReports() {
        ParentChildrenContext context = loadParentChildrenContext();
        if (context.childIds().isEmpty()) {
            return Result.ok(new ArrayList<>());
        }

        List<PsychologicalAssessment> assessments = psychologicalAssessmentMapper.selectList(
                new QueryWrapper<PsychologicalAssessment>()
                        .in("student_id", context.childIds())
                        .orderByDesc("assessment_date"));

        Map<Integer, ParentReportRowVO> latestRows = new LinkedHashMap<>();
        for (PsychologicalAssessment assessment : assessments) {
            if (latestRows.containsKey(assessment.getStudentId())) {
                continue;
            }
            ParentReportRowVO row = new ParentReportRowVO();
            row.setId(assessment.getId());
            row.setStudentId(assessment.getStudentId());
            row.setStudentName(resolveStudentName(context, assessment.getStudentId()));
            row.setScore(assessment.getScore());
            row.setAssessmentDate(assessment.getAssessmentDate());
            row.setComments(assessment.getComments());
            latestRows.put(assessment.getStudentId(), row);
        }
        return Result.ok(new ArrayList<>(latestRows.values()));
    }

    @Override
    @Transactional(readOnly = true)
    public Result getPsychologyRecords() {
        ParentChildrenContext context = loadParentChildrenContext();
        if (context.childIds().isEmpty()) {
            return Result.ok(new ArrayList<>());
        }

        List<PsychologicalAssessment> assessments = psychologicalAssessmentMapper.selectList(
                new QueryWrapper<PsychologicalAssessment>()
                        .in("student_id", context.childIds())
                        .orderByDesc("assessment_date"));

        List<Integer> assessorIds = new ArrayList<>();
        for (PsychologicalAssessment assessment : assessments) {
            if (assessment.getAssessorId() != null && !assessorIds.contains(assessment.getAssessorId())) {
                assessorIds.add(assessment.getAssessorId());
            }
        }
        Map<Integer, User> assessorMap = loadUsersById(assessorIds);

        List<ParentPsychologyRowVO> rows = new ArrayList<>();
        for (PsychologicalAssessment assessment : assessments) {
            User assessor = assessorMap.get(assessment.getAssessorId());

            ParentPsychologyRowVO row = new ParentPsychologyRowVO();
            row.setId(assessment.getId());
            row.setStudentId(assessment.getStudentId());
            row.setStudentName(resolveStudentName(context, assessment.getStudentId()));
            row.setScore(assessment.getScore());
            row.setAssessorName(assessor == null ? "未知评估者" : assessor.getName());
            row.setAssessorRole(assessor == null ? null : assessor.getRole());
            row.setRecommendations(assessment.getRecommendations());
            row.setAssessmentDate(assessment.getAssessmentDate());
            rows.add(row);
        }
        return Result.ok(rows);
    }

    private ParentChildrenContext loadParentChildrenContext() {
        Parent parent = requireParent();

        List<Student> children = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                .eq(Student::getGuardianId, parent.getId()));

        List<Integer> childIds = new ArrayList<>();
        List<Integer> userIds = new ArrayList<>();
        for (Student child : children) {
            childIds.add(child.getId());
            if (child.getUserId() != null) {
                userIds.add(child.getUserId());
            }
        }

        Map<Integer, User> childUsersByStudentId = new LinkedHashMap<>();
        if (!userIds.isEmpty()) {
            Map<Integer, User> usersById = loadUsersById(userIds);
            for (Student child : children) {
                childUsersByStudentId.put(child.getId(), usersById.get(child.getUserId()));
            }
        }
        return new ParentChildrenContext(childIds, childUsersByStudentId);
    }

    private Map<Integer, User> loadUsersById(List<Integer> userIds) {
        Map<Integer, User> users = new LinkedHashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return users;
        }
        for (User user : userMapper.selectBatchIds(userIds)) {
            users.put(user.getId(), user);
        }
        return users;
    }

    private String resolveStudentName(ParentChildrenContext context, Integer studentId) {
        User user = context.childUsersByStudentId().get(studentId);
        if (user != null && user.getName() != null) {
            return user.getName();
        }
        return "未知学生";
    }

    private record ParentChildrenContext(
            List<Integer> childIds,
            Map<Integer, User> childUsersByStudentId) {
    }
}
