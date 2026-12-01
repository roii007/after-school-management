package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("prize")
public class Prize {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String prizeName;
    private Integer points;
    private Integer stock;
    private Integer sold;
    private String image;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
