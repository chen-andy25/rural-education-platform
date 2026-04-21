package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.rural_education_platform.entity.SystemSetting;
import com.example.rural_education_platform.mapper.SystemSettingMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ContentModerationService {

    public static final String BAD_WORDS_SETTING_KEY = "moderation_bad_words";

    private final SystemSettingMapper systemSettingMapper;

    @Value("${app.moderation.default-bad-words:}")
    private String defaultBadWords;

    private volatile List<String> badWords = List.of();

    @PostConstruct
    public void init() {
        reloadBadWords();
    }

    public List<String> reloadBadWords() {
        String rawBadWords = resolveBadWordsSetting();
        this.badWords = Arrays.stream(rawBadWords.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
        return badWords;
    }

    public String moderateText(String text) {
        if (!StringUtils.hasText(text)) {
            return text;
        }

        String moderated = text;
        for (String badWord : badWords) {
            moderated = replaceIgnoreCase(moderated, badWord);
        }
        return moderated;
    }

    private String resolveBadWordsSetting() {
        SystemSetting setting = systemSettingMapper.selectOne(new LambdaQueryWrapper<SystemSetting>()
                .eq(SystemSetting::getSettingKey, BAD_WORDS_SETTING_KEY)
                .last("limit 1"));
        if (setting != null && StringUtils.hasText(setting.getSettingValue())) {
            return setting.getSettingValue();
        }
        return defaultBadWords == null ? "" : defaultBadWords;
    }

    private String replaceIgnoreCase(String text, String badWord) {
        Pattern pattern = Pattern.compile(Pattern.quote(badWord), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        Matcher matcher = pattern.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, Matcher.quoteReplacement("*".repeat(matcher.group().length())));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}
