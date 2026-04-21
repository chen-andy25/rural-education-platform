package com.example.rural_education_platform.assembler;

import com.example.rural_education_platform.vo.admin.AdminSettingsVO;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SystemSettingAssembler {

    public AdminSettingsVO toAdminSettingsVO(Map<String, Object> settings) {
        AdminSettingsVO view = new AdminSettingsVO();
        if (settings == null || settings.isEmpty()) {
            return view;
        }
        Object platformName = settings.get("platform_name");
        if (platformName != null) {
            view.setPlatformName(String.valueOf(platformName));
        }
        Object threshold = settings.get("ai_recommendation_threshold");
        if (threshold != null) {
            view.setAiRecommendationThreshold(String.valueOf(threshold));
        }
        Object moderationBadWords = settings.get("moderation_bad_words");
        if (moderationBadWords != null) {
            view.setModerationBadWords(String.valueOf(moderationBadWords));
        }
        return view;
    }
}
