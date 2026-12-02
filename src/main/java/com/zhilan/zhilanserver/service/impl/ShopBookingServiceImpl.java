package com.zhilan.zhilanserver.service.impl;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zhilan.zhilanserver.entity.ShopBooking;
import com.zhilan.zhilanserver.mapper.ShopBookingMapper;
import com.zhilan.zhilanserver.service.ShopBookingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
public class ShopBookingServiceImpl
        extends ServiceImpl<ShopBookingMapper, ShopBooking>
        implements ShopBookingService {


    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createBooking(Long shopId, Long userId, LocalDateTime bookingTime,
                              Integer people, String remark) {
        ShopBooking booking = new ShopBooking();
        booking.setShopId(shopId);
        booking.setUserId(userId);
        booking.setBookingTime(bookingTime);
        booking.setPeople(people == null || people < 1 ? 1 : people);
        booking.setRemark(remark);
        booking.setStatus(ShopBooking.STATUS_PENDING);
        save(booking);

        log.info("[预约] 创建成功 id={} shopId={} userId={} time={} people={}",
                booking.getId(), shopId, userId, bookingTime, booking.getPeople());
        return booking.getId();
    }
}
