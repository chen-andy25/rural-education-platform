package com.example.rural_education_platform.service;

import com.example.rural_education_platform.config.AIProperties;
import com.example.rural_education_platform.constant.SystemSettingKeys;
import com.example.rural_education_platform.dto.AIChatRequestDTO;
import com.example.rural_education_platform.dto.AIChatResponseDTO;
import com.example.rural_education_platform.entity.Student;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.exception.AppException;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AICompletionService {

    private final AIProperties aiProperties;
    private final RestClient.Builder restClientBuilder;
    private final SystemSettingService systemSettingService;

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

    public boolean isEnabled() {
        return resolveConfig().enabled();
    }

    private String complete(EffectiveAIConfig config, String systemPrompt, String userPrompt, int maxTokens) {
        ensureConfigured(config);

        RestClient client = restClientBuilder.build();
        Map<String, Object> requestBody = Map.of(
                "model", config.model(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)),
                "temperature", 0.4,
                "max_tokens", maxTokens);

        try {
            JsonNode response = client.post()
                    .uri(normalizeApiUrl(config.apiUrl()) + "/chat/completions")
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
        } catch (AppException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw AppException.internal("AI 服务调用失败，请检查 API 地址、模型和密钥配置", exception);
        } catch (Exception exception) {
            throw AppException.internal("AI 服务返回内容解析失败", exception);
        }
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

    private String firstNonBlank(String primary, String fallback) {
        if (StringUtils.hasText(primary)) {
            return primary.trim();
        }
        return StringUtils.hasText(fallback) ? fallback.trim() : "";
    }

    private String nullSafe(String value) {
        return StringUtils.hasText(value) ? value.trim() : "无";
    }

    private record EffectiveAIConfig(boolean enabled, String apiUrl, String model, String apiKey) {
    }
}
