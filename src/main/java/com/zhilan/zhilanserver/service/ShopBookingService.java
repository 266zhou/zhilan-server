package com.zhilan.zhilanserver.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zhilan.zhilanserver.entity.ShopBooking;

import java.time.LocalDateTime;

public interface ShopBookingService extends IService<ShopBooking> {

    /**
     * 创建预约
     * @return 预约单号
     */
    Long createBooking(Long shopId, Long userId, LocalDateTime bookingTime,
                       Integer people, String remark);
}
