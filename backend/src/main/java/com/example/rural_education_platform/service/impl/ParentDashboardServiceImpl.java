package com.example.rural_education_platform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.entity.Message;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.PsychologicalAssessment;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.mapper.MessageMapper;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.PsychologicalAssessmentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.service.ParentDashboardService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import com.example.rural_education_platform.vo.RecentActivityVO;
import com.example.rural_education_platform.vo.parent.ParentDashboardResponseVO;
import com.example.rural_education_platform.vo.parent.ParentDashboardStatsVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ParentDashboardServiceImpl extends AbstractRoleAwareService<ParentMapper, Parent>
        implements ParentDashboardService {

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private PsychologicalAssessmentMapper psychologicalAssessmentMapper;

    @Autowired
    private MessageMapper messageMapper;

    @Override
    @Transactional(readOnly = true)
    public Result getDashboardData() {
        Parent parent = requireParent();
        Integer currentUserId = currentUser().getUserId();

        QueryWrapper<Student> childrenQuery = new QueryWrapper<>();
        childrenQuery.eq("guardian_id", parent.getId());
        Long childrenCount = studentMapper.selectCount(childrenQuery);

        QueryWrapper<Student> matchedChildrenQuery = new QueryWrapper<>();
        matchedChildrenQuery.eq("guardian_id", parent.getId());
        List<Student> children = studentMapper.selectList(matchedChildrenQuery);
        List<Integer> childIds = new ArrayList<>();
        for (Student child : children) {
            childIds.add(child.getId());
        }

        int matchedTeachersCount = 0;
        if (!childIds.isEmpty()) {
            QueryWrapper<TeacherStudentMatch> matchedQuery = new QueryWrapper<>();
            matchedQuery.in("student_id", childIds)
                    .eq("status", "matched");
            Set<Integer> matchedTeacherIds = new LinkedHashSet<>();
            for (TeacherStudentMatch match : teacherStudentMatchMapper.selectList(matchedQuery)) {
                if (match.getTeacherId() != null) {
                    matchedTeacherIds.add(match.getTeacherId());
                }
            }
            matchedTeachersCount = matchedTeacherIds.size();
        }

        int pendingMatchCount = 0;
        if (!childIds.isEmpty()) {
            QueryWrapper<TeacherStudentMatch> pendingQuery = new QueryWrapper<>();
            pendingQuery.in("student_id", childIds)
                    .eq("status", "pending_parent");
            pendingMatchCount = teacherStudentMatchMapper.selectCount(pendingQuery).intValue();
        }

        int assessmentCount = 0;
        PsychologicalAssessment latestAssessment = null;
        if (!childIds.isEmpty()) {
            QueryWrapper<PsychologicalAssessment> assessmentQuery = new QueryWrapper<>();
            assessmentQuery.in("student_id", childIds);
            assessmentCount = psychologicalAssessmentMapper.selectCount(assessmentQuery).intValue();

            QueryWrapper<PsychologicalAssessment> latestAssessmentQuery = new QueryWrapper<>();
            latestAssessmentQuery.in("student_id", childIds)
                    .orderByDesc("assessment_date")
                    .last("LIMIT 1");
            latestAssessment = psychologicalAssessmentMapper.selectOne(latestAssessmentQuery);
        }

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

        if (!childIds.isEmpty()) {
            QueryWrapper<TeacherStudentMatch> recentMatchQuery = new QueryWrapper<>();
            recentMatchQuery.in("student_id", childIds)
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
        }

        ParentDashboardStatsVO stats = new ParentDashboardStatsVO();
        stats.setTotalChildren(childrenCount.intValue());
        stats.setMatchedTeachers(matchedTeachersCount);
        stats.setPendingMatches(pendingMatchCount);
        stats.setAssessmentCount(assessmentCount);
        stats.setLatestAssessmentDate(latestAssessment == null ? null : latestAssessment.getAssessmentDate());

        ParentDashboardResponseVO payload = new ParentDashboardResponseVO();
        payload.setStats(stats);
        payload.setActivities(activities);
        return Result.ok(payload);
    }
}
