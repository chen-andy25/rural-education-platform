package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.assembler.SystemSettingAssembler;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.SystemSettingDTO;
import com.example.rural_education_platform.dto.UpdateSystemSettingDTO;
import com.example.rural_education_platform.entity.SystemSetting;
import com.example.rural_education_platform.exception.AppException;
import com.example.rural_education_platform.mapper.SystemSettingMapper;
import com.example.rural_education_platform.service.ContentModerationService;
import com.example.rural_education_platform.service.SystemSettingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SystemSettingServiceImpl extends ServiceImpl<SystemSettingMapper, SystemSetting> implements SystemSettingService {

    @Autowired
    private SystemSettingMapper systemSettingMapper;

    @Autowired
    private SystemSettingAssembler systemSettingAssembler;

    @Autowired
    private ContentModerationService contentModerationService;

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

        Date now = new Date();
        boolean reloadModeration = false;
        for (Map.Entry<String, Object> entry : settings.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isBlank()) {
                continue;
            }

            QueryWrapper<SystemSetting> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("setting_key", key);
            SystemSetting setting = systemSettingMapper.selectOne(queryWrapper);
            if (setting == null) {
                setting = new SystemSetting();
                setting.setSettingKey(key);
                setting.setCreatedAt(now);
            }
            setting.setSettingValue(entry.getValue() == null ? null : String.valueOf(entry.getValue()));
            setting.setUpdatedAt(now);

            if (setting.getId() == null) {
                systemSettingMapper.insert(setting);
            } else {
                systemSettingMapper.updateById(setting);
            }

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
}
