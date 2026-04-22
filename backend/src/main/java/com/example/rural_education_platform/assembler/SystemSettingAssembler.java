package com.example.rural_education_platform.assembler;

import com.example.rural_education_platform.constant.SystemSettingKeys;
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
        Object platformName = settings.get(SystemSettingKeys.PLATFORM_NAME);
        if (platformName != null) {
            view.setPlatformName(String.valueOf(platformName));
        }
        Object threshold = settings.get(SystemSettingKeys.AI_RECOMMENDATION_THRESHOLD);
        if (threshold != null) {
            view.setAiRecommendationThreshold(String.valueOf(threshold));
        }
        Object moderationBadWords = settings.get(SystemSettingKeys.MODERATION_BAD_WORDS);
        if (moderationBadWords != null) {
            view.setModerationBadWords(String.valueOf(moderationBadWords));
        }
        return view;
    }
}
