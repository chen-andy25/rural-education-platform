package com.example.rural_education_platform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.vo.RecentActivityVO;
import com.example.rural_education_platform.vo.admin.AdminDashboardMatchesVO;
import com.example.rural_education_platform.vo.admin.AdminDashboardResponseVO;
import com.example.rural_education_platform.vo.admin.AdminDashboardUsersVO;
import com.example.rural_education_platform.entity.Message;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.MessageMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.AdminDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AdminDashboardServiceImpl extends ServiceImpl<UserMapper, User> implements AdminDashboardService {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private MessageMapper messageMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Override
    public Result getDashboardData() {
        AdminDashboardUsersVO users = new AdminDashboardUsersVO();
        users.setTeacher(userMapper.selectCount(new QueryWrapper<User>().eq("role", "teacher")).intValue());
        users.setStudent(userMapper.selectCount(new QueryWrapper<User>().eq("role", "student")).intValue());
        users.setParent(userMapper.selectCount(new QueryWrapper<User>().eq("role", "parent")).intValue());

        AdminDashboardMatchesVO matches = new AdminDashboardMatchesVO();
        matches.setMatched(teacherStudentMatchMapper.selectCount(
                new QueryWrapper<TeacherStudentMatch>().eq("status", "matched")).intValue());
        matches.setPending(teacherStudentMatchMapper.selectCount(
                new QueryWrapper<TeacherStudentMatch>().in("status", "pending", "pending_parent")).intValue());

        List<RecentActivityVO> activities = new ArrayList<>();
        QueryWrapper<Message> messageQuery = new QueryWrapper<>();
        messageQuery.orderByDesc("created_at").last("LIMIT 5");
        List<Message> recentMessages = messageMapper.selectList(messageQuery);
        for (Message msg : recentMessages) {
            RecentActivityVO activity = new RecentActivityVO();
            activity.setId( msg.getId().intValue());
            activity.setType("message");
            activity.setTitle("新消息");
            activity.setDescription(msg.getMessage());
            activity.setCreatedAt(msg.getCreatedAt());
            activities.add(activity);
        }

        QueryWrapper<TeacherStudentMatch> recentMatchQuery = new QueryWrapper<>();
        recentMatchQuery.orderByDesc("created_at").last("LIMIT 5");
        List<TeacherStudentMatch> recentMatches = teacherStudentMatchMapper.selectList(recentMatchQuery);
        for (TeacherStudentMatch match : recentMatches) {
            RecentActivityVO activity = new RecentActivityVO();
            activity.setId(match.getId());
            activity.setType("match");
            activity.setTitle("匹配请求");
            activity.setDescription("状态: " + match.getStatus());
            activity.setCreatedAt(match.getCreatedAt());
            activities.add(activity);
        }

        AdminDashboardResponseVO payload = new AdminDashboardResponseVO();
        payload.setUsers(users);
        payload.setMatches(matches);
        payload.setActivities(activities);
        return Result.ok(payload);
    }
}
