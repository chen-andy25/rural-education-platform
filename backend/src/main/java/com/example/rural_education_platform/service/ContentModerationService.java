package com.example.rural_education_platform.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ContentModerationService {

    private final List<String> badWords;

    public ContentModerationService(@Value("${app.moderation.bad-words}") String rawBadWords) {
        this.badWords = Arrays.stream(rawBadWords.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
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
