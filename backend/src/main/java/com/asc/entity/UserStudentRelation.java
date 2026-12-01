package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_student_relation")
public class UserStudentRelation {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long studentId;
    private String relation;
    private Integer isDefault;
    private LocalDateTime createTime;
}
