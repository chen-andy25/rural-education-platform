package com.example.rural_education_platform.service.impl;

import com.example.rural_education_platform.assembler.RoleDTOAssembler;
import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.constant.MatchStatusConstants;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.TeacherDTO;
import com.example.rural_education_platform.entity.AIRecommendation;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.entity.TeacherStudentMatch;
import com.example.rural_education_platform.mapper.AIRecommendationMapper;
import com.example.rural_education_platform.mapper.StudentMapper;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.mapper.TeacherStudentMatchMapper;
import com.example.rural_education_platform.service.AICompletionService;
import com.example.rural_education_platform.service.AIRecommendationService;
import com.example.rural_education_platform.service.DashboardRefreshService;
import com.example.rural_education_platform.vo.AIRecommendationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIRecommendationServiceImpl extends ServiceImpl<AIRecommendationMapper, AIRecommendation> implements AIRecommendationService {

    private static final int MAX_RECOMMENDATIONS = 3;
    private static final int AI_CANDIDATE_POOL_SIZE = 8;
    private static final double HEURISTIC_MATCH_THRESHOLD = 45;
    private static final List<String> AI_REFRESH_SCOPES = List.of("dashboard", "ai");
    private static final String ENABLED_USER_IDS_SQL = "SELECT id FROM users WHERE is_enabled = 1";

    private final AIRecommendationMapper aiRecommendationMapper;
    private final StudentMapper studentMapper;
    private final TeacherMapper teacherMapper;
    private final TeacherStudentMatchMapper teacherStudentMatchMapper;
    private final AICompletionService aiCompletionService;
    private final DashboardRefreshService dashboardRefreshService;
    private final RoleDTOAssembler roleDTOAssembler;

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

        List<ScoredTeacher> heuristicCandidates = teacherMapper.selectList(
                        new LambdaQueryWrapper<Teacher>()
                                .inSql(Teacher::getUserId, ENABLED_USER_IDS_SQL))
                .stream()
                .filter(teacher -> teacher.getId() != null && !activeTeacherIds.contains(teacher.getId()))
                .map(teacher -> new ScoredTeacher(teacher, scoreStudentTeacherPair(student, teacher), null))
                .sorted(Comparator
                        .comparingDouble(ScoredTeacher::score).reversed()
                        .thenComparing(scored -> scored.teacher().getRating(), Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        Optional<List<ScoredTeacher>> aiRanked = rankTeachersForStudentWithAI(student, heuristicCandidates);
        if (aiRanked.isPresent()) {
            return aiRanked.get();
        }

        return heuristicCandidates.stream()
                .filter(scored -> scored.score() >= HEURISTIC_MATCH_THRESHOLD)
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

        List<ScoredStudent> heuristicCandidates = studentMapper.selectList(
                        new LambdaQueryWrapper<Student>()
                                .inSql(Student::getUserId, ENABLED_USER_IDS_SQL))
                .stream()
                .filter(student -> student.getId() != null && !activeStudentIds.contains(student.getId()))
                .map(student -> new ScoredStudent(student, scoreStudentTeacherPair(student, teacher), null))
                .sorted(Comparator
                        .comparingDouble(ScoredStudent::score).reversed()
                        .thenComparing(scored -> scored.student().getGrade(), Comparator.nullsLast(String::compareTo)))
                .toList();

        Optional<List<ScoredStudent>> aiRanked = rankStudentsForTeacherWithAI(teacher, heuristicCandidates);
        if (aiRanked.isPresent()) {
            return aiRanked.get();
        }

        return heuristicCandidates.stream()
                .filter(scored -> scored.score() >= HEURISTIC_MATCH_THRESHOLD)
                .limit(MAX_RECOMMENDATIONS)
                .toList();
    }

    private Optional<List<ScoredTeacher>> rankTeachersForStudentWithAI(Student student, List<ScoredTeacher> heuristicCandidates) {
        if (student == null
                || student.getId() == null
                || heuristicCandidates == null
                || heuristicCandidates.isEmpty()
                || !aiCompletionService.isEnabled()) {
            return Optional.empty();
        }

        List<ScoredTeacher> candidatePool = heuristicCandidates.stream()
                .limit(AI_CANDIDATE_POOL_SIZE)
                .toList();
        Map<Integer, TeacherDTO> teacherById = roleDTOAssembler.buildTeacherDTOMap(candidateTeacherIds(candidatePool));
        StudentDTO studentDTO = roleDTOAssembler.buildStudentDTOMap(Set.of(student.getId())).get(student.getId());
        if (studentDTO == null || teacherById.isEmpty()) {
            return Optional.empty();
        }

        List<TeacherDTO> teacherCandidates = candidatePool.stream()
                .map(scored -> teacherById.get(scored.teacher().getId()))
                .filter(Objects::nonNull)
                .toList();
        if (teacherCandidates.isEmpty()) {
            return Optional.empty();
        }

        try {
            Map<Integer, ScoredTeacher> candidateById = candidatePool.stream()
                    .collect(Collectors.toMap(
                            scored -> scored.teacher().getId(),
                            Function.identity(),
                            (left, right) -> left,
                            LinkedHashMap::new));

            List<ScoredTeacher> aiRanked = aiCompletionService
                    .recommendTeachersForStudent(studentDTO, teacherCandidates, MAX_RECOMMENDATIONS)
                    .stream()
                    .map(choice -> toAIRankedTeacher(choice, candidateById))
                    .filter(Objects::nonNull)
                    .toList();
            if (aiRanked.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(aiRanked);
        } catch (Exception exception) {
            log.warn(
                    "AI teacher recommendation fallback used, studentId={}, message={}",
                    student.getId(),
                    exception.getMessage());
            return Optional.empty();
        }
    }

    private Optional<List<ScoredStudent>> rankStudentsForTeacherWithAI(Teacher teacher, List<ScoredStudent> heuristicCandidates) {
        if (teacher == null
                || teacher.getId() == null
                || heuristicCandidates == null
                || heuristicCandidates.isEmpty()
                || !aiCompletionService.isEnabled()) {
            return Optional.empty();
        }

        List<ScoredStudent> candidatePool = heuristicCandidates.stream()
                .limit(AI_CANDIDATE_POOL_SIZE)
                .toList();
        Map<Integer, StudentDTO> studentById = roleDTOAssembler.buildStudentDTOMap(candidateStudentIds(candidatePool));
        TeacherDTO teacherDTO = roleDTOAssembler.buildTeacherDTOMap(Set.of(teacher.getId())).get(teacher.getId());
        if (teacherDTO == null || studentById.isEmpty()) {
            return Optional.empty();
        }

        List<StudentDTO> studentCandidates = candidatePool.stream()
                .map(scored -> studentById.get(scored.student().getId()))
                .filter(Objects::nonNull)
                .toList();
        if (studentCandidates.isEmpty()) {
            return Optional.empty();
        }

        try {
            Map<Integer, ScoredStudent> candidateById = candidatePool.stream()
                    .collect(Collectors.toMap(
                            scored -> scored.student().getId(),
                            Function.identity(),
                            (left, right) -> left,
                            LinkedHashMap::new));

            List<ScoredStudent> aiRanked = aiCompletionService
                    .recommendStudentsForTeacher(teacherDTO, studentCandidates, MAX_RECOMMENDATIONS)
                    .stream()
                    .map(choice -> toAIRankedStudent(choice, candidateById))
                    .filter(Objects::nonNull)
                    .toList();
            if (aiRanked.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(aiRanked);
        } catch (Exception exception) {
            log.warn(
                    "AI student recommendation fallback used, teacherId={}, message={}",
                    teacher.getId(),
                    exception.getMessage());
            return Optional.empty();
        }
    }

    private Set<Integer> candidateTeacherIds(List<ScoredTeacher> candidatePool) {
        return candidatePool.stream()
                .map(scored -> scored.teacher().getId())
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<Integer> candidateStudentIds(List<ScoredStudent> candidatePool) {
        return candidatePool.stream()
                .map(scored -> scored.student().getId())
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private ScoredTeacher toAIRankedTeacher(
            AICompletionService.RecommendationChoice choice,
            Map<Integer, ScoredTeacher> candidateById
    ) {
        if (choice == null || choice.candidateId() == null) {
            return null;
        }
        ScoredTeacher candidate = candidateById.get(choice.candidateId());
        if (candidate == null) {
            return null;
        }
        return new ScoredTeacher(
                candidate.teacher(),
                normalizeScore(choice.matchScore(), candidate.score()),
                normalizeReason(choice.reason()));
    }

    private ScoredStudent toAIRankedStudent(
            AICompletionService.RecommendationChoice choice,
            Map<Integer, ScoredStudent> candidateById
    ) {
        if (choice == null || choice.candidateId() == null) {
            return null;
        }
        ScoredStudent candidate = candidateById.get(choice.candidateId());
        if (candidate == null) {
            return null;
        }
        return new ScoredStudent(
                candidate.student(),
                normalizeScore(choice.matchScore(), candidate.score()),
                normalizeReason(choice.reason()));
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
            recommendation.setReason(resolveRecommendationReason(student, teacher, scoredTeacher.score(), scoredTeacher.reason()));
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
            recommendation.setReason(resolveRecommendationReason(student, teacher, scoredStudent.score(), scoredStudent.reason()));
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

    private String resolveRecommendationReason(Student student, Teacher teacher, double matchScore, String preferredReason) {
        String normalizedReason = normalizeReason(preferredReason);
        if (StringUtils.hasText(normalizedReason)) {
            return normalizedReason;
        }
        return buildRecommendationReason(student, teacher, matchScore);
    }

    private String buildRecommendationReason(Student student, Teacher teacher, double matchScore) {
        try {
            return aiCompletionService.generateRecommendationReason(student, teacher, matchScore);
        } catch (Exception exception) {
            log.warn(
                    "Fallback recommendation reason used, studentId={}, teacherId={}, message={}",
                    student == null ? null : student.getId(),
                    teacher == null ? null : teacher.getId(),
                    exception.getMessage());
            return fallbackRecommendationReason(student, teacher, matchScore);
        }
    }

    private String fallbackRecommendationReason(Student student, Teacher teacher, double matchScore) {
        String subject = StringUtils.hasText(teacher == null ? null : teacher.getSubject())
                ? teacher.getSubject().trim()
                : "综合";
        String grade = StringUtils.hasText(student == null ? null : student.getGrade())
                ? student.getGrade().trim()
                : "当前阶段";
        String reason = "匹配分%.1f，建议由%s教师针对%s学习需求开展辅导。".formatted(matchScore, subject, grade);
        return reason.length() > 45 ? reason.substring(0, 45) : reason;
    }

    private double normalizeScore(double preferredScore, double fallbackScore) {
        double resolved = preferredScore > 0 ? preferredScore : fallbackScore;
        return Math.max(0, Math.min(100, Math.round(resolved * 10.0) / 10.0));
    }

    private String normalizeReason(String reason) {
        if (!StringUtils.hasText(reason)) {
            return null;
        }
        String trimmed = reason.trim();
        return trimmed.length() > 45 ? trimmed.substring(0, 45) : trimmed;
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

        Map<Integer, StudentDTO> studentById = roleDTOAssembler.buildStudentDTOMap(studentIds);
        Map<Integer, TeacherDTO> teacherById = roleDTOAssembler.buildTeacherDTOMap(teacherIds);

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

    private record ScoredTeacher(Teacher teacher, double score, String reason) {
    }

    private record ScoredStudent(Student student, double score, String reason) {
    }
}
