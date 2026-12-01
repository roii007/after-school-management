package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("school_class")
public class SchoolClass {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long schoolId;
    private String grade;
    private String className;
    private Long headTeacherId;
    private String room;
    private Integer studentCount;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
