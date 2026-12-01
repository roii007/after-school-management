package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("comment_template")
public class CommentTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String templateName;
    private String level;
    private String courseCategory;
    private String content;
    private Integer useCount;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
