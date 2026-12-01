package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("pickup_location")
public class PickupLocation {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String locationName;
    private String address;
    private String contact;
    private String phone;
    private Integer status;
    private LocalDateTime createTime;
}
