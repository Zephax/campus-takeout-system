package com.campus.takeout.cart.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.cart.dto.AddCartItemRequest;
import com.campus.takeout.cart.dto.CartItemView;
import com.campus.takeout.cart.dto.CartView;
import com.campus.takeout.cart.dto.UpdateCartItemRequest;
import com.campus.takeout.cart.entity.Cart;
import com.campus.takeout.cart.entity.CartItem;
import com.campus.takeout.cart.mapper.CartItemMapper;
import com.campus.takeout.cart.mapper.CartMapper;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.product.entity.Product;
import com.campus.takeout.product.mapper.ProductMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.shop.service.ShopAccessService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 购物车业务。用户身份一律由 Controller 从 JWT 取，不信任请求体中的 userId。
 * <p>
 * 价格、库存、上下架状态只用于展示与提前提示，下单时会重新校验并以数据库为准。
 */
@Service
public class CartService {

    private final CartMapper cartMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final ShopMapper shopMapper;
    private final ShopAccessService shopAccessService;

    public CartService(CartMapper cartMapper, CartItemMapper cartItemMapper,
                       ProductMapper productMapper, ShopMapper shopMapper,
                       ShopAccessService shopAccessService) {
        this.cartMapper = cartMapper;
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
        this.shopMapper = shopMapper;
        this.shopAccessService = shopAccessService;
    }

    /**
     * 查询当前用户的全部购物车（按店铺分组，新的在前）。
     */
    public List<CartView> list(Long userId) {
        List<Cart> carts = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .orderByDesc(Cart::getId));
        List<CartView> views = new ArrayList<>(carts.size());
        for (Cart cart : carts) {
            views.add(toView(cart));
        }
        return views;
    }

    /**
     * 添加商品：购物车按 (userId, shopId) 懒创建，同一菜品重复添加则累加数量。
     */
    @Transactional(rollbackFor = Exception.class)
    public CartView addItem(Long userId, AddCartItemRequest request) {
        Product product = productMapper.selectById(request.getProductId());
        if (product == null
                || !Integer.valueOf(Product.STATUS_ON_SHELF).equals(product.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "菜品不存在或已下架");
        }
        // 加购时同步校验店铺当前允许接单，避免打烊/强制关闭店铺继续接新购物车
        Shop shop = shopMapper.selectById(product.getShopId());
        shopAccessService.requireOrderable(shop);

        Cart cart = getOrCreateCart(userId, product.getShopId());
        CartItem item = cartItemMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getCartId, cart.getId())
                .eq(CartItem::getProductId, product.getId()));

        int quantity = request.getQuantity() + (item == null ? 0 : item.getQuantity());
        checkQuantity(product, quantity);

        if (item == null) {
            item = new CartItem();
            item.setCartId(cart.getId());
            item.setProductId(product.getId());
            item.setQuantity(quantity);
            cartItemMapper.insert(item);
        } else {
            item.setQuantity(quantity);
            cartItemMapper.updateById(item);
        }
        return toView(cart);
    }

    /**
     * 修改数量（最终数量）。校验明细归属，防止越权改他人购物车。
     */
    public CartView updateItem(Long userId, Long itemId, UpdateCartItemRequest request) {
        CartItem item = requireOwnedItem(userId, itemId);
        Product product = productMapper.selectById(item.getProductId());
        if (product == null
                || !Integer.valueOf(Product.STATUS_ON_SHELF).equals(product.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "菜品已下架，请删除后重新选择");
        }
        checkQuantity(product, request.getQuantity());

        item.setQuantity(request.getQuantity());
        cartItemMapper.updateById(item);
        return toView(cartMapper.selectById(item.getCartId()));
    }

    /**
     * 删除购物车商品。购物车本身保留，为空时下次下单会提示购物车为空。
     */
    public CartView deleteItem(Long userId, Long itemId) {
        CartItem item = requireOwnedItem(userId, itemId);
        cartItemMapper.deleteById(item.getId());
        return toView(cartMapper.selectById(item.getCartId()));
    }

    private CartItem requireOwnedItem(Long userId, Long itemId) {
        CartItem item = cartItemMapper.selectById(itemId);
        if (item == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        Cart cart = cartMapper.selectById(item.getCartId());
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权操作该购物车商品");
        }
        return item;
    }

    /**
     * 按 (userId, shopId) 取购物车，不存在则创建。
     * 并发首次添加时依赖 uk_user_shop 兜底：插入冲突说明别的请求已建好，直接复用。
     */
    private Cart getOrCreateCart(Long userId, Long shopId) {
        Cart cart = findCart(userId, shopId);
        if (cart != null) {
            return cart;
        }
        Cart created = new Cart();
        created.setUserId(userId);
        created.setShopId(shopId);
        try {
            cartMapper.insert(created);
            return created;
        } catch (DuplicateKeyException e) {
            Cart existing = findCart(userId, shopId);
            if (existing == null) {
                throw e;
            }
            return existing;
        }
    }

    private Cart findCart(Long userId, Long shopId) {
        return cartMapper.selectOne(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getShopId, shopId));
    }

    private void checkQuantity(Product product, int quantity) {
        if (product.getStock() == null || product.getStock() < quantity) {
            int stock = product.getStock() == null ? 0 : product.getStock();
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    product.getName() + " 库存不足，当前仅剩 " + stock + " 份");
        }
    }

    /** 组装购物车视图：明细 + 菜品实时价格/库存/状态 + 小计合计 */
    private CartView toView(Cart cart) {
        Shop shop = shopMapper.selectById(cart.getShopId());
        List<CartItem> items = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getCartId, cart.getId())
                .orderByAsc(CartItem::getId));

        Map<Long, Product> productMap = new HashMap<>();
        if (!items.isEmpty()) {
            List<Long> productIds = items.stream().map(CartItem::getProductId).distinct().toList();
            for (Product product : productMapper.selectBatchIds(productIds)) {
                productMap.put(product.getId(), product);
            }
        }

        List<CartItemView> itemViews = new ArrayList<>(items.size());
        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalQuantity = 0;
        for (CartItem item : items) {
            Product product = productMap.get(item.getProductId());
            // 菜品被物理删除时跳过该明细，避免返回半截数据
            if (product == null) {
                continue;
            }
            CartItemView itemView = CartItemView.from(item, product);
            itemViews.add(itemView);
            totalAmount = totalAmount.add(itemView.getSubtotal());
            totalQuantity += item.getQuantity();
        }

        CartView view = new CartView();
        view.setCartId(cart.getId());
        view.setShopId(cart.getShopId());
        view.setItems(itemViews);
        view.setTotalQuantity(totalQuantity);
        view.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        if (shop != null) {
            view.setShopName(shop.getShopName());
            view.setBusinessStatus(shop.getBusinessStatus());
            view.setDeliveryEnabled(shop.getDeliveryEnabled());
            view.setPickupEnabled(shop.getPickupEnabled());
            view.setDeliveryFee(shop.getDeliveryFee());
        }
        return view;
    }
}
