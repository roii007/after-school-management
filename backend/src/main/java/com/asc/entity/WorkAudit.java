package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("work_audit")
public class WorkAudit {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long workId;
    private Long auditorId;
    private Integer result;
    private String remark;
    private String level;
    private LocalDateTime createTime;
}
