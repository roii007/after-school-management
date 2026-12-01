package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@TableName("sys_permission")
public class SysPermission {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parentId;
    private String permName;
    private String permCode;
    private Integer permType;
    private String path;
    private String icon;
    private Integer sort;
    private LocalDateTime createTime;

    /** 前端权限树用，非数据库字段 */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private List<SysPermission> children = new ArrayList<>();
}
