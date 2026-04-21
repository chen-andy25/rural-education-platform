package com.example.rural_education_platform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.rural_education_platform.DTO.Result;
import com.example.rural_education_platform.DTO.SendMessageDTO;
import com.example.rural_education_platform.entity.Message;

public interface MessageService extends IService<Message> {
    /**
     * 获取聊天列表
     * 
     * @param role 角色
     * @param keyword 搜索关键词
     * @return 聊天列表
     */
    Result getChatList(String role,String keyword);

    /**
     * 获取与指定用户的消息记录
     * 
     * @param id 目标用户ID
     * @return 消息记录
     */
    Result getUserMessages(Integer id);

    /**
     * 获取聊天对象列表
     * 
     * @param roles 角色
     * @param keyword 搜索关键词
     * @param limit 限制数量
     * @return 聊天对象列表
     */
    Result getChatTargets(String roles, String keyword, Integer limit);

    /**
     * 发送消息
     * 
     * @param sendMessageDTO 发送消息DTO
     * @return 发送结果
     */
    Result sendMessage(SendMessageDTO sendMessageDTO);

}
