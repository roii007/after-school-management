package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("bind_log")
public class BindLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Long userId;
    private String studentNo;
    private String guardian;
    private String phone;
    private String openid;
    private String status;
    private LocalDateTime createTime;
}
