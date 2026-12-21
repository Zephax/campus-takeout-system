package com.campus.takeout.favorite.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.favorite.dto.FavoriteIdsView;
import com.campus.takeout.favorite.dto.FavoriteItemView;
import com.campus.takeout.favorite.dto.FavoriteToggleRequest;
import com.campus.takeout.favorite.dto.FavoriteToggleResult;
import com.campus.takeout.favorite.entity.Favorite;
import com.campus.takeout.favorite.mapper.FavoriteMapper;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 收藏业务：切换收藏、收藏列表、收藏 id 集合。
 * 用户身份由 Controller 从 JWT 取，不信任请求体中的 userId。
 */
@Service
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final ShopMapper shopMapper;
    private final ProductMapper productMapper;
    private final ShopAccessService shopAccessService;

    public FavoriteService(FavoriteMapper favoriteMapper, ShopMapper shopMapper,
                           ProductMapper productMapper, ShopAccessService shopAccessService) {
        this.favoriteMapper = favoriteMapper;
        this.shopMapper = shopMapper;
        this.productMapper = productMapper;
        this.shopAccessService = shopAccessService;
    }

    /**
     * 查询当前用户全部收藏（新的在前）。目标已被物理删除时跳过，避免返回半截数据。
     */
    public List<FavoriteItemView> list(Long userId) {
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .orderByDesc(Favorite::getId));
        if (favorites.isEmpty()) {
            return List.of();
        }

        List<Long> shopIds = favorites.stream()
                .filter(f -> Favorite.TARGET_SHOP.equals(f.getTargetType()))
                .map(Favorite::getTargetId).distinct().toList();
        List<Long> productIds = favorites.stream()
                .filter(f -> Favorite.TARGET_PRODUCT.equals(f.getTargetType()))
                .map(Favorite::getTargetId).distinct().toList();

        Map<Long, Shop> shopMap = new HashMap<>();
        if (!shopIds.isEmpty()) {
            for (Shop shop : shopMapper.selectBatchIds(shopIds)) {
                shopMap.put(shop.getId(), shop);
            }
        }
        Map<Long, Product> productMap = new HashMap<>();
        if (!productIds.isEmpty()) {
            for (Product product : productMapper.selectBatchIds(productIds)) {
                productMap.put(product.getId(), product);
            }
        }

        List<FavoriteItemView> views = new ArrayList<>();
        for (Favorite favorite : favorites) {
            FavoriteItemView view = new FavoriteItemView();
            view.setId(favorite.getId());
            view.setTargetType(favorite.getTargetType());
            view.setTargetId(favorite.getTargetId());
            view.setCreateTime(favorite.getCreateTime());
            if (Favorite.TARGET_SHOP.equals(favorite.getTargetType())) {
                Shop shop = shopMap.get(favorite.getTargetId());
                if (shop == null) {
                    continue;
                }
                view.setShop(shop);
            } else if (Favorite.TARGET_PRODUCT.equals(favorite.getTargetType())) {
                Product product = productMap.get(favorite.getTargetId());
                if (product == null) {
                    continue;
                }
                view.setProduct(product);
                Shop shop = product.getShopId() == null ? null : shopMap.get(product.getShopId());
                view.setProductShopName(shop == null ? null : shop.getShopName());
            }
            views.add(view);
        }
        return views;
    }

    /**
     * 当前用户已收藏的店铺/菜品 id 集合，供首页、店铺详情批量标记收藏状态。
     */
    public FavoriteIdsView ids(Long userId) {
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId));
        FavoriteIdsView view = new FavoriteIdsView();
        for (Favorite favorite : favorites) {
            if (Favorite.TARGET_SHOP.equals(favorite.getTargetType())) {
                view.getShopIds().add(favorite.getTargetId());
            } else if (Favorite.TARGET_PRODUCT.equals(favorite.getTargetType())) {
                view.getProductIds().add(favorite.getTargetId());
            }
        }
        return view;
    }

    /**
     * 切换收藏状态：已收藏则取消，未收藏则校验目标后收藏。
     * 并发重复收藏依赖 uk_user_target 兜底。
     */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteToggleResult toggle(Long userId, FavoriteToggleRequest request) {
        String targetType = normalizeType(request.getTargetType());
        Long targetId = request.getTargetId();

        Favorite existing = findUnique(userId, targetType, targetId);
        if (existing != null) {
            favoriteMapper.deleteById(existing.getId());
            return new FavoriteToggleResult(false);
        }

        validateTarget(targetType, targetId);

        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setTargetType(targetType);
        favorite.setTargetId(targetId);
        try {
            favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException e) {
            return new FavoriteToggleResult(true);
        }
        return new FavoriteToggleResult(true);
    }

    private Favorite findUnique(Long userId, String targetType, Long targetId) {
        return favoriteMapper.selectOne(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getTargetType, targetType)
                .eq(Favorite::getTargetId, targetId));
    }

    private String normalizeType(String raw) {
        String type = raw == null ? "" : raw.trim().toUpperCase();
        if (!Favorite.TARGET_SHOP.equals(type) && !Favorite.TARGET_PRODUCT.equals(type)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "收藏类型不正确");
        }
        return type;
    }

    private void validateTarget(String targetType, Long targetId) {
        if (Favorite.TARGET_SHOP.equals(targetType)) {
            Shop shop = shopMapper.selectById(targetId);
            shopAccessService.requireStudentVisible(shop);
            return;
        }
        Product product = productMapper.selectById(targetId);
        if (product == null
                || !Integer.valueOf(Product.STATUS_ON_SHELF).equals(product.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "菜品不存在或已下架");
        }
        Shop shop = product.getShopId() == null ? null : shopMapper.selectById(product.getShopId());
        shopAccessService.requireStudentVisible(shop);
    }
}