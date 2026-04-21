package com.example.rural_education_platform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UserContextDTO;
import com.example.rural_education_platform.vo.RecentActivityVO;
import com.example.rural_education_platform.vo.teacher.TeacherDashboardStatsVO;
import com.example.rural_education_platform.entity.*;
import com.example.rural_education_platform.mapper.*;
import com.example.rural_education_platform.service.TeacherDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TeacherDashboardServiceImpl extends ServiceImpl<UserMapper, User> implements TeacherDashboardService {
    @Autowired
    private UserMapper userMapper;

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

    /**
     * 获取统计数据
     * 
     * @return 统计数据
     */
    @Override
    public Result getStats() {
        UserContextDTO currentUser = (UserContextDTO) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        if (currentUser == null) {
            return Result.fail("未登录");
        }

        QueryWrapper<Teacher> teacherQuery = new QueryWrapper<>();
        teacherQuery.eq("user_id", currentUser.getUserId());
        Teacher teacher = teacherMapper.selectOne(teacherQuery);

        if (teacher == null) {
            return Result.fail("不存在该教师");
        }

        QueryWrapper<TeacherStudentMatch> matchQuery = new QueryWrapper<>();
        matchQuery.eq("teacher_id", teacher.getId())
                .eq("status", "matched");
        Long matchedStudentsCount = teacherStudentMatchMapper.selectCount(matchQuery);

        QueryWrapper<TeacherStudentMatch> pendingMatchQuery = new QueryWrapper<>();
        pendingMatchQuery.eq("teacher_id", teacher.getId())
                .in("status", "pending", "pending_parent");
        Long pendingMatchCount = teacherStudentMatchMapper.selectCount(pendingMatchQuery);

        QueryWrapper<PsychologicalAssessment> assessmentQuery = new QueryWrapper<>();
        assessmentQuery.eq("assessor_id", currentUser.getUserId());
        Long assessmentCount = psychologicalAssessmentMapper.selectCount(assessmentQuery);

        QueryWrapper<TeachingResource> resourceQuery = new QueryWrapper<>();
        resourceQuery.eq("teacher_id", teacher.getId());
        Long resourceCount = teachingResourceMapper.selectCount(resourceQuery);

        QueryWrapper<Message> unreadQuery = new QueryWrapper<>();
        unreadQuery.eq("receiver_id", currentUser.getUserId())
                .ne("status", "read");
        Long unreadMessageCount = messageMapper.selectCount(unreadQuery);

        Map<String, Integer> subjectDistribution = new LinkedHashMap<>();
        if (teacher.getSubject() != null && !teacher.getSubject().isBlank()) {
            subjectDistribution.put(teacher.getSubject(), matchedStudentsCount.intValue());
        }

        TeacherDashboardStatsVO payload = new TeacherDashboardStatsVO();
        payload.setTotalStudents(matchedStudentsCount.intValue());
        payload.setPendingMatches(pendingMatchCount.intValue());
        payload.setCompletedAssessments(assessmentCount.intValue());
        payload.setResourcesCount(resourceCount.intValue());
        payload.setUnreadMessages(unreadMessageCount.intValue());
        payload.setSubjectDistribution(subjectDistribution);
        return Result.ok(payload);
    }

    /**
     * 获取任务列表
     * 
     * @return 任务列表
     */
    @Override
    public Result getTasks() {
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

        List<RecentActivityVO> tasks = new ArrayList<>();

        if (teacher != null) {
            // 待处理匹配请求
            QueryWrapper<TeacherStudentMatch> pendingMatchQuery = new QueryWrapper<>();
            pendingMatchQuery.eq("teacher_id", teacher.getId())
                    .in("status", "pending", "pending_parent")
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

            // 待评估学生 (这里我们可以创建待评估任务的逻辑)
            QueryWrapper<TeacherStudentMatch> matchedQuery = new QueryWrapper<>();
            matchedQuery.eq("teacher_id", teacher.getId())
                    .eq("status", "matched");
            List<TeacherStudentMatch> matchedStudents = teacherStudentMatchMapper.selectList(matchedQuery);

            for (TeacherStudentMatch match : matchedStudents) {
                // 检查是否已有评估
                QueryWrapper<PsychologicalAssessment> assessmentCheck = new QueryWrapper<>();
                assessmentCheck.eq("student_id", match.getStudentId())
                        .eq("assessor_id", currentUser.getUserId());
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
        }

        return Result.ok(tasks);
    }

    /**
     * 获取活动列表
     * 
     * @return 活动列表
     */
    @Override
    public Result getActivities() {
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

        List<RecentActivityVO> activities = new ArrayList<>();

        if (teacher != null) {
            // 最近消息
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

            // 最近匹配活动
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
        }

        return Result.ok(activities);
    }
}
