package com.campus.takeout.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 店铺业务：学生端分页列表、详情。商家自行打烊的店铺仍展示并带营业状态，仅隐藏强制关闭/审核或账号异常店铺。
 */
@Service
public class ShopService {

    /** 单页上限，防止前端传 size=999999 拖垮数据库 */
    private static final long MAX_PAGE_SIZE = 50;

    private final ShopMapper shopMapper;
    private final ShopAccessService shopAccessService;

    public ShopService(ShopMapper shopMapper, ShopAccessService shopAccessService) {
        this.shopMapper = shopMapper;
        this.shopAccessService = shopAccessService;
    }

    /**
     * 分页查询学生端可见店铺（商家审核通过、账号启用、未被管理员强制关闭，含商家自行打烊），按 id 升序。
     */
    public Page<Shop> page(long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);

        List<Long> visibleIds = shopAccessService.visibleShopIds();
        if (visibleIds.isEmpty()) {
            return new Page<>(current, pageSize, 0);
        }
        return shopMapper.selectPage(new Page<>(current, pageSize),
                new LambdaQueryWrapper<Shop>()
                        .in(Shop::getId, visibleIds)
                        .orderByAsc(Shop::getId));
    }

    public Shop getById(Long id) {
        Shop shop = shopMapper.selectById(id);
        if (shop == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        shopAccessService.requireStudentVisible(shop);
        return shop;
    }
}
