package com.asc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("exchange_order")
public class ExchangeOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long studentId;
    private Long prizeId;
    private Integer points;
    private Long pickupId;
    private Integer status;
    private String remark;
    private LocalDateTime handledAt;
    private LocalDateTime createTime;
}
