package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.*;
import com.example.rural_education_platform.entity.*;
import com.example.rural_education_platform.mapper.*;
import com.example.rural_education_platform.service.ParentChildrenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ParentChildrenServiceImpl extends ServiceImpl<StudentMapper, Student> implements ParentChildrenService {

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private ParentMapper parentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    /**
     * 获取孩子列表
     * 
     * @param keyword  搜索关键词
     * @param page     页码
     * @param pageSize 每页数量
     * @return 分页的孩子列表
     */
    @Override
    public Result getChildren(String keyword, Integer page, Integer pageSize) {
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

        Page<Student> studentPage = new Page<>(page != null ? page : 1, pageSize != null ? pageSize : 10);
        QueryWrapper<Student> studentQuery = new QueryWrapper<>();
        studentQuery.eq("guardian_id", parent.getId());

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

        studentQuery.orderByDesc("created_at");
        IPage<Student> studentIPage = studentMapper.selectPage(studentPage, studentQuery);

        PageDTO<StudentDTO> pageDTO = new PageDTO<>();
        pageDTO.setPage((int) studentIPage.getCurrent());
        pageDTO.setPageSize((int) studentIPage.getSize());
        pageDTO.setTotal(studentIPage.getTotal());

        List<Integer> userIds = new ArrayList<>();
        for (Student student : studentIPage.getRecords()) {
            if (student.getUserId() != null) {
                userIds.add(student.getUserId());
            }
        }
        Map<Integer, User> userMap = new LinkedHashMap<>();
        if (!userIds.isEmpty()) {
            for (User user : userMapper.selectBatchIds(userIds)) {
                userMap.put(user.getId(), user);
            }
        }

        List<StudentDTO> studentDTOList = new ArrayList<>();
        for (Student student : studentIPage.getRecords()) {
            StudentDTO studentDTO = new StudentDTO();
            BeanUtil.copyProperties(student, studentDTO);

            User user = userMap.get(student.getUserId());
            if (user != null) {
                UserDTO userDTO = new UserDTO();
                BeanUtil.copyProperties(user, userDTO);
                studentDTO.setUser(userDTO);
            }

            studentDTOList.add(studentDTO);
        }
        pageDTO.setData(studentDTOList);

        return Result.ok(pageDTO);
    }

    /**
     * 绑定孩子
     * 
     * @param bindChildDTO 绑定孩子的DTO
     * @return 绑定后的学生信息
     */
    @Override
    @Transactional
    public Result bindChild(BindChildDTO bindChildDTO) {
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

        // 根据用户名、姓名和角色查找用户
        QueryWrapper<User> userQuery = new QueryWrapper<>();
        userQuery.eq("username", bindChildDTO.getUsername())
                .eq("name", bindChildDTO.getName())
                .eq("role", "student");
        User user = userMapper.selectOne(userQuery);

        if (user == null) {
            return Result.fail("找不到该学生，请确认用户名和姓名");
        }

        // 根据用户ID查找学生信息
        QueryWrapper<Student> studentQuery = new QueryWrapper<>();
        studentQuery.eq("user_id", user.getId());
        Student student = studentMapper.selectOne(studentQuery);

        if (student == null) {
            return Result.fail("学生信息不存在");
        }

        // 检查是否已经被其他家长绑定
        if (student.getGuardianId() != null && !student.getGuardianId().equals(parent.getId())) {
            return Result.fail("该学生已经被其他家长绑定");
        }

        // 更新监护人信息为当前家长
        student.setGuardianId(parent.getId());
        student.setUpdatedAt(new Date());
        studentMapper.updateById(student);

        // 返回DTO，包含学生和用户信息
        StudentDTO studentDTO = new StudentDTO();
        BeanUtil.copyProperties(student, studentDTO);

        UserDTO userDTO = new UserDTO();
        BeanUtil.copyProperties(user, userDTO);
        studentDTO.setUser(userDTO);

        return Result.ok(studentDTO);
    }

    /**
     * 更新孩子信息
     * 
     * @param studentId  学生ID
     * @param updateChildDTO 孩子资料更新参数
     * @return 更新后的学生信息
     */
    @Override
    @Transactional
    public Result updateChild(Integer studentId, UpdateChildDTO updateChildDTO) {
        UserContextDTO currentUser = (UserContextDTO) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        if (currentUser == null) {
            return Result.fail("未登录");
        }

        QueryWrapper<Parent> parentQuery = new QueryWrapper<>();
        parentQuery.eq("user_id", currentUser.getUserId());
        Parent parent = parentMapper.selectOne(parentQuery);

        if (parent == null) {
            return Result.fail("家长信息不存在");
        }

        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            return Result.fail("学生不存在");
        }

        if (student.getGuardianId() == null || !student.getGuardianId().equals(parent.getId())) {
            return Result.fail("无权修改该学生信息");
        }

        if (updateChildDTO.getAge() != null) {
            student.setAge(updateChildDTO.getAge());
        }
        if (StringUtils.hasText(updateChildDTO.getGrade())) {
            student.setGrade(updateChildDTO.getGrade());
        }
        if (StringUtils.hasText(updateChildDTO.getSchool())) {
            student.setSchool(updateChildDTO.getSchool());
        }
        if (StringUtils.hasText(updateChildDTO.getLearningNeeds())) {
            student.setLearningNeeds(updateChildDTO.getLearningNeeds());
        }
        if (StringUtils.hasText(updateChildDTO.getPsychologicalStatus())) {
            student.setPsychologicalStatus(updateChildDTO.getPsychologicalStatus());
        }
        student.setUpdatedAt(new Date());
        studentMapper.updateById(student);

        StudentDTO resultDTO = new StudentDTO();
        BeanUtil.copyProperties(student, resultDTO);

        User user = userMapper.selectById(student.getUserId());
        if (user != null) {
            UserDTO userDTO = new UserDTO();
            BeanUtil.copyProperties(user, userDTO);
            resultDTO.setUser(userDTO);
        }

        return Result.ok(resultDTO);
    }

    /**
     * 解绑孩子
     * 
     * @param studentId 学生ID
     * @return 操作结果
     */
    @Override
    @Transactional
    public Result unbindChild(Integer studentId) {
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

        // 查找学生
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            return Result.fail("学生不存在");
        }

        // 验证是否是自己的孩子，只有自己的孩子才能解绑
        if (student.getGuardianId() == null || !student.getGuardianId().equals(parent.getId())) {
            return Result.fail("无权解绑该学生");
        }

        // 解除所有相关的匹配，将已匹配的状态改为拒绝
        QueryWrapper<TeacherStudentMatch> matchQuery = new QueryWrapper<>();
        matchQuery.eq("student_id", studentId);
        List<TeacherStudentMatch> matches = teacherStudentMatchMapper.selectList(matchQuery);
        for (TeacherStudentMatch match : matches) {
            if ("matched".equals(match.getStatus())) {
                match.setStatus("rejected");
                match.setParentConfirm(false);
                match.setUpdatedAt(new Date());
                teacherStudentMatchMapper.updateById(match);
            }
        }

        // 解除孩子与家长的绑定
        student.setGuardianId(null);
        student.setUpdatedAt(new Date());
        studentMapper.updateById(student);

        return Result.ok();
    }
}
