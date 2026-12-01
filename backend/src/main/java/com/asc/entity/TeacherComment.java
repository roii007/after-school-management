package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("teacher_comment")
public class TeacherComment {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long workId;
    private Long studentId;
    private Long teacherId;
    private String level;
    private String content;
    private Integer score;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
