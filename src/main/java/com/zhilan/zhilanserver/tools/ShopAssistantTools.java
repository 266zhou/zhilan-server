package com.zhilan.zhilanserver.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhilan.zhilanserver.entity.SeckillVoucher;
import com.zhilan.zhilanserver.entity.Shop;
import com.zhilan.zhilanserver.service.SeckillVoucherService;
import com.zhilan.zhilanserver.service.ShopBookingService;
import com.zhilan.zhilanserver.service.ShopService;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;


/**
 * 智能客服可调用的工具（Function Calling）
 *
 * ⚠️ 这里的每个 @Tool 方法，就是"开放给 AI 的能力白名单"
 *    —— 没标 @Tool 的方法，模型完全看不到、也调不到
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShopAssistantTools {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ShopService shopService;
    private final SeckillVoucherService seckillVoucherService;
    private final ShopBookingService shopBookingService;


    // ============================================================
    // 工具 1：查询商家
    // ============================================================
    @Tool("根据关键词或分类查询商家信息。返回商家的名称、分类、地址、电话、营业时间、评分、人均消费。")
    public String queryShop(
            @P("搜索关键词，比如'火锅'、'咖啡'、'足道'，也可以是空字符串表示查全部") String keyword) {

        log.info("[工具调用] queryShop keyword={}", keyword);

        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<Shop>()
                .eq(Shop::getStatus, 1)
                .and(keyword != null && !keyword.isBlank(),
                w -> w.like(Shop::getName, keyword)
                        .or().like(Shop::getType, keyword)
                        .or().like(Shop::getAddress, keyword))
                .last("LIMIT 5");

        List<Shop> shops = shopService.list(wrapper);

        if (shops.isEmpty()) {
            return "没有找到相关商家。可以建议用户换个关键词试试。";
        }

        StringBuilder sb = new StringBuilder("查询到 ").append(shops.size()).append(" 家商家： \n");
        for (Shop s : shops) {
            sb.append("- 商家id=").append(s.getId())
                    .append(", 名称：").append(s.getName())
                    .append(", 分类：").append(s.getType())
                    .append(", 地址：").append(s.getCity()).append(s.getAddress())
                    .append(", 营业时间：").append(s.getBusinessHours())
                    .append(", 评分：").append(s.getScore())
                    .append(", 人均：").append(s.getAvgPrice()).append("元")
                    .append("\n");
        }
        return sb.toString();
    }

    // ============================================================
    // 工具 2：查询券库存
    // ============================================================
    @Tool("根据券的 id 查询该秒杀券的标题、价格和当前剩余库存。用户问'还有券吗''库存多少'时使用。")
    public String queryVoucherStock(@P("秒杀券的 id，是数字") Long voucherId) {

        log.info("[工具调用] queryVoucherStock voucherId={}", voucherId);

        SeckillVoucher voucher = seckillVoucherService.getById(voucherId);
        if (voucher == null) {
            return "没有找到 id=" + voucherId + " 的券。可以让用户先问有哪些商家，再确认券的信息。";
        }

        return String.format("券信息：标题=%s，商家id=%d，支付金额=%.2f元，抵扣金额=%.2f元，剩余库存=%d张。",
                voucher.getTitle(),
                voucher.getShopId(),
                voucher.getPayValue() / 100.0,
                voucher.getActualValue() / 100.0,
                voucher.getStock());
    }

    // ============================================================
    // 工具 3：预约到店
    // ============================================================
    @Tool("帮用户预约到店。需要商家id、预约时间、人数。预约时间格式必须是 yyyy-MM-dd HH:mm，比如 2026-12-01 19:00。")
    public String bookShop(
            @P("商家 id，是数字") Long shopId,
            @P("预约到店时间，格式 yyyy-MM-dd HH:mm") String bookingTime,
            @P("预约人数，整数") Integer people) {

        log.info("[工具调用] bookShop shopId={} time={} people={}", shopId, bookingTime, people);

        // ① 校验商家存在
        Shop shop = shopService.getById(shopId);
        if (shop == null) {
            return "商家 id=" + shopId + " 不存在，预约失败。请先帮用户确认商家。";
        }

        // ② 校验时间格式
        LocalDateTime time;
        try {
            time = LocalDateTime.parse(bookingTime, TIME_FMT);
        } catch (Exception e) {
            return "预约时间格式不对（收到：" + bookingTime
                    + "），请用 yyyy-MM-dd HH:mm 格式，例如 2026-12-01 19:00。";
        }

        // ③ 校验时间不能是过去
        if (time.isBefore(LocalDateTime.now())) {
            return "预约时间不能早于当前时间，请让用户提供一个未来的时间。";
        }

        // ④ 取当前用户（从请求头，和限流切面同样的方式）
        Long userId = getCurrentUserId();
        if (userId == null) {
            return "用户未登录，无法预约。请提示用户先登录。";
        }

        // ⑤ 创建预约
        Long bookingId = shopBookingService.createBooking(
                shopId, userId, time, people, "智能客服创建");

        return String.format("预约成功！预约单号=%d，商家=%s（%s），时间=%s，人数=%d，状态=待确认。",
                bookingId, shop.getName(), shop.getAddress(),
                time.format(TIME_FMT), people == null ? 1 : people);

    }

    // ============================================================
    // 辅助：从当前请求取 userId
    // ============================================================
    private Long getCurrentUserId() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return null;
        }
        HttpServletRequest request = attrs.getRequest();
        String userId = request.getHeader("X-User-Id");
        if (userId == null || userId.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(userId);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
