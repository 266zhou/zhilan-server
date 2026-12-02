package com.zhilan.zhilanserver.entity;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("shop_booking")
public class ShopBooking implements Serializable {

    public static final int STATUS_PENDING = 1;    // 待确认
    public static final int STATUS_CONFIRMED = 2;  // 已确认
    public static final int STATUS_CANCELED = 3;   // 已取消
    public static final int STATUS_DONE = 4;       // 已完成

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long shopId;

    private Long userId;

    private LocalDateTime bookingTime;

    private Integer people;

    private String remark;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
