package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("student")
public class Student {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;
    private String studentName;
    private String gender;
    private Long classId;
    private Long schoolId;
    private String guardian;
    private String guardianPhone;
    private Integer bindStatus;
    private Integer points;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
