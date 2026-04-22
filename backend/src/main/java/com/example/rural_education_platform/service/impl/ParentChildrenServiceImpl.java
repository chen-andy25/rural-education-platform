package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.rural_education_platform.dto.BindChildDTO;
import com.example.rural_education_platform.dto.PageDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.UpdateChildDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.DashboardRefreshService;
import com.example.rural_education_platform.service.ParentChildrenService;
import com.example.rural_education_platform.service.support.AbstractRoleAwareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ParentChildrenServiceImpl extends AbstractRoleAwareService<StudentMapper, Student>
        implements ParentChildrenService {

    private static final List<String> CHILDREN_REFRESH_SCOPES = List.of("dashboard", "children", "matches", "ai");

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private ParentMapper parentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private DashboardRefreshService dashboardRefreshService;

    @Override
    @Transactional(readOnly = true)
    public Result getChildren(String keyword, Integer page, Integer pageSize) {
        Parent parent = requireParent();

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

    @Override
    @Transactional
    public Result bindChild(BindChildDTO bindChildDTO) {
        Parent parent = requireParent();

        QueryWrapper<User> userQuery = new QueryWrapper<>();
        userQuery.eq("username", bindChildDTO.getUsername())
                .eq("name", bindChildDTO.getName())
                .eq("role", "student");
        User user = userMapper.selectOne(userQuery);
        if (user == null) {
            throw AppException.notFound("找不到该学生，请确认用户名和姓名");
        }

        QueryWrapper<Student> studentQuery = new QueryWrapper<>();
        studentQuery.eq("user_id", user.getId());
        Student student = studentMapper.selectOne(studentQuery);
        if (student == null) {
            throw AppException.notFound("学生信息不存在");
        }
        if (student.getGuardianId() != null && !student.getGuardianId().equals(parent.getId())) {
            throw AppException.conflict("该学生已经被其他家长绑定");
        }

        student.setGuardianId(parent.getId());
        student.setUpdatedAt(new Date());
        studentMapper.updateById(student);

        StudentDTO studentDTO = new StudentDTO();
        BeanUtil.copyProperties(student, studentDTO);
        UserDTO userDTO = new UserDTO();
        BeanUtil.copyProperties(user, userDTO);
        studentDTO.setUser(userDTO);

        dashboardRefreshService.refreshForStudentNetwork(student.getId(), CHILDREN_REFRESH_SCOPES);
        return Result.ok(studentDTO);
    }

    @Override
    @Transactional
    public Result updateChild(Integer studentId, UpdateChildDTO updateChildDTO) {
        Parent parent = requireParent();
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw AppException.notFound("学生不存在");
        }
        if (student.getGuardianId() == null || !student.getGuardianId().equals(parent.getId())) {
            throw AppException.forbidden("无权修改该学生信息");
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

        dashboardRefreshService.refreshForStudentNetwork(student.getId(), CHILDREN_REFRESH_SCOPES);
        return Result.ok(resultDTO);
    }

    @Override
    @Transactional
    public Result unbindChild(Integer studentId) {
        Parent parent = requireParent();
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw AppException.notFound("学生不存在");
        }
        if (student.getGuardianId() == null || !student.getGuardianId().equals(parent.getId())) {
            throw AppException.forbidden("无权解绑该学生");
        }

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

        student.setGuardianId(null);
        student.setUpdatedAt(new Date());
        studentMapper.updateById(student);
        dashboardRefreshService.refreshForStudentNetwork(student.getId(), CHILDREN_REFRESH_SCOPES);
        return Result.ok();
    }
}
