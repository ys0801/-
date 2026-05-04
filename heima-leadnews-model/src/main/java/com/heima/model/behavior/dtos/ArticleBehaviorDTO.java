package com.heima.model.behavior.dtos;


import com.alibaba.fastjson.serializer.ToStringSerializer;
import com.heima.model.common.annotation.IdEncrypt;
import com.sun.istack.internal.NotNull;
import lombok.Data;

@Data
public class ArticleBehaviorDTO {
    // 设备ID

    Integer equipmentId;
    // 文章ID
    @IdEncrypt
    Long articleId;
    // 作者ID
    Integer authorId;
    // 作者对应的apuserid
    Integer authorApUserId;
}