package com.chatgpt.memory.mapper;

import com.chatgpt.memory.model.entity.SessionFileDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SessionFileMapper {

    /** 启动附件扫描专用幂等写入：只补充本地字段，不覆盖远程上传结果。 */
    int upsertLocalMetadata(SessionFileDO record);

    /** 远程上传成功后，按来源和本地路径回写远程地址。 */
    int updateRemoteByLocalPath(@Param("sourceType") Integer sourceType,
                                @Param("localFilePath") String localFilePath,
                                @Param("remoteHttpUrl") String remoteHttpUrl,
                                @Param("uploadStatus") Integer uploadStatus);

    int upsert(SessionFileDO record);

    List<SessionFileDO> selectByConversationId(@Param("conversationId") String conversationId);

    /** 查询全部有效附件映射，用于扫描结果与正式表的内存对比。 */
    List<SessionFileDO> selectAllActive();
}
