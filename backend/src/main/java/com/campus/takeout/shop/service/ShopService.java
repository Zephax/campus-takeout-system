package com.campus.takeout.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import org.springframework.stereotype.Service;

/**
 * 店铺业务：分页列表、详情。当前为只读服务，写入能力由商家模块负责。
 */
@Service
public class ShopService {

    /** 单页上限，防止前端传 size=999999 拖垮数据库 */
    private static final long MAX_PAGE_SIZE = 50;

    private final ShopMapper shopMapper;

    public ShopService(ShopMapper shopMapper) {
        this.shopMapper = shopMapper;
    }

    /**
     * 分页查询店铺，按 id 升序（演示数据顺序稳定，便于联调）。
     * 返回 MyBatis-Plus 的 Page，序列化后含 records / total / current / size / pages，前端取 records。
     */
    public Page<Shop> page(long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);

        Page<Shop> pageParam = new Page<>(current, pageSize);
        return shopMapper.selectPage(pageParam,
                new LambdaQueryWrapper<Shop>().orderByAsc(Shop::getId));
    }

    public Shop getById(Long id) {
        Shop shop = shopMapper.selectById(id);
        if (shop == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return shop;
    }
}
