package com.example.rural_education_platform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.Message;
import com.example.rural_education_platform.entity.PsychologicalAssessment;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.TeachingResource;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.service.TeacherDashboardService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import com.example.rural_education_platform.vo.RecentActivityVO;
import com.example.rural_education_platform.vo.teacher.TeacherDashboardStatsVO;
import com.example.rural_education_platform.mapper.MessageMapper;
import com.example.rural_education_platform.mapper.PsychologicalAssessmentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.TeachingResourceMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TeacherDashboardServiceImpl extends AbstractRoleAwareService<UserMapper, User> implements TeacherDashboardService {

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private MessageMapper messageMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private PsychologicalAssessmentMapper psychologicalAssessmentMapper;

    @Autowired
    private TeachingResourceMapper teachingResourceMapper;

    @Override
    @Transactional(readOnly = true)
    public Result getStats() {
        Teacher teacher = requireTeacher();
        Integer currentUserId = currentUser().getUserId();

        QueryWrapper<TeacherStudentMatch> matchQuery = new QueryWrapper<>();
        matchQuery.eq("teacher_id", teacher.getId())
                .in("status", MatchStatusConstants.ACTIVE_STATUSES);
        Long activeStudentsCount = teacherStudentMatchMapper.selectCount(matchQuery);

        QueryWrapper<TeacherStudentMatch> matchedQuery = new QueryWrapper<>();
        matchedQuery.eq("teacher_id", teacher.getId())
                .eq("status", MatchStatusConstants.MATCHED);
        Long matchedStudentsCount = teacherStudentMatchMapper.selectCount(matchedQuery);

        QueryWrapper<TeacherStudentMatch> pendingMatchQuery = new QueryWrapper<>();
        pendingMatchQuery.eq("teacher_id", teacher.getId())
                .in("status", MatchStatusConstants.PENDING, MatchStatusConstants.PENDING_PARENT);
        Long pendingMatchCount = teacherStudentMatchMapper.selectCount(pendingMatchQuery);

        QueryWrapper<PsychologicalAssessment> assessmentQuery = new QueryWrapper<>();
        assessmentQuery.eq("assessor_id", currentUserId);
        Long assessmentCount = psychologicalAssessmentMapper.selectCount(assessmentQuery);

        QueryWrapper<TeachingResource> resourceQuery = new QueryWrapper<>();
        resourceQuery.eq("teacher_id", teacher.getId());
        Long resourceCount = teachingResourceMapper.selectCount(resourceQuery);

        QueryWrapper<Message> unreadQuery = new QueryWrapper<>();
        unreadQuery.eq("receiver_id", currentUserId)
                .ne("status", "read");
        Long unreadMessageCount = messageMapper.selectCount(unreadQuery);

        Map<String, Integer> subjectDistribution = new LinkedHashMap<>();
        if (teacher.getSubject() != null && !teacher.getSubject().isBlank()) {
            subjectDistribution.put(teacher.getSubject(), activeStudentsCount.intValue());
        }

        TeacherDashboardStatsVO payload = new TeacherDashboardStatsVO();
        payload.setTotalStudents(activeStudentsCount.intValue());
        payload.setMatchedStudents(matchedStudentsCount.intValue());
        payload.setPendingMatches(pendingMatchCount.intValue());
        payload.setCompletedAssessments(assessmentCount.intValue());
        payload.setResourcesCount(resourceCount.intValue());
        payload.setUnreadMessages(unreadMessageCount.intValue());
        payload.setSubjectDistribution(subjectDistribution);
        return Result.ok(payload);
    }

    @Override
    @Transactional(readOnly = true)
    public Result getTasks() {
        Teacher teacher = requireTeacher();
        Integer currentUserId = currentUser().getUserId();
        List<RecentActivityVO> tasks = new ArrayList<>();

        QueryWrapper<TeacherStudentMatch> pendingMatchQuery = new QueryWrapper<>();
        pendingMatchQuery.eq("teacher_id", teacher.getId())
                .in("status", MatchStatusConstants.PENDING, MatchStatusConstants.PENDING_PARENT)
                .orderByDesc("created_at");
        List<TeacherStudentMatch> pendingMatches = teacherStudentMatchMapper.selectList(pendingMatchQuery);

        for (TeacherStudentMatch match : pendingMatches) {
            RecentActivityVO task = new RecentActivityVO();
            task.setId(match.getId());
            task.setType("match_request");
            task.setTitle("处理匹配请求");
            task.setDescription("状态: " + match.getStatus());
            task.setCreatedAt(match.getCreatedAt());
            tasks.add(task);
        }

        QueryWrapper<TeacherStudentMatch> activeQuery = new QueryWrapper<>();
        activeQuery.eq("teacher_id", teacher.getId())
                .in("status", MatchStatusConstants.ACTIVE_STATUSES);
        List<TeacherStudentMatch> activeStudents = teacherStudentMatchMapper.selectList(activeQuery);

        for (TeacherStudentMatch match : activeStudents) {
            QueryWrapper<PsychologicalAssessment> assessmentCheck = new QueryWrapper<>();
            assessmentCheck.eq("student_id", match.getStudentId())
                    .eq("assessor_id", currentUserId);
            Long assessmentCount = psychologicalAssessmentMapper.selectCount(assessmentCheck);

            if (assessmentCount == 0) {
                RecentActivityVO task = new RecentActivityVO();
                task.setId(match.getId() + 1000);
                task.setType("assessment");
                task.setTitle("学生心理评估");
                task.setDescription("学生ID: " + match.getStudentId());
                task.setCreatedAt(match.getUpdatedAt());
                tasks.add(task);
            }
        }

        return Result.ok(tasks);
    }

    @Override
    @Transactional(readOnly = true)
    public Result getActivities() {
        Teacher teacher = requireTeacher();
        Integer currentUserId = currentUser().getUserId();
        List<RecentActivityVO> activities = new ArrayList<>();

        QueryWrapper<Message> messageQuery = new QueryWrapper<>();
        messageQuery.and(wrapper -> wrapper.eq("sender_id", currentUserId)
                        .or().eq("receiver_id", currentUserId))
                .orderByDesc("created_at")
                .last("LIMIT 5");
        List<Message> recentMessages = messageMapper.selectList(messageQuery);

        for (Message msg : recentMessages) {
            RecentActivityVO activity = new RecentActivityVO();
            activity.setId(msg.getId().intValue());
            activity.setType("message");
            activity.setTitle("消息");
            activity.setDescription(msg.getMessage());
            activity.setCreatedAt(msg.getCreatedAt());
            activities.add(activity);
        }

        QueryWrapper<TeacherStudentMatch> recentMatchQuery = new QueryWrapper<>();
        recentMatchQuery.eq("teacher_id", teacher.getId())
                .orderByDesc("created_at")
                .last("LIMIT 5");
        List<TeacherStudentMatch> recentMatches = teacherStudentMatchMapper.selectList(recentMatchQuery);

        for (TeacherStudentMatch match : recentMatches) {
            RecentActivityVO activity = new RecentActivityVO();
            activity.setId(match.getId());
            activity.setType("match");
            activity.setTitle("匹配更新");
            activity.setDescription("学生ID: " + match.getStudentId() + ", 状态: " + match.getStatus());
            activity.setCreatedAt(match.getUpdatedAt());
            activities.add(activity);
        }

        return Result.ok(activities);
    }
}
