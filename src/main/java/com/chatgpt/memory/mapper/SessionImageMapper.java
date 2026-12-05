package com.chatgpt.memory.mapper;

import com.chatgpt.memory.model.entity.SessionImageDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SessionImageMapper {

    int upsert(SessionImageDO record);

    List<SessionImageDO> selectBySessionId(@Param("sessionId") String sessionId);
}
