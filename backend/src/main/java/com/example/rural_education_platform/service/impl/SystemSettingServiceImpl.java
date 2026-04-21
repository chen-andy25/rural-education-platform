package com.example.rural_education_platform.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.SystemSettingDTO;
import com.example.rural_education_platform.dto.UpdateSystemSettingDTO;
import com.example.rural_education_platform.assembler.SystemSettingAssembler;
import com.example.rural_education_platform.entity.SystemSetting;
import com.example.rural_education_platform.mapper.SystemSettingMapper;
import com.example.rural_education_platform.service.SystemSettingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class SystemSettingServiceImpl extends ServiceImpl<SystemSettingMapper, SystemSetting> implements SystemSettingService {
    @Autowired
    private SystemSettingMapper systemSettingMapper;

    @Autowired
    private SystemSettingAssembler systemSettingAssembler;

    @Override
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
        }

        return getSettings();
    }

    @Override
    @Transactional
    public Result updateSetting(Integer id, UpdateSystemSettingDTO dto) {
        SystemSetting setting = systemSettingMapper.selectById(id);
        if (setting == null) {
            return Result.fail("设置不存在");
        }

        setting.setSettingValue(dto.getSettingValue());
        setting.setUpdatedAt(new Date());
        systemSettingMapper.updateById(setting);

        SystemSettingDTO resultDTO = new SystemSettingDTO();
        BeanUtil.copyProperties(setting, resultDTO);
        return Result.ok(resultDTO);
    }
}
