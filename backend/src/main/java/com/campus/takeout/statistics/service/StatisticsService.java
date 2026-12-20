package com.campus.takeout.statistics.service;

import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.shop.service.ShopAccessService;
import com.campus.takeout.statistics.dto.HotProduct;
import com.campus.takeout.statistics.dto.MerchantOverview;
import com.campus.takeout.statistics.dto.SalesPoint;
import com.campus.takeout.statistics.mapper.StatisticsMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 经营统计：商家身份取自 JWT userId，SQL 内按 merchant → shop 过滤，不信任前端传 shopId。
 */
@Service
public class StatisticsService {

    private static final BigDecimal ZERO_AMOUNT = new BigDecimal("0.00");
    private static final int DEFAULT_DAYS = 7;
    private static final int MAX_DAYS = 30;
    private static final int DEFAULT_LIMIT = 5;
    private static final int MAX_LIMIT = 20;
    private static final DateTimeFormatter AXIS_DATE = DateTimeFormatter.ofPattern("MM-dd");

    private final StatisticsMapper statisticsMapper;
    private final ShopAccessService shopAccessService;

    public StatisticsService(StatisticsMapper statisticsMapper, ShopAccessService shopAccessService) {
        this.statisticsMapper = statisticsMapper;
        this.shopAccessService = shopAccessService;
    }

    public MerchantOverview overview(Long userId) {
        requireMerchant(userId);
        MerchantOverview overview = statisticsMapper.selectOverview(userId);
        if (overview == null) {
            overview = new MerchantOverview();
        }
        String hotProductName = statisticsMapper.selectHotProductName(userId);
        overview.setHotProductName(StringUtils.hasText(hotProductName) ? hotProductName : "--");
        return overview;
    }

    /**
     * 近 N 天销售趋势。SQL 只返回有订单的日期，这里补齐连续日期，
     * 图表 X 轴才不会因缺天而错位。
     */
    public List<SalesPoint> sales(Long userId, Integer days) {
        requireMerchant(userId);
        int size = days == null ? DEFAULT_DAYS : Math.max(1, Math.min(days, MAX_DAYS));
        LocalDate start = LocalDate.now().minusDays(size - 1L);

        Map<String, SalesPoint> byDate = new HashMap<>();
        for (SalesPoint point : statisticsMapper.selectSales(userId, start)) {
            byDate.put(point.getDate(), point);
        }

        List<SalesPoint> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            LocalDate date = start.plusDays(i);
            SalesPoint point = byDate.get(date.toString());
            if (point == null) {
                point = new SalesPoint();
                point.setDate(date.format(AXIS_DATE));
                point.setSalesAmount(ZERO_AMOUNT);
                point.setOrderCount(0L);
            } else {
                point.setDate(date.format(AXIS_DATE));
            }
            result.add(point);
        }
        return result;
    }

    public List<HotProduct> products(Long userId, Integer limit) {
        requireMerchant(userId);
        int size = limit == null ? DEFAULT_LIMIT : Math.max(1, Math.min(limit, MAX_LIMIT));
        return statisticsMapper.selectHotProducts(userId, size);
    }

    private void requireMerchant(Long userId) {
        if (statisticsMapper.countMerchantByUser(userId) <= 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅商家账号可查看经营统计");
        }
        shopAccessService.requireApprovedMerchant(userId);
    }
}
