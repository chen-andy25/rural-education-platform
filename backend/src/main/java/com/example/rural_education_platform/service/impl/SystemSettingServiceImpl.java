package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.assembler.SystemSettingAssembler;
import com.example.rural_education_platform.config.AIProperties;
import com.example.rural_education_platform.constant.SystemSettingKeys;
import com.example.rural_education_platform.dto.AdminAIConfigUpdateDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.SystemSettingDTO;
import com.example.rural_education_platform.dto.UpdateSystemSettingDTO;
import com.example.rural_education_platform.entity.SystemSetting;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.SystemSettingMapper;
import com.example.rural_education_platform.service.ContentModerationService;
import com.example.rural_education_platform.service.DashboardRefreshService;
import com.example.rural_education_platform.service.SystemSettingService;
import com.example.rural_education_platform.vo.admin.AdminAIConfigVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SystemSettingServiceImpl extends ServiceImpl<SystemSettingMapper, SystemSetting> implements SystemSettingService {

    @Autowired
    private SystemSettingMapper systemSettingMapper;

    @Autowired
    private SystemSettingAssembler systemSettingAssembler;

    @Autowired
    private ContentModerationService contentModerationService;

    @Autowired
    private DashboardRefreshService dashboardRefreshService;

    @Autowired
    private AIProperties aiProperties;

    @Override
    @Transactional(readOnly = true)
    public Result getSettings() {
        QueryWrapper<SystemSetting> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByAsc("setting_key");
        List<SystemSetting> settings = systemSettingMapper.selectList(queryWrapper);

        Map<String, Object> payload = new LinkedHashMap<>();
        for (SystemSetting setting : settings) {
            payload.put(setting.getSettingKey(), setting.getSettingValue());
        }

        return Result.ok(systemSettingAssembler.toAdminSettingsVO(payload));
    }

    @Override
    @Transactional
    public Result updateSettings(Map<String, Object> settings) {
        if (settings == null || settings.isEmpty()) {
            return Result.ok(systemSettingAssembler.toAdminSettingsVO(new LinkedHashMap<>()));
        }

        boolean reloadModeration = false;
        for (Map.Entry<String, Object> entry : settings.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isBlank()) {
                continue;
            }
            upsertSettingValue(key, entry.getValue() == null ? null : String.valueOf(entry.getValue()));

            if (ContentModerationService.BAD_WORDS_SETTING_KEY.equals(key)) {
                reloadModeration = true;
            }
        }

        if (reloadModeration) {
            contentModerationService.reloadBadWords();
        }
        return getSettings();
    }

    @Override
    @Transactional(readOnly = true)
    public Result getAiConfig() {
        return Result.ok(buildAdminAIConfigVO(loadEffectiveAiSettings()));
    }

    @Override
    @Transactional
    public Result updateAiConfig(AdminAIConfigUpdateDTO dto) {
        if (dto == null) {
            return getAiConfig();
        }

        if (dto.getEnabled() != null) {
            upsertSettingValue(SystemSettingKeys.AI_ENABLED, String.valueOf(dto.getEnabled()));
        }
        if (StringUtils.hasText(dto.getApiUrl())) {
            upsertSettingValue(SystemSettingKeys.AI_API_URL, dto.getApiUrl().trim());
        }
        if (StringUtils.hasText(dto.getModel())) {
            upsertSettingValue(SystemSettingKeys.AI_MODEL, dto.getModel().trim());
        }
        if (StringUtils.hasText(dto.getApiKey())) {
            upsertSettingValue(SystemSettingKeys.AI_API_KEY, dto.getApiKey().trim());
        }

        dashboardRefreshService.refreshForUsers(List.of(), List.of("ai"));
        return getAiConfig();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> getSettingsByKeys(Collection<String> keys) {
        return selectSettingsMap(keys);
    }

    @Override
    @Transactional(readOnly = true)
    public Result reloadRuntimeSettings() {
        contentModerationService.reloadBadWords();
        return getSettings();
    }

    @Override
    @Transactional
    public Result updateSetting(Integer id, UpdateSystemSettingDTO dto) {
        SystemSetting setting = systemSettingMapper.selectById(id);
        if (setting == null) {
            throw AppException.notFound("设置不存在");
        }

        setting.setSettingValue(dto.getSettingValue());
        setting.setUpdatedAt(new Date());
        systemSettingMapper.updateById(setting);

        if (ContentModerationService.BAD_WORDS_SETTING_KEY.equals(setting.getSettingKey())) {
            contentModerationService.reloadBadWords();
        }

        SystemSettingDTO resultDTO = new SystemSettingDTO();
        BeanUtil.copyProperties(setting, resultDTO);
        return Result.ok(resultDTO);
    }

    private Map<String, String> loadEffectiveAiSettings() {
        return selectSettingsMap(List.of(
                SystemSettingKeys.AI_ENABLED,
                SystemSettingKeys.AI_API_URL,
                SystemSettingKeys.AI_MODEL,
                SystemSettingKeys.AI_API_KEY));
    }

    private AdminAIConfigVO buildAdminAIConfigVO(Map<String, String> settings) {
        AdminAIConfigVO vo = new AdminAIConfigVO();
        boolean enabled = settings.containsKey(SystemSettingKeys.AI_ENABLED)
                ? Boolean.parseBoolean(settings.get(SystemSettingKeys.AI_ENABLED))
                : aiProperties.isEnabled();
        String apiUrl = firstNonBlank(settings.get(SystemSettingKeys.AI_API_URL), aiProperties.getApiUrl());
        String model = firstNonBlank(settings.get(SystemSettingKeys.AI_MODEL), aiProperties.getModel());
        String apiKey = firstNonBlank(settings.get(SystemSettingKeys.AI_API_KEY), aiProperties.getApiKey());

        vo.setEnabled(enabled);
        vo.setApiUrl(apiUrl);
        vo.setModel(model);
        boolean hasApiKey = StringUtils.hasText(apiKey);
        vo.setHasApiKey(hasApiKey);
        vo.setApiKeyMasked(hasApiKey ? maskApiKey(apiKey) : "");
        return vo;
    }

    private Map<String, String> selectSettingsMap(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return new LinkedHashMap<>();
        }

        return systemSettingMapper.selectList(new LambdaQueryWrapper<SystemSetting>()
                        .in(SystemSetting::getSettingKey, keys))
                .stream()
                .collect(Collectors.toMap(
                        SystemSetting::getSettingKey,
                        SystemSetting::getSettingValue,
                        (left, right) -> right,
                        LinkedHashMap::new));
    }

    private void upsertSettingValue(String key, String value) {
        Date now = new Date();
        QueryWrapper<SystemSetting> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("setting_key", key);
        SystemSetting setting = systemSettingMapper.selectOne(queryWrapper);
        if (setting == null) {
            setting = new SystemSetting();
            setting.setSettingKey(key);
            setting.setCreatedAt(now);
        }
        setting.setSettingValue(value);
        setting.setUpdatedAt(now);

        if (setting.getId() == null) {
            systemSettingMapper.insert(setting);
        } else {
            systemSettingMapper.updateById(setting);
        }
    }

    private String maskApiKey(String apiKey) {
        if (!StringUtils.hasText(apiKey)) {
            return "";
        }

        String trimmed = apiKey.trim();
        if (trimmed.length() <= 8) {
            return trimmed.substring(0, Math.min(2, trimmed.length())) + "****";
        }
        return trimmed.substring(0, 4) + "****" + trimmed.substring(trimmed.length() - 4);
    }

    private String firstNonBlank(String primary, String fallback) {
        if (StringUtils.hasText(primary)) {
            return primary.trim();
        }
        return StringUtils.hasText(fallback) ? fallback.trim() : "";
    }
}
