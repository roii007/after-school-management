package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("work_media")
public class WorkMedia {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long workId;
    private Integer mediaType;
    private String mediaUrl;
    private String thumbUrl;
    private Long fileSize;
    private Integer duration;
    private Integer sort;
    private LocalDateTime createTime;
}
