package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("point_log")
public class PointLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Integer change;
    private Integer balance;
    private String bizType;
    private String reason;
    private Long refId;
    private String operator;
    private LocalDateTime createTime;
}
