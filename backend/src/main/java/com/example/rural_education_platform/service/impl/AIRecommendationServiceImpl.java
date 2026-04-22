package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.TeacherDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.entity.AIRecommendation;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.entity.User;
import com.example.rural_education_platform.mapper.AIRecommendationMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.mapper.UserMapper;
import com.example.rural_education_platform.service.AICompletionService;
import com.example.rural_education_platform.service.AIRecommendationService;
import com.example.rural_education_platform.service.DashboardRefreshService;
import com.example.rural_education_platform.vo.AIRecommendationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AIRecommendationServiceImpl extends ServiceImpl<AIRecommendationMapper, AIRecommendation> implements AIRecommendationService {

    private static final int MAX_RECOMMENDATIONS = 3;
    private static final List<String> AI_REFRESH_SCOPES = List.of("dashboard", "ai");

    private final AIRecommendationMapper aiRecommendationMapper;
    private final StudentMapper studentMapper;
    private final TeacherMapper teacherMapper;
    private final UserMapper userMapper;
    private final TeacherStudentMatchMapper teacherStudentMatchMapper;
    private final AICompletionService aiCompletionService;
    private final DashboardRefreshService dashboardRefreshService;

    @Override
    @Transactional(readOnly = true)
    public Result getRecommendations() {
        QueryWrapper<AIRecommendation> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("created_at");
        return Result.ok(toAIRecommendationVOs(aiRecommendationMapper.selectList(queryWrapper)));
    }

    @Override
    @Transactional
    public List<AIRecommendationVO> getRecommendationsForStudent(Student student) {
        if (student == null) {
            return List.of();
        }
        List<ScoredTeacher> rankedTeachers = rankTeachersForStudent(student);
        List<AIRecommendation> persisted = syncStudentRecommendations(student, rankedTeachers);
        dashboardRefreshService.refreshForStudentNetwork(student.getId(), AI_REFRESH_SCOPES);
        return toAIRecommendationVOs(persisted);
    }

    @Override
    @Transactional
    public List<AIRecommendationVO> getRecommendationsForTeacher(Teacher teacher) {
        if (teacher == null) {
            return List.of();
        }
        List<ScoredStudent> rankedStudents = rankStudentsForTeacher(teacher);
        List<AIRecommendation> persisted = syncTeacherRecommendations(teacher, rankedStudents);
        dashboardRefreshService.refreshForTeacher(teacher.getId(), AI_REFRESH_SCOPES);
        return toAIRecommendationVOs(persisted);
    }

    private List<ScoredTeacher> rankTeachersForStudent(Student student) {
        Set<Integer> activeTeacherIds = teacherStudentMatchMapper.selectList(
                        new LambdaQueryWrapper<TeacherStudentMatch>()
                                .eq(TeacherStudentMatch::getStudentId, student.getId())
                                .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES))
                .stream()
                .map(TeacherStudentMatch::getTeacherId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return teacherMapper.selectList(new QueryWrapper<>()).stream()
                .filter(teacher -> teacher.getId() != null && !activeTeacherIds.contains(teacher.getId()))
                .filter(teacher -> isEnabledUser(teacher.getUserId()))
                .map(teacher -> new ScoredTeacher(teacher, scoreStudentTeacherPair(student, teacher)))
                .filter(scored -> scored.score() >= 45)
                .sorted(Comparator
                        .comparingDouble(ScoredTeacher::score).reversed()
                        .thenComparing(scored -> scored.teacher().getRating(), Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(MAX_RECOMMENDATIONS)
                .toList();
    }

    private List<ScoredStudent> rankStudentsForTeacher(Teacher teacher) {
        Set<Integer> activeStudentIds = teacherStudentMatchMapper.selectList(
                        new LambdaQueryWrapper<TeacherStudentMatch>()
                                .eq(TeacherStudentMatch::getTeacherId, teacher.getId())
                                .in(TeacherStudentMatch::getStatus, MatchStatusConstants.ACTIVE_STATUSES))
                .stream()
                .map(TeacherStudentMatch::getStudentId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return studentMapper.selectList(new QueryWrapper<>()).stream()
                .filter(student -> student.getId() != null && !activeStudentIds.contains(student.getId()))
                .filter(student -> isEnabledUser(student.getUserId()))
                .map(student -> new ScoredStudent(student, scoreStudentTeacherPair(student, teacher)))
                .filter(scored -> scored.score() >= 45)
                .sorted(Comparator
                        .comparingDouble(ScoredStudent::score).reversed()
                        .thenComparing(scored -> scored.student().getGrade(), Comparator.nullsLast(String::compareTo)))
                .limit(MAX_RECOMMENDATIONS)
                .toList();
    }

    private List<AIRecommendation> syncStudentRecommendations(Student student, List<ScoredTeacher> rankedTeachers) {
        List<AIRecommendation> existing = aiRecommendationMapper.selectList(
                new LambdaQueryWrapper<AIRecommendation>().eq(AIRecommendation::getStudentId, student.getId()));
        Map<Integer, AIRecommendation> existingByTeacherId = existing.stream()
                .filter(rec -> rec.getRecommendedTeacherId() != null)
                .collect(Collectors.toMap(AIRecommendation::getRecommendedTeacherId, Function.identity(), (first, second) -> first, LinkedHashMap::new));

        if (rankedTeachers.isEmpty()) {
            deleteRecommendations(existing);
            return List.of();
        }

        List<AIRecommendation> results = new ArrayList<>();
        Set<Integer> keepTeacherIds = new LinkedHashSet<>();
        for (ScoredTeacher scoredTeacher : rankedTeachers) {
            Teacher teacher = scoredTeacher.teacher();
            keepTeacherIds.add(teacher.getId());

            AIRecommendation recommendation = existingByTeacherId.getOrDefault(teacher.getId(), new AIRecommendation());
            recommendation.setStudentId(student.getId());
            recommendation.setRecommendedTeacherId(teacher.getId());
            recommendation.setMatchScore(scoredTeacher.score());
            recommendation.setReason(aiCompletionService.generateRecommendationReason(student, teacher, scoredTeacher.score()));
            recommendation.setCreatedAt(new Date());

            if (recommendation.getId() == null) {
                aiRecommendationMapper.insert(recommendation);
            } else {
                aiRecommendationMapper.updateById(recommendation);
            }
            results.add(aiRecommendationMapper.selectById(recommendation.getId()));
        }

        deleteObsoleteRecommendations(existing, recommendation ->
                recommendation.getRecommendedTeacherId() != null && !keepTeacherIds.contains(recommendation.getRecommendedTeacherId()));
        return results;
    }

    private List<AIRecommendation> syncTeacherRecommendations(Teacher teacher, List<ScoredStudent> rankedStudents) {
        List<AIRecommendation> existing = aiRecommendationMapper.selectList(
                new LambdaQueryWrapper<AIRecommendation>().eq(AIRecommendation::getRecommendedTeacherId, teacher.getId()));
        Map<Integer, AIRecommendation> existingByStudentId = existing.stream()
                .filter(rec -> rec.getStudentId() != null)
                .collect(Collectors.toMap(AIRecommendation::getStudentId, Function.identity(), (first, second) -> first, LinkedHashMap::new));

        if (rankedStudents.isEmpty()) {
            deleteRecommendations(existing);
            return List.of();
        }

        List<AIRecommendation> results = new ArrayList<>();
        Set<Integer> keepStudentIds = new LinkedHashSet<>();
        for (ScoredStudent scoredStudent : rankedStudents) {
            Student student = scoredStudent.student();
            keepStudentIds.add(student.getId());

            AIRecommendation recommendation = existingByStudentId.getOrDefault(student.getId(), new AIRecommendation());
            recommendation.setStudentId(student.getId());
            recommendation.setRecommendedTeacherId(teacher.getId());
            recommendation.setMatchScore(scoredStudent.score());
            recommendation.setReason(aiCompletionService.generateRecommendationReason(student, teacher, scoredStudent.score()));
            recommendation.setCreatedAt(new Date());

            if (recommendation.getId() == null) {
                aiRecommendationMapper.insert(recommendation);
            } else {
                aiRecommendationMapper.updateById(recommendation);
            }
            results.add(aiRecommendationMapper.selectById(recommendation.getId()));
        }

        deleteObsoleteRecommendations(existing, recommendation ->
                recommendation.getStudentId() != null && !keepStudentIds.contains(recommendation.getStudentId()));
        return results;
    }

    private void deleteRecommendations(List<AIRecommendation> recommendations) {
        deleteObsoleteRecommendations(recommendations, recommendation -> true);
    }

    private void deleteObsoleteRecommendations(List<AIRecommendation> recommendations, Function<AIRecommendation, Boolean> shouldDelete) {
        for (AIRecommendation recommendation : recommendations) {
            if (Boolean.TRUE.equals(shouldDelete.apply(recommendation)) && recommendation.getId() != null) {
                aiRecommendationMapper.deleteById(recommendation.getId());
            }
        }
    }

    private double scoreStudentTeacherPair(Student student, Teacher teacher) {
        String learningNeeds = normalizeText(student.getLearningNeeds());
        String subject = normalizeText(teacher.getSubject());
        String specialties = normalizeText(teacher.getSpecialties());
        String introduction = normalizeText(teacher.getIntroduction());
        String grade = normalizeText(student.getGrade());
        String psychologicalStatus = normalizeText(student.getPsychologicalStatus());

        double score = 45;
        score += subjectKeywordScore(subject, learningNeeds);
        score += overlapScore(learningNeeds, specialties, 18);
        score += overlapScore(learningNeeds, introduction, 8);
        score += gradeScore(subject, grade);

        if (StringUtils.hasText(teacher.getAvailability())) {
            score += 4;
        }
        if (teacher.getRating() != null) {
            score += Math.max(0, (teacher.getRating() - 4.0) * 6);
        }
        if (psychologicalStatus.contains("需关注")
                && (specialties.contains("心理") || specialties.contains("反馈") || introduction.contains("心理"))) {
            score += 6;
        }

        return Math.min(99.0, Math.round(score * 10.0) / 10.0);
    }

    private double subjectKeywordScore(String subject, String learningNeeds) {
        if (!StringUtils.hasText(subject) || !StringUtils.hasText(learningNeeds)) {
            return 0;
        }
        Map<String, List<String>> keywordMap = new HashMap<>();
        keywordMap.put("数学", List.of("数学", "函数", "方程", "几何", "应用题", "计算"));
        keywordMap.put("英语", List.of("英语", "词汇", "听力", "口语", "阅读", "写作", "语法"));
        keywordMap.put("语文", List.of("语文", "作文", "阅读", "文言文", "古诗", "写作"));
        keywordMap.put("物理", List.of("物理", "力学", "实验", "电学", "建模"));

        List<String> keywords = keywordMap.getOrDefault(subject, List.of(subject));
        long hits = keywords.stream().filter(learningNeeds::contains).count();
        if (hits == 0) {
            return 0;
        }
        return Math.min(26, hits * 9);
    }

    private double overlapScore(String source, String target, double maxBonus) {
        if (!StringUtils.hasText(source) || !StringUtils.hasText(target)) {
            return 0;
        }
        long hits = tokenize(source).stream()
                .filter(token -> token.length() >= 2)
                .filter(target::contains)
                .distinct()
                .count();
        return Math.min(maxBonus, hits * 4);
    }

    private double gradeScore(String subject, String grade) {
        if (!StringUtils.hasText(subject) || !StringUtils.hasText(grade)) {
            return 0;
        }
        if (List.of("初一", "初二", "初三").contains(grade) && List.of("数学", "英语", "语文", "物理").contains(subject)) {
            return 5;
        }
        return 0;
    }

    private List<String> tokenize(String value) {
        if (!StringUtils.hasText(value)) {
            return List.of();
        }
        return List.of(value.replace('，', ',').replace('、', ',').replace('。', ',').split("[,\\s]+"));
    }

    private boolean isEnabledUser(Integer userId) {
        User user = userMapper.selectById(userId);
        return user != null && Boolean.TRUE.equals(user.getIsEnabled());
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private List<AIRecommendationVO> toAIRecommendationVOs(List<AIRecommendation> recommendations) {
        if (recommendations == null || recommendations.isEmpty()) {
            return List.of();
        }

        Set<Integer> studentIds = recommendations.stream()
                .map(AIRecommendation::getStudentId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Integer> teacherIds = recommendations.stream()
                .map(AIRecommendation::getRecommendedTeacherId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<Integer, StudentDTO> studentById = buildStudentDTOMap(studentIds);
        Map<Integer, TeacherDTO> teacherById = buildTeacherDTOMap(teacherIds);

        List<AIRecommendationVO> results = new ArrayList<>(recommendations.size());
        for (AIRecommendation recommendation : recommendations) {
            AIRecommendationVO vo = new AIRecommendationVO();
            BeanUtil.copyProperties(recommendation, vo);
            vo.setStudent(studentById.get(recommendation.getStudentId()));
            vo.setTeacher(teacherById.get(recommendation.getRecommendedTeacherId()));
            results.add(vo);
        }
        return results;
    }

    private Map<Integer, StudentDTO> buildStudentDTOMap(Set<Integer> studentIds) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        List<Student> students = studentMapper.selectBatchIds(studentIds);
        Set<Integer> userIds = students.stream()
                .map(Student::getUserId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Integer, User> userById = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (left, right) -> left));

        Map<Integer, StudentDTO> studentById = new LinkedHashMap<>();
        for (Student student : students) {
            StudentDTO studentDTO = new StudentDTO();
            BeanUtil.copyProperties(student, studentDTO);
            User user = userById.get(student.getUserId());
            if (user != null) {
                UserDTO userDTO = new UserDTO();
                BeanUtil.copyProperties(user, userDTO);
                studentDTO.setUser(userDTO);
            }
            studentById.put(student.getId(), studentDTO);
        }
        return studentById;
    }

    private Map<Integer, TeacherDTO> buildTeacherDTOMap(Set<Integer> teacherIds) {
        if (teacherIds.isEmpty()) {
            return Map.of();
        }
        List<Teacher> teachers = teacherMapper.selectBatchIds(teacherIds);
        Set<Integer> userIds = teachers.stream()
                .map(Teacher::getUserId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Integer, User> userById = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (left, right) -> left));

        Map<Integer, TeacherDTO> teacherById = new LinkedHashMap<>();
        for (Teacher teacher : teachers) {
            TeacherDTO teacherDTO = new TeacherDTO();
            BeanUtil.copyProperties(teacher, teacherDTO);
            User user = userById.get(teacher.getUserId());
            if (user != null) {
                UserDTO userDTO = new UserDTO();
                BeanUtil.copyProperties(user, userDTO);
                teacherDTO.setUser(userDTO);
            }
            teacherById.put(teacher.getId(), teacherDTO);
        }
        return teacherById;
    }

    private record ScoredTeacher(Teacher teacher, double score) {
    }

    private record ScoredStudent(Student student, double score) {
    }
}
