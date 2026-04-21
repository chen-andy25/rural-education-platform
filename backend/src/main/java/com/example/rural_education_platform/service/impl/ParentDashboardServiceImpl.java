package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.vo.RecentActivityVO;
import com.example.rural_education_platform.vo.parent.ParentDashboardResponseVO;
import com.example.rural_education_platform.vo.parent.ParentDashboardStatsVO;
import com.example.rural_education_platform.entity.*;
import com.example.rural_education_platform.mapper.*;
import com.example.rural_education_platform.service.ParentDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ParentDashboardServiceImpl extends ServiceImpl<ParentMapper, Parent> implements ParentDashboardService {

    @Autowired
    private ParentMapper parentMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private PsychologicalAssessmentMapper psychologicalAssessmentMapper;

    @Autowired
    private MessageMapper messageMapper;

    /**
     * 获取仪表板数据
     * 
     * @return 仪表板数据
     */
    @Override
    public Result getDashboardData() {
        // 获取当前登录用户信息
        UserContextDTO currentUser = (UserContextDTO) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        if (currentUser == null) {
            return Result.fail("未登录");
        }

        // 获取家长信息
        QueryWrapper<Parent> parentQuery = new QueryWrapper<>();
        parentQuery.eq("user_id", currentUser.getUserId());
        Parent parent = parentMapper.selectOne(parentQuery);

        if (parent == null) {
            return Result.fail("家长信息不存在");
        }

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
        messageQuery.and(wrapper -> wrapper.eq("sender_id", currentUser.getUserId())
                .or().eq("receiver_id", currentUser.getUserId()))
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
