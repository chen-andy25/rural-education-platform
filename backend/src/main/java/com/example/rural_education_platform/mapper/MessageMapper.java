package com.example.rural_education_platform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.rural_education_platform.DTO.MessageDTO;
import com.example.rural_education_platform.entity.Message;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {
    List<MessageDTO> getMessage(String role,String keyword);

    List<MessageDTO> getUserMessages(Integer userId);
}
