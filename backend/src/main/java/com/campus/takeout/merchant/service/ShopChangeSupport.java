package com.campus.takeout.merchant.service;

import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.merchant.dto.ShopChangeField;
import com.campus.takeout.merchant.dto.ShopProfileSnapshot;
import com.campus.takeout.merchant.dto.ShopProfileUpdateRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 店铺资料快照序列化与字段级差异计算。
 */
@Component
public class ShopChangeSupport {

    private final ObjectMapper objectMapper;

    public ShopChangeSupport(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ShopProfileSnapshot normalize(ShopProfileUpdateRequest request) {
        ShopProfileSnapshot snapshot = new ShopProfileSnapshot();
        snapshot.setShopName(request.getShopName() == null ? "" : request.getShopName().trim());
        snapshot.setDescription(ShopProfileSnapshot.trimOrEmpty(request.getDescription()));
        snapshot.setLogo(ShopProfileSnapshot.trimOrEmpty(request.getLogo()));
        snapshot.setAddress(request.getAddress() == null ? "" : request.getAddress().trim());
        snapshot.setDeliveryFee(ShopProfileSnapshot.normalizeFee(request.getDeliveryFee()));
        snapshot.setDeliveryEnabled(Boolean.TRUE.equals(request.getDeliveryEnabled()));
        snapshot.setPickupEnabled(Boolean.TRUE.equals(request.getPickupEnabled()));
        return snapshot;
    }

    public String toJson(ShopProfileSnapshot snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ResultCode.ERROR.getCode(), "店铺资料序列化失败");
        }
    }

    public ShopProfileSnapshot parse(String json) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, ShopProfileSnapshot.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    public List<ShopChangeField> diff(ShopProfileSnapshot oldSnap, ShopProfileSnapshot newSnap) {
        List<ShopChangeField> fields = new ArrayList<>();
        ShopProfileSnapshot before = oldSnap == null ? new ShopProfileSnapshot() : oldSnap;
        ShopProfileSnapshot after = newSnap == null ? new ShopProfileSnapshot() : newSnap;

        addIfChanged(fields, "shopName", "店铺名称",
                text(before.getShopName()), text(after.getShopName()));
        addIfChanged(fields, "description", "店铺简介",
                text(before.getDescription()), text(after.getDescription()));
        if (!Objects.equals(text(before.getLogo()), text(after.getLogo()))) {
            fields.add(new ShopChangeField("logo", "店铺 Logo",
                    logoText(before.getLogo()), logoText(after.getLogo())));
        }
        addIfChanged(fields, "address", "店铺地址",
                text(before.getAddress()), text(after.getAddress()));
        addIfChanged(fields, "deliveryFee", "配送费",
                feeText(before.getDeliveryFee()), feeText(after.getDeliveryFee()));
        addIfChanged(fields, "deliveryEnabled", "商家配送",
                booleanText(before.getDeliveryEnabled()), booleanText(after.getDeliveryEnabled()));
        addIfChanged(fields, "pickupEnabled", "到店自取",
                booleanText(before.getPickupEnabled()), booleanText(after.getPickupEnabled()));
        return fields;
    }

    private void addIfChanged(List<ShopChangeField> fields, String field, String label, String oldText, String newText) {
        if (!Objects.equals(oldText, newText)) {
            fields.add(new ShopChangeField(field, label, oldText, newText));
        }
    }

    private String text(String value) {
        return value == null ? "" : value;
    }

    private String logoText(String value) {
        return StringUtils.hasText(value) ? "已上传 Logo" : "未设置";
    }

    private String feeText(BigDecimal value) {
        return "¥" + (value == null ? BigDecimal.ZERO : value).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private String booleanText(Boolean value) {
        return Boolean.TRUE.equals(value) ? "支持" : "不支持";
    }
}
