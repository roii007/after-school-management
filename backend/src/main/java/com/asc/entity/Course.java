package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("course")
public class Course {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String courseCode;
    private String courseName;
    private String category;
    private Long teacherId;
    private Integer totalLesson;
    private String term;
    private String cover;
    private String intro;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
