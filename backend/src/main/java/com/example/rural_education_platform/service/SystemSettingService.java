package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.dto.AdminAIConfigUpdateDTO;
import com.example.rural_education_platform.dto.Result;
import com.example.rural_education_platform.dto.UpdateSystemSettingDTO;
import com.example.rural_education_platform.entity.SystemSetting;

import java.util.Collection;
import java.util.Map;

public interface SystemSettingService extends IService<SystemSetting> {
    /**
     * 获取系统设置
     * 
     * @return 系统设置
     */
    Result getSettings();

    /**
     * 批量更新系统设置
     *
     * @param settings 键值对配置
     * @return 更新后的系统设置
     */
    Result updateSettings(Map<String, Object> settings);

    Result getAiConfig();

    Result updateAiConfig(AdminAIConfigUpdateDTO dto);

    Map<String, String> getSettingsByKeys(Collection<String> keys);

    /**
     * 运行时重新加载动态配置
     *
     * @return 当前系统设置
     */
    Result reloadRuntimeSettings();

    /**
     * 更新系统设置
     * 
     * @param id  设置ID
     * @param dto 更新设置的DTO
     * @return 更新结果
     */
    Result updateSetting(Integer id, UpdateSystemSettingDTO dto);
}
