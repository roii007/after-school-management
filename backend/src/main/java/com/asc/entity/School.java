package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("school")
public class School {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String schoolName;
    private String schoolCode;
    private String address;
    private String contact;
    private String phone;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
