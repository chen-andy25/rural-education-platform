package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.dto.CreateAssessmentDTO;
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
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.DashboardRefreshService;
import com.example.rural_education_platform.service.PsychologicalAssessmentService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import com.example.rural_education_platform.vo.WellbeingSummaryVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class PsychologicalAssessmentServiceImpl extends
        AbstractRoleAwareService<PsychologicalAssessmentMapper, PsychologicalAssessment>
        implements PsychologicalAssessmentService {

    private static final List<String> DASHBOARD_REFRESH_SCOPES = List.of("dashboard");

    @Autowired
    private PsychologicalAssessmentMapper assessmentMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherStudentMatchMapper matchMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ParentMapper parentMapper;

    @Autowired
    private DashboardRefreshService dashboardRefreshService;

    @Override
    @Transactional(readOnly = true)
    public Result getAssessments() {
        Teacher teacher = requireTeacher();

        List<TeacherStudentMatch> matches = matchMapper.selectList(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacher.getId())
                        .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES));

        List<Integer> studentIds = new ArrayList<>();
        for (TeacherStudentMatch match : matches) {
            studentIds.add(match.getStudentId());
        }
        if (studentIds.isEmpty()) {
            return Result.ok(new ArrayList<>());
        }

        List<PsychologicalAssessmentDTO> dtoList = new ArrayList<>();
        List<PsychologicalAssessment> assessments = assessmentMapper.selectList(
                new QueryWrapper<PsychologicalAssessment>()
                        .in("student_id", studentIds)
                        .orderByDesc("assessment_date"));
        for (PsychologicalAssessment assessment : assessments) {
            dtoList.add(toAssessmentDTO(assessment));
        }
        return Result.ok(dtoList);
    }

    @Override
    @Transactional
    public Result createAssessment(CreateAssessmentDTO dto) {
        Teacher teacher = requireTeacher();

        if (dto == null || dto.getStudentId() == null) {
            throw AppException.badRequest("学生 ID 不能为空");
        }
        Student student = studentMapper.selectById(dto.getStudentId());
        if (student == null) {
            throw AppException.notFound("学生不存在");
        }

        TeacherStudentMatch match = matchMapper.selectOne(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacher.getId())
                        .eq(TeacherStudentMatch::getStudentId, student.getId())
                        .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES)
                        .last("limit 1"));
        if (match == null) {
            throw AppException.forbidden("该学生与您没有有效关系");
        }

        PsychologicalAssessment assessment = new PsychologicalAssessment();
        assessment.setStudentId(student.getId());
        assessment.setAssessorId(currentUser().getUserId());
        assessment.setScore(dto.getScore());
        assessment.setComments(dto.getComments());
        assessment.setRecommendations(dto.getRecommendations());
        assessment.setAssessmentDate(dto.getAssessmentDate() != null ? dto.getAssessmentDate() : new Date());
        assessment.setCreatedAt(new Date());
        assessment.setUpdatedAt(new Date());
        assessmentMapper.insert(assessment);

        dashboardRefreshService.refreshForTeacherStudent(teacher.getId(), student.getId(), DASHBOARD_REFRESH_SCOPES);
        return Result.ok(toAssessmentDTO(assessmentMapper.selectById(assessment.getId())));
    }

    @Override
    @Transactional
    public Result updateAssessment(Integer id, CreateAssessmentDTO dto) {
        PsychologicalAssessment assessment = assessmentMapper.selectById(id);
        if (assessment == null) {
            throw AppException.notFound("评估记录不存在");
        }
        if (!assessment.getAssessorId().equals(currentUser().getUserId())) {
            throw AppException.forbidden("您没有权限更新此评估记录");
        }

        if (dto.getScore() != null) {
            assessment.setScore(dto.getScore());
        }
        if (dto.getComments() != null) {
            assessment.setComments(dto.getComments());
        }
        if (dto.getRecommendations() != null) {
            assessment.setRecommendations(dto.getRecommendations());
        }
        if (dto.getAssessmentDate() != null) {
            assessment.setAssessmentDate(dto.getAssessmentDate());
        }
        assessment.setUpdatedAt(new Date());
        assessmentMapper.updateById(assessment);

        Teacher teacher = requireTeacher();
        dashboardRefreshService.refreshForTeacherStudent(teacher.getId(), assessment.getStudentId(), DASHBOARD_REFRESH_SCOPES);
        return Result.ok(toAssessmentDTO(assessmentMapper.selectById(id)));
    }

    @Override
    @Transactional(readOnly = true)
    public Result getWellbeingSummary() {
        Student student = requireStudent();

        List<PsychologicalAssessment> assessments = assessmentMapper.selectList(
                new QueryWrapper<PsychologicalAssessment>()
                        .eq("student_id", student.getId())
                        .orderByDesc("assessment_date"));

        WellbeingSummaryVO summary = new WellbeingSummaryVO();
        summary.setRecentAssessments(new ArrayList<>());
        summary.setAverageScore(0.0);
        summary.setTotalAssessments(assessments.size());

        if (assessments.isEmpty()) {
            return Result.ok(summary);
        }

        double total = 0.0;
        List<PsychologicalAssessmentDTO> dtoList = new ArrayList<>();
        for (PsychologicalAssessment assessment : assessments) {
            if (assessment.getScore() != null) {
                total += assessment.getScore();
            }
            dtoList.add(toAssessmentDTO(assessment));
        }

        summary.setAverageScore(total / assessments.size());
        summary.setRecentAssessments(dtoList.size() > 5 ? dtoList.subList(0, 5) : dtoList);
        return Result.ok(summary);
    }

    @Override
    @Transactional(readOnly = true)
    public Result getCurrentStudentAssessments() {
        Student student = requireStudent();

        List<PsychologicalAssessmentDTO> dtoList = new ArrayList<>();
        List<PsychologicalAssessment> assessments = assessmentMapper.selectList(
                new QueryWrapper<PsychologicalAssessment>()
                        .eq("student_id", student.getId())
                        .orderByDesc("assessment_date"));
        for (PsychologicalAssessment assessment : assessments) {
            dtoList.add(toAssessmentDTO(assessment));
        }
        return Result.ok(dtoList);
    }

    @Override
    @Transactional
    public Result submitAssessment(CreateAssessmentDTO dto) {
        Student student = requireStudent();

        PsychologicalAssessment assessment = new PsychologicalAssessment();
        assessment.setStudentId(student.getId());
        assessment.setAssessorId(currentUser().getUserId());
        assessment.setScore(dto.getScore());
        assessment.setComments(dto.getComments());
        assessment.setRecommendations(dto.getRecommendations());
        assessment.setAssessmentDate(dto.getAssessmentDate() != null ? dto.getAssessmentDate() : new Date());
        assessment.setCreatedAt(new Date());
        assessment.setUpdatedAt(new Date());
        assessmentMapper.insert(assessment);

        dashboardRefreshService.refreshForStudentNetwork(student.getId(), DASHBOARD_REFRESH_SCOPES);
        return Result.ok(toAssessmentDTO(assessmentMapper.selectById(assessment.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Result getPsychologyData() {
        Parent parent = requireParent();

        List<Student> children = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                .eq(Student::getGuardianId, parent.getId()));
        if (children.isEmpty()) {
            WellbeingSummaryVO empty = new WellbeingSummaryVO();
            empty.setAverageScore(0.0);
            empty.setTotalAssessments(0);
            empty.setRecentAssessments(new ArrayList<>());
            return Result.ok(empty);
        }

        List<Integer> childIds = new ArrayList<>();
        for (Student child : children) {
            childIds.add(child.getId());
        }

        List<PsychologicalAssessment> assessments = assessmentMapper.selectList(
                new QueryWrapper<PsychologicalAssessment>()
                        .in("student_id", childIds)
                        .orderByDesc("assessment_date"));

        WellbeingSummaryVO summaryVO = new WellbeingSummaryVO();
        summaryVO.setRecentAssessments(new ArrayList<>());
        summaryVO.setTotalAssessments(assessments.size());

        if (assessments.isEmpty()) {
            summaryVO.setAverageScore(0.0);
            return Result.ok(summaryVO);
        }

        double totalScore = 0.0;
        List<PsychologicalAssessmentDTO> recent = new ArrayList<>();
        for (PsychologicalAssessment assessment : assessments) {
            if (assessment.getScore() != null) {
                totalScore += assessment.getScore();
            }
            if (recent.size() < 5) {
                recent.add(toAssessmentDTO(assessment));
            }
        }
        summaryVO.setAverageScore(totalScore / assessments.size());
        summaryVO.setRecentAssessments(recent);
        return Result.ok(summaryVO);
    }

    private PsychologicalAssessmentDTO toAssessmentDTO(PsychologicalAssessment assessment) {
        PsychologicalAssessmentDTO dto = new PsychologicalAssessmentDTO();
        BeanUtil.copyProperties(assessment, dto);
        fillStudentAndAssessorInfo(dto);
        return dto;
    }

    private void fillStudentAndAssessorInfo(PsychologicalAssessmentDTO dto) {
        if (dto.getStudentId() != null) {
            Student student = studentMapper.selectById(dto.getStudentId());
            if (student != null) {
                StudentDTO studentDTO = new StudentDTO();
                BeanUtil.copyProperties(student, studentDTO);
                User studentUser = userMapper.selectById(student.getUserId());
                if (studentUser != null) {
                    UserDTO userDTO = new UserDTO();
                    BeanUtil.copyProperties(studentUser, userDTO);
                    studentDTO.setUser(userDTO);
                }
                dto.setStudent(studentDTO);
            }
        }

        if (dto.getAssessorId() != null) {
            User assessor = userMapper.selectById(dto.getAssessorId());
            if (assessor != null) {
                UserDTO assessorDTO = new UserDTO();
                BeanUtil.copyProperties(assessor, assessorDTO);
                dto.setAssessor(assessorDTO);
            }
        }
    }
}
