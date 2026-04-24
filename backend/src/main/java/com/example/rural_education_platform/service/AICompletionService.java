package com.example.rural_education_platform.service;

import com.example.rural_education_platform.config.AIProperties;
import com.example.rural_education_platform.constant.SystemSettingKeys;
import com.example.rural_education_platform.dto.AIChatRequestDTO;
import com.example.rural_education_platform.dto.AIChatResponseDTO;
import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.TeacherDTO;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.exception.AppException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AICompletionService {

    private final AIProperties aiProperties;
    private final RestClient.Builder restClientBuilder;
    private final SystemSettingService systemSettingService;
    private final ObjectMapper objectMapper;

    public AIChatResponseDTO chat(AIChatRequestDTO requestDTO) {
        if (requestDTO == null || !StringUtils.hasText(requestDTO.getMessage())) {
            throw AppException.badRequest("AI 消息不能为空");
        }

        String role = StringUtils.hasText(requestDTO.getRole()) ? requestDTO.getRole().trim() : "student";
        EffectiveAIConfig config = resolveConfig();
        String reply = complete(
                config,
                """
                你是乡村助学平台的学习助手。请使用简洁、鼓励式的中文回答，不夸大承诺，不输出与学习无关的内容。
                回答要适合%s角色阅读，优先给出可执行建议。
                """.formatted(role),
                requestDTO.getMessage().trim(),
                500);
        return new AIChatResponseDTO(reply, config.model());
    }

    public String generateRecommendationReason(Student student, Teacher teacher, double matchScore) {
        String prompt = """
                请为乡村助学平台生成一条中文推荐理由，长度控制在45字以内。
                学生年级：%s
                学生学习需求：%s
                学生心理状态：%s
                教师科目：%s
                教师专长：%s
                教师可服务时间：%s
                匹配分：%.1f
                只输出推荐理由，不要加前缀。
                """.formatted(
                nullSafe(student == null ? null : student.getGrade()),
                nullSafe(student == null ? null : student.getLearningNeeds()),
                nullSafe(student == null ? null : student.getPsychologicalStatus()),
                nullSafe(teacher == null ? null : teacher.getSubject()),
                nullSafe(teacher == null ? null : teacher.getSpecialties()),
                nullSafe(teacher == null ? null : teacher.getAvailability()),
                matchScore);
        return complete(
                resolveConfig(),
                "你是一名教学匹配顾问，请给出准确、自然、简洁的推荐理由。",
                prompt,
                120);
    }

    public List<RecommendationChoice> recommendTeachersForStudent(StudentDTO student, List<TeacherDTO> teachers, int limit) {
        if (student == null || teachers == null || teachers.isEmpty() || limit <= 0) {
            return List.of();
        }

        Set<Integer> allowedIds = teachers.stream()
                .map(TeacherDTO::getId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (allowedIds.isEmpty()) {
            return List.of();
        }

        List<Map<String, Object>> candidates = teachers.stream()
                .filter(teacher -> teacher.getId() != null)
                .map(this::toTeacherCandidatePayload)
                .toList();

        String systemPrompt = """
                你是乡村助学平台的教师匹配顾问，需要根据学生档案，从教师候选中筛选最适合的教师。
                你必须综合考虑学科匹配、年级阶段、学习需求、教师特长、可服务时间和心理支持适配度。
                只输出严格 JSON，不要输出 markdown，不要输出解释性前缀。
                """;
        String userPrompt = """
                请从下面候选教师中选出最多 %d 位最适合该学生的教师。

                输出要求：
                1. 只能使用候选中的 candidate_id。
                2. match_score 使用 0 到 100 之间的数字，越高表示越匹配。
                3. reason 使用简洁中文，控制在 45 字以内。
                4. 如果候选整体都不适合，可以返回空数组。
                5. 只允许输出以下 JSON 结构：
                {"recommendations":[{"candidate_id":1,"match_score":92.5,"reason":"推荐理由"}]}

                学生档案：
                %s

                教师候选：
                %s
                """.formatted(
                limit,
                toJson(Map.of(
                        "name", nullSafe(student.getUser() == null ? null : student.getUser().getName()),
                        "grade", nullSafe(student.getGrade()),
                        "school", nullSafe(student.getSchool()),
                        "learning_needs", nullSafe(student.getLearningNeeds()),
                        "psychological_status", nullSafe(student.getPsychologicalStatus())
                )),
                toJson(candidates));

        return recommendCandidates(systemPrompt, userPrompt, allowedIds, limit);
    }

    public List<RecommendationChoice> recommendStudentsForTeacher(TeacherDTO teacher, List<StudentDTO> students, int limit) {
        if (teacher == null || students == null || students.isEmpty() || limit <= 0) {
            return List.of();
        }

        Set<Integer> allowedIds = students.stream()
                .map(StudentDTO::getId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (allowedIds.isEmpty()) {
            return List.of();
        }

        List<Map<String, Object>> candidates = students.stream()
                .filter(student -> student.getId() != null)
                .map(this::toStudentCandidatePayload)
                .toList();

        String systemPrompt = """
                你是乡村助学平台的学生匹配顾问，需要根据教师画像，从学生候选中筛选最适合建立辅导关系的学生。
                你必须综合考虑学科对应、学生学习需求、年级阶段、教师特长、学习状态和心理支持适配度。
                只输出严格 JSON，不要输出 markdown，不要输出解释性前缀。
                """;
        String userPrompt = """
                请从下面候选学生中选出最多 %d 位最适合该教师的学生。

                输出要求：
                1. 只能使用候选中的 candidate_id。
                2. match_score 使用 0 到 100 之间的数字，越高表示越匹配。
                3. reason 使用简洁中文，控制在 45 字以内。
                4. 如果候选整体都不适合，可以返回空数组。
                5. 只允许输出以下 JSON 结构：
                {"recommendations":[{"candidate_id":1,"match_score":92.5,"reason":"推荐理由"}]}

                教师画像：
                %s

                学生候选：
                %s
                """.formatted(
                limit,
                toJson(Map.of(
                        "name", nullSafe(teacher.getUser() == null ? null : teacher.getUser().getName()),
                        "subject", nullSafe(teacher.getSubject()),
                        "education", nullSafe(teacher.getEducation()),
                        "experience", nullSafe(teacher.getExperience()),
                        "specialties", nullSafe(teacher.getSpecialties()),
                        "availability", nullSafe(teacher.getAvailability()),
                        "introduction", nullSafe(teacher.getIntroduction()),
                        "rating", teacher.getRating() == null ? 0 : teacher.getRating()
                )),
                toJson(candidates));

        return recommendCandidates(systemPrompt, userPrompt, allowedIds, limit);
    }

    public boolean isEnabled() {
        return resolveConfig().enabled();
    }

    private String complete(EffectiveAIConfig config, String systemPrompt, String userPrompt, int maxTokens) {
        ensureConfigured(config);

        RestClient client = restClientBuilder.build();
        try {
            return callCompletion(client, config, config.model(), systemPrompt, userPrompt, maxTokens);
        } catch (AppException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            String fallbackModel = StringUtils.hasText(aiProperties.getModel()) ? aiProperties.getModel().trim() : "";
            boolean canFallback = StringUtils.hasText(fallbackModel) && !fallbackModel.equals(config.model());
            if (!canFallback) {
                throw AppException.internal("AI 服务调用失败，请检查 API 地址、模型和密钥配置", exception);
            }

            try {
                return callCompletion(client, config, fallbackModel, systemPrompt, userPrompt, maxTokens);
            } catch (RestClientException retryException) {
                throw AppException.internal("AI 服务调用失败，请检查 API 地址、模型和密钥配置", retryException);
            } catch (Exception retryException) {
                throw AppException.internal("AI 服务返回内容解析失败", retryException);
            }
        } catch (RestClientException exception) {
            throw AppException.internal("AI 服务调用失败，请检查 API 地址、模型和密钥配置", exception);
        } catch (Exception exception) {
            throw AppException.internal("AI 服务返回内容解析失败", exception);
        }
    }

    private List<RecommendationChoice> recommendCandidates(
            String systemPrompt,
            String userPrompt,
            Set<Integer> allowedIds,
            int limit
    ) {
        EffectiveAIConfig config = resolveConfig();
        ensureConfigured(config);

        try {
            String content = complete(config, systemPrompt, userPrompt, 900);
            JsonNode root = objectMapper.readTree(extractJsonPayload(content));
            JsonNode recommendationsNode = root.isArray() ? root : root.path("recommendations");
            if (!recommendationsNode.isArray()) {
                return List.of();
            }

            Map<Integer, RecommendationChoice> deduplicated = new LinkedHashMap<>();
            for (JsonNode item : recommendationsNode) {
                Integer candidateId = readInteger(item, "candidate_id", "candidateId", "id");
                if (candidateId == null || !allowedIds.contains(candidateId)) {
                    continue;
                }

                double score = readDouble(item, "match_score", "matchScore", "score");
                if (score > 0 && score <= 1) {
                    score = score * 100;
                }
                score = Math.max(0, Math.min(100, Math.round(score * 10.0) / 10.0));

                String reason = readText(item, "reason", "match_reason", "matchReason");
                if (!StringUtils.hasText(reason)) {
                    reason = "AI 综合分析认为该候选较匹配。";
                }
                String normalizedReason = reason.trim();
                if (normalizedReason.length() > 45) {
                    normalizedReason = normalizedReason.substring(0, 45);
                }

                deduplicated.put(candidateId, new RecommendationChoice(candidateId, score, normalizedReason));
            }

            return deduplicated.values().stream()
                    .sorted((left, right) -> Double.compare(right.matchScore(), left.matchScore()))
                    .limit(limit)
                    .toList();
        } catch (Exception exception) {
            throw AppException.internal("AI 推荐结果解析失败", exception);
        }
    }

    private String callCompletion(
            RestClient client,
            EffectiveAIConfig config,
            String model,
            String systemPrompt,
            String userPrompt,
            int maxTokens
    ) {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)),
                "temperature", 0.4,
                "max_tokens", maxTokens);

        JsonNode response = client.post()
                .uri(resolveChatCompletionsUrl(config.apiUrl()))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + config.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(JsonNode.class);

        String content = response == null
                ? null
                : response.path("choices").path(0).path("message").path("content").asText(null);
        if (!StringUtils.hasText(content)) {
            throw AppException.internal("AI 服务返回了空内容");
        }
        return content.trim();
    }

    private void ensureConfigured(EffectiveAIConfig config) {
        if (!config.enabled()) {
            throw AppException.badRequest("AI 服务未启用，请先配置本地 AI 环境变量");
        }
        if (!StringUtils.hasText(config.apiKey())
                || !StringUtils.hasText(config.apiUrl())
                || !StringUtils.hasText(config.model())) {
            throw AppException.badRequest("AI 服务配置不完整，请设置 AI_API_KEY、AI_API_URL、AI_MODEL");
        }
    }

    private EffectiveAIConfig resolveConfig() {
        Map<String, String> settings = systemSettingService.getSettingsByKeys(List.of(
                SystemSettingKeys.AI_ENABLED,
                SystemSettingKeys.AI_API_URL,
                SystemSettingKeys.AI_MODEL,
                SystemSettingKeys.AI_API_KEY));

        boolean enabled = settings.containsKey(SystemSettingKeys.AI_ENABLED)
                ? Boolean.parseBoolean(settings.get(SystemSettingKeys.AI_ENABLED))
                : aiProperties.isEnabled();
        String apiUrl = firstNonBlank(settings.get(SystemSettingKeys.AI_API_URL), aiProperties.getApiUrl());
        String model = firstNonBlank(settings.get(SystemSettingKeys.AI_MODEL), aiProperties.getModel());
        String apiKey = firstNonBlank(settings.get(SystemSettingKeys.AI_API_KEY), aiProperties.getApiKey());

        return new EffectiveAIConfig(enabled, apiUrl, model, apiKey);
    }

    private String normalizeApiUrl(String url) {
        String trimmed = url == null ? "" : url.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private String resolveChatCompletionsUrl(String apiUrl) {
        String normalizedUrl = normalizeApiUrl(apiUrl);
        if (normalizedUrl.toLowerCase(Locale.ROOT).endsWith("/chat/completions")) {
            return normalizedUrl;
        }
        return normalizedUrl + "/chat/completions";
    }

    private String firstNonBlank(String primary, String fallback) {
        if (StringUtils.hasText(primary)) {
            return primary.trim();
        }
        return StringUtils.hasText(fallback) ? fallback.trim() : "";
    }

    private Integer readInteger(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = node.path(fieldName);
            if (value.isInt() || value.isLong()) {
                return value.asInt();
            }
            if (value.isTextual() && StringUtils.hasText(value.asText())) {
                try {
                    return Integer.parseInt(value.asText().trim());
                } catch (NumberFormatException ignored) {
                    // ignore and try next
                }
            }
        }
        return null;
    }

    private double readDouble(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = node.path(fieldName);
            if (value.isNumber()) {
                return value.asDouble();
            }
            if (value.isTextual() && StringUtils.hasText(value.asText())) {
                try {
                    return Double.parseDouble(value.asText().trim());
                } catch (NumberFormatException ignored) {
                    // ignore and try next
                }
            }
        }
        return 0;
    }

    private String readText(JsonNode node, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = node.path(fieldName);
            if (value.isTextual() && StringUtils.hasText(value.asText())) {
                return value.asText().trim();
            }
        }
        return "";
    }

    private String extractJsonPayload(String rawContent) {
        if (!StringUtils.hasText(rawContent)) {
            return "{\"recommendations\":[]}";
        }

        String content = rawContent.trim();
        if (content.startsWith("```")) {
            content = content.replaceFirst("^```(?:json)?\\s*", "");
            content = content.replaceFirst("\\s*```$", "");
        }

        int objectStart = content.indexOf('{');
        int objectEnd = content.lastIndexOf('}');
        int arrayStart = content.indexOf('[');
        int arrayEnd = content.lastIndexOf(']');

        if (objectStart >= 0 && objectEnd > objectStart && (arrayStart < 0 || objectStart <= arrayStart)) {
            return content.substring(objectStart, objectEnd + 1);
        }
        if (arrayStart >= 0 && arrayEnd > arrayStart) {
            return "{\"recommendations\":" + content.substring(arrayStart, arrayEnd + 1) + "}";
        }
        return content;
    }

    private Map<String, Object> toTeacherCandidatePayload(TeacherDTO teacher) {
        return Map.of(
                "candidate_id", teacher.getId(),
                "name", nullSafe(teacher.getUser() == null ? null : teacher.getUser().getName()),
                "subject", nullSafe(teacher.getSubject()),
                "education", nullSafe(teacher.getEducation()),
                "experience", nullSafe(teacher.getExperience()),
                "specialties", nullSafe(teacher.getSpecialties()),
                "availability", nullSafe(teacher.getAvailability()),
                "introduction", nullSafe(teacher.getIntroduction()),
                "rating", teacher.getRating() == null ? 0 : teacher.getRating()
        );
    }

    private Map<String, Object> toStudentCandidatePayload(StudentDTO student) {
        return Map.of(
                "candidate_id", student.getId(),
                "name", nullSafe(student.getUser() == null ? null : student.getUser().getName()),
                "grade", nullSafe(student.getGrade()),
                "school", nullSafe(student.getSchool()),
                "learning_needs", nullSafe(student.getLearningNeeds()),
                "psychological_status", nullSafe(student.getPsychologicalStatus())
        );
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(payload);
        } catch (Exception exception) {
            throw AppException.internal("AI 请求内容序列化失败", exception);
        }
    }

    private String nullSafe(String value) {
        return StringUtils.hasText(value) ? value.trim() : "无";
    }

    public record RecommendationChoice(Integer candidateId, double matchScore, String reason) {
    }

    private record EffectiveAIConfig(boolean enabled, String apiUrl, String model, String apiKey) {
    }
}
