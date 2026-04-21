package com.example.rural_education_platform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.rural_education_platform.dto.ConversationSummaryDTO;
import com.example.rural_education_platform.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {

    List<ConversationSummaryDTO> selectConversationSummaries(@Param("userId") Integer userId);

    List<ConversationSummaryDTO> selectAdminConversationSummaries();

    int markMessagesRead(@Param("receiverId") Integer receiverId,
                         @Param("senderId") Integer senderId);
}
