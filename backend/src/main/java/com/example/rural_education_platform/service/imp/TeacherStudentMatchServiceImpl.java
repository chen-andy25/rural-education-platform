package com.example.rural_education_platform.service.imp;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.DTO.CreateMatchDTO;
import com.example.rural_education_platform.DTO.MatchDTO;
import com.example.rural_education_platform.DTO.Result;
import com.example.rural_education_platform.DTO.StudentDTO;
import com.example.rural_education_platform.DTO.TeacherDTO;
import com.example.rural_education_platform.DTO.UpdateMatchStatusDTO;
import com.example.rural_education_platform.DTO.UserContextDTO;
import com.example.rural_education_platform.DTO.UserDTO;
import com.example.rural_education_platform.VO.AIRecommendationVO;
import com.example.rural_education_platform.entity.AIRecommendation;
import com.example.rural_education_platform.entity.Parent;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.AIRecommendationMapper;
import com.example.rural_education_platform.mapper.ParentMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.TeacherStudentMatchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class TeacherStudentMatchServiceImpl extends ServiceImpl<TeacherStudentMatchMapper, TeacherStudentMatch>
        implements TeacherStudentMatchService {

    private static final List<String> ACTIVE_STATUSES = List.of("pending", "pending_parent", "matched");

    @Autowired
    private TeacherStudentMatchMapper teacherStudentMatchMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AIRecommendationMapper aiRecommendationMapper;

    @Autowired
    private ParentMapper parentMapper;

    @Override
    public Result getAIRecommendations() {
        UserContextDTO currentUser = currentUser();
        List<AIRecommendationVO> results = new ArrayList<>();

        if (isRole(currentUser, "student")) {
            Student student = requireStudent(currentUser);
            List<AIRecommendation> recommendations = aiRecommendationMapper.selectList(
                    new LambdaQueryWrapper<AIRecommendation>()
                            .eq(AIRecommendation::getStudentId, student.getId())
                            .orderByDesc(AIRecommendation::getCreatedAt));
            for (AIRecommendation recommendation : recommendations) {
                results.add(toAIRecommendationVO(recommendation));
            }
            return Result.ok(results);
        }

        if (isRole(currentUser, "teacher")) {
            Teacher teacher = requireTeacher(currentUser);
            List<AIRecommendation> recommendations = aiRecommendationMapper.selectList(
                    new LambdaQueryWrapper<AIRecommendation>()
                            .eq(AIRecommendation::getRecommendedTeacherId, teacher.getId())
                            .orderByDesc(AIRecommendation::getCreatedAt));
            for (AIRecommendation recommendation : recommendations) {
                results.add(toAIRecommendationVO(recommendation));
            }
            return Result.ok(results);
        }

        return Result.fail("当前角色不支持 AI 推荐");
    }

    @Override
    public Result getMatchCandidates(String keyword) {
        UserContextDTO currentUser = currentUser();

        if (isRole(currentUser, "student")) {
            Student student = requireStudent(currentUser);
            Set<Integer> activeTeacherIds = new LinkedHashSet<>();
            List<TeacherStudentMatch> activeMatches = teacherStudentMatchMapper.selectList(
                    new LambdaQueryWrapper<TeacherStudentMatch>()
                            .eq(TeacherStudentMatch::getStudentId, student.getId())
                            .in(TeacherStudentMatch::getStatus, ACTIVE_STATUSES));
            for (TeacherStudentMatch match : activeMatches) {
                activeTeacherIds.add(match.getTeacherId());
            }

            List<TeacherDTO> candidates = new ArrayList<>();
            for (Teacher teacher : teacherMapper.selectList(new QueryWrapper<>())) {
                if (activeTeacherIds.contains(teacher.getId())) {
                    continue;
                }
                TeacherDTO teacherDTO = toTeacherDTO(teacher);
                if (teacherDTO == null) {
                    continue;
                }
                UserDTO user = teacherDTO.getUser();
                if (user == null || !matchesKeyword(keyword, user.getName(), user.getUsername(), teacher.getSubject())) {
                    if (StringUtils.hasText(keyword)) {
                        continue;
                    }
                }
                candidates.add(teacherDTO);
            }
            return Result.ok(candidates);
        }

        if (isRole(currentUser, "teacher")) {
            Teacher teacher = requireTeacher(currentUser);
            Set<Integer> activeStudentIds = new LinkedHashSet<>();
            List<TeacherStudentMatch> activeMatches = teacherStudentMatchMapper.selectList(
                    new LambdaQueryWrapper<TeacherStudentMatch>()
                            .eq(TeacherStudentMatch::getTeacherId, teacher.getId())
                            .in(TeacherStudentMatch::getStatus, ACTIVE_STATUSES));
            for (TeacherStudentMatch match : activeMatches) {
                activeStudentIds.add(match.getStudentId());
            }

            List<StudentDTO> candidates = new ArrayList<>();
            for (Student student : studentMapper.selectList(new QueryWrapper<>())) {
                if (activeStudentIds.contains(student.getId())) {
                    continue;
                }
                StudentDTO studentDTO = toStudentDTO(student);
                if (studentDTO == null) {
                    continue;
                }
                UserDTO user = studentDTO.getUser();
                if (user == null || !matchesKeyword(keyword, user.getName(), user.getUsername(), student.getGrade(), student.getSchool())) {
                    if (StringUtils.hasText(keyword)) {
                        continue;
                    }
                }
                candidates.add(studentDTO);
            }
            return Result.ok(candidates);
        }

        return Result.fail("当前角色不支持候选匹配查询");
    }

    @Override
    public Result getMatches(String status) {
        UserContextDTO currentUser = currentUser();
        QueryWrapper<TeacherStudentMatch> queryWrapper = new QueryWrapper<>();

        if (isRole(currentUser, "teacher")) {
            Teacher teacher = requireTeacher(currentUser);
            queryWrapper.eq("teacher_id", teacher.getId());
        } else if (isRole(currentUser, "student")) {
            Student student = requireStudent(currentUser);
            queryWrapper.eq("student_id", student.getId());
        } else if (isRole(currentUser, "parent")) {
            Parent parent = requireParent(currentUser);
            List<Student> children = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                    .eq(Student::getGuardianId, parent.getId()));
            if (children.isEmpty()) {
                return Result.ok(new ArrayList<>());
            }
            List<Integer> childIds = new ArrayList<>();
            for (Student child : children) {
                childIds.add(child.getId());
            }
            queryWrapper.in("student_id", childIds);
        } else {
            return Result.fail("当前角色不支持匹配查询");
        }

        if (StringUtils.hasText(status)) {
            queryWrapper.eq("status", status.trim());
        }
        queryWrapper.orderByDesc("created_at");

        List<MatchDTO> matchDTOList = new ArrayList<>();
        for (TeacherStudentMatch match : teacherStudentMatchMapper.selectList(queryWrapper)) {
            matchDTOList.add(toMatchDTO(match));
        }
        return Result.ok(matchDTOList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result createMatch(CreateMatchDTO createMatchDTO) {
        UserContextDTO currentUser = currentUser();
        TeacherStudentMatch match = new TeacherStudentMatch();
        match.setCreatedAt(new Date());
        match.setUpdatedAt(new Date());
        match.setRequestMessage(trimToNull(createMatchDTO == null ? null : createMatchDTO.getRequestMessage()));

        if (isRole(currentUser, "student")) {
            Student student = requireStudent(currentUser);
            if (createMatchDTO == null || createMatchDTO.getTeacherId() == null) {
                return Result.fail("教师 ID 不能为空");
            }
            Teacher teacher = teacherMapper.selectById(createMatchDTO.getTeacherId());
            if (teacher == null || !isEnabledUser(teacher.getUserId())) {
                return Result.fail("教师不存在");
            }
            if (hasActiveMatch(teacher.getId(), student.getId())) {
                return Result.fail("已存在该匹配或匹配正在处理中");
            }
            match.setTeacherId(teacher.getId());
            match.setStudentId(student.getId());
            match.setRequesterType("student");
            match.setStatus("pending");
            match.setTeacherConfirm(false);
            match.setStudentConfirm(true);
            match.setParentConfirm(!requiresParentApproval(student));
        } else if (isRole(currentUser, "teacher")) {
            Teacher teacher = requireTeacher(currentUser);
            if (createMatchDTO == null || createMatchDTO.getStudentId() == null) {
                return Result.fail("学生 ID 不能为空");
            }
            Student student = studentMapper.selectById(createMatchDTO.getStudentId());
            if (student == null || !isEnabledUser(student.getUserId())) {
                return Result.fail("学生不存在");
            }
            if (hasActiveMatch(teacher.getId(), student.getId())) {
                return Result.fail("已存在该匹配或匹配正在处理中");
            }
            match.setTeacherId(teacher.getId());
            match.setStudentId(student.getId());
            match.setRequesterType("teacher");
            match.setStatus("pending");
            match.setTeacherConfirm(true);
            match.setStudentConfirm(false);
            match.setParentConfirm(!requiresParentApproval(student));
        } else {
            return Result.fail("当前角色不支持发起匹配");
        }

        teacherStudentMatchMapper.insert(match);
        return Result.ok(toMatchDTO(teacherStudentMatchMapper.selectById(match.getId())));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result updateMatchStatus(Integer id, UpdateMatchStatusDTO updateMatchStatusDTO) {
        TeacherStudentMatch match = teacherStudentMatchMapper.selectById(id);
        if (match == null) {
            return Result.fail("匹配不存在");
        }

        UserContextDTO currentUser = currentUser();
        Student student = studentMapper.selectById(match.getStudentId());
        if (student == null) {
            return Result.fail("学生不存在");
        }

        boolean approved = isApproved(updateMatchStatusDTO);
        if (isRole(currentUser, "teacher")) {
            Teacher teacher = requireTeacher(currentUser);
            if (!teacher.getId().equals(match.getTeacherId())) {
                return Result.fail("无权操作该匹配");
            }
            if (approved) {
                match.setTeacherConfirm(true);
                refreshStatus(match, student);
            } else {
                markRejected(match, "teacher");
            }
        } else if (isRole(currentUser, "student")) {
            if (!student.getUserId().equals(currentUser.getUserId())) {
                return Result.fail("无权操作该匹配");
            }
            if (approved) {
                match.setStudentConfirm(true);
                refreshStatus(match, student);
            } else {
                markRejected(match, "student");
            }
        } else {
            return Result.fail("当前角色不支持更新匹配状态");
        }

        match.setUpdatedAt(new Date());
        teacherStudentMatchMapper.updateById(match);
        return Result.ok(toMatchDTO(teacherStudentMatchMapper.selectById(id)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result approveMatch(Integer id, UpdateMatchStatusDTO updateMatchStatusDTO) {
        TeacherStudentMatch match = teacherStudentMatchMapper.selectById(id);
        if (match == null) {
            return Result.fail("匹配不存在");
        }

        UserContextDTO currentUser = currentUser();
        Parent parent = requireParent(currentUser);
        Student student = studentMapper.selectById(match.getStudentId());
        if (student == null || student.getGuardianId() == null || !student.getGuardianId().equals(parent.getId())) {
            return Result.fail("无权审批该匹配");
        }

        if (isApproved(updateMatchStatusDTO)) {
            match.setParentConfirm(true);
            refreshStatus(match, student);
        } else {
            markRejected(match, "parent");
        }

        match.setUpdatedAt(new Date());
        teacherStudentMatchMapper.updateById(match);
        return Result.ok(toMatchDTO(teacherStudentMatchMapper.selectById(id)));
    }

    private boolean hasActiveMatch(Integer teacherId, Integer studentId) {
        Long existing = teacherStudentMatchMapper.selectCount(
                new LambdaQueryWrapper<TeacherStudentMatch>()
                        .eq(TeacherStudentMatch::getTeacherId, teacherId)
                        .eq(TeacherStudentMatch::getStudentId, studentId)
                        .in(TeacherStudentMatch::getStatus, ACTIVE_STATUSES));
        return existing != null && existing > 0;
    }

    private void refreshStatus(TeacherStudentMatch match, Student student) {
        boolean requiresParent = requiresParentApproval(student);
        if (!requiresParent) {
            match.setParentConfirm(true);
        }

        boolean teacherConfirmed = Boolean.TRUE.equals(match.getTeacherConfirm());
        boolean studentConfirmed = Boolean.TRUE.equals(match.getStudentConfirm());
        boolean parentConfirmed = !requiresParent || Boolean.TRUE.equals(match.getParentConfirm());

        if (teacherConfirmed && studentConfirmed && parentConfirmed) {
            match.setStatus("matched");
            return;
        }

        if (teacherConfirmed && studentConfirmed) {
            match.setStatus("pending_parent");
            return;
        }

        match.setStatus("pending");
    }

    private void markRejected(TeacherStudentMatch match, String actorRole) {
        match.setStatus("rejected");
        if ("teacher".equals(actorRole)) {
            match.setTeacherConfirm(false);
        } else if ("student".equals(actorRole)) {
            match.setStudentConfirm(false);
        } else if ("parent".equals(actorRole)) {
            match.setParentConfirm(false);
        }
    }

    private AIRecommendationVO toAIRecommendationVO(AIRecommendation recommendation) {
        AIRecommendationVO vo = new AIRecommendationVO();
        BeanUtil.copyProperties(recommendation, vo);
        if (recommendation.getStudentId() != null) {
            vo.setStudent(toStudentDTO(studentMapper.selectById(recommendation.getStudentId())));
        }
        if (recommendation.getRecommendedTeacherId() != null) {
            vo.setTeacher(toTeacherDTO(teacherMapper.selectById(recommendation.getRecommendedTeacherId())));
        }
        return vo;
    }

    private MatchDTO toMatchDTO(TeacherStudentMatch match) {
        MatchDTO dto = new MatchDTO();
        BeanUtil.copyProperties(match, dto);
        dto.setTeacher(toTeacherDTO(teacherMapper.selectById(match.getTeacherId())));
        dto.setStudent(toStudentDTO(studentMapper.selectById(match.getStudentId())));
        return dto;
    }

    private TeacherDTO toTeacherDTO(Teacher teacher) {
        if (teacher == null) {
            return null;
        }
        User user = userMapper.selectById(teacher.getUserId());
        if (user == null || !Boolean.TRUE.equals(user.getIsEnabled())) {
            return null;
        }
        TeacherDTO dto = new TeacherDTO();
        BeanUtil.copyProperties(teacher, dto);
        UserDTO userDTO = new UserDTO();
        BeanUtil.copyProperties(user, userDTO);
        dto.setUser(userDTO);
        return dto;
    }

    private StudentDTO toStudentDTO(Student student) {
        if (student == null) {
            return null;
        }
        User user = userMapper.selectById(student.getUserId());
        if (user == null || !Boolean.TRUE.equals(user.getIsEnabled())) {
            return null;
        }
        StudentDTO dto = new StudentDTO();
        BeanUtil.copyProperties(student, dto);
        UserDTO userDTO = new UserDTO();
        BeanUtil.copyProperties(user, userDTO);
        dto.setUser(userDTO);

        if (student.getGuardianId() != null) {
            Parent parent = parentMapper.selectById(student.getGuardianId());
            if (parent != null) {
                User guardianUser = userMapper.selectById(parent.getUserId());
                if (guardianUser != null && Boolean.TRUE.equals(guardianUser.getIsEnabled())) {
                    UserDTO guardianDTO = new UserDTO();
                    BeanUtil.copyProperties(guardianUser, guardianDTO);
                    dto.setGuardian(guardianDTO);
                }
            }
        }

        return dto;
    }

    private UserContextDTO currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof UserContextDTO userContextDTO && userContextDTO.getUserId() != null) {
            return userContextDTO;
        }
        throw new IllegalStateException("未登录");
    }

    private Teacher requireTeacher(UserContextDTO currentUser) {
        Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getUserId, currentUser.getUserId())
                .last("limit 1"));
        if (teacher == null) {
            throw new IllegalStateException("教师信息不存在");
        }
        return teacher;
    }

    private Student requireStudent(UserContextDTO currentUser) {
        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getUserId, currentUser.getUserId())
                .last("limit 1"));
        if (student == null) {
            throw new IllegalStateException("学生信息不存在");
        }
        return student;
    }

    private Parent requireParent(UserContextDTO currentUser) {
        Parent parent = parentMapper.selectOne(new LambdaQueryWrapper<Parent>()
                .eq(Parent::getUserId, currentUser.getUserId())
                .last("limit 1"));
        if (parent == null) {
            throw new IllegalStateException("家长信息不存在");
        }
        return parent;
    }

    private boolean isApproved(UpdateMatchStatusDTO updateMatchStatusDTO) {
        if (updateMatchStatusDTO == null) {
            return true;
        }
        if (updateMatchStatusDTO.getApproved() != null) {
            return updateMatchStatusDTO.getApproved();
        }
        if (!StringUtils.hasText(updateMatchStatusDTO.getStatus())) {
            return true;
        }
        String status = updateMatchStatusDTO.getStatus().trim().toLowerCase(Locale.ROOT);
        return !List.of("reject", "rejected", "deny", "denied").contains(status);
    }

    private boolean requiresParentApproval(Student student) {
        return student != null && student.getGuardianId() != null;
    }

    private boolean isEnabledUser(Integer userId) {
        User user = userMapper.selectById(userId);
        return user != null && Boolean.TRUE.equals(user.getIsEnabled());
    }

    private boolean isRole(UserContextDTO currentUser, String role) {
        return currentUser != null && role.equalsIgnoreCase(currentUser.getRole());
    }

    private boolean matchesKeyword(String keyword, String... fields) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        String normalizedKeyword = keyword.trim().toLowerCase(Locale.ROOT);
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(normalizedKeyword)) {
                return true;
            }
        }
        return false;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
