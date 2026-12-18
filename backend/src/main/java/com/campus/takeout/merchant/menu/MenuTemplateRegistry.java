package com.campus.takeout.merchant.menu;

import com.campus.takeout.merchant.dto.ShopTypeOption;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 菜单模板注册表。
 * <p>
 * 提供三件事：按 code 解析店铺类型、枚举全部可用类型（供前端下拉）、
 * 依据已有菜名反查店铺类型（shopType 不落库，读取店铺时用它回填视图）。
 * </p>
 */
@Component
public class MenuTemplateRegistry {

    /**
     * 按店铺类型编码解析模板；编码为空或未知时返回 null（不抛异常）。
     */
    public MenuTemplate resolve(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String upper = code.trim().toUpperCase();
        for (MenuTemplate template : MenuTemplate.values()) {
            if (template.getCode().equals(upper)) {
                return template;
            }
        }
        return null;
    }

    /**
     * 全部可用店铺类型，供前端下拉选择。
     */
    public List<ShopTypeOption> options() {
        List<ShopTypeOption> options = new ArrayList<>();
        for (MenuTemplate template : MenuTemplate.values()) {
            options.add(new ShopTypeOption(template.getCode(), template.getName(), template.getDescription()));
        }
        return options;
    }

    /**
     * 依据已有菜名反查店铺类型：各模板的菜名清单互不重复，故取命中数最多的模板；
     * 没有任何命中时返回 null，表示无法识别类型。
     */
    public MenuTemplate matchByProducts(Collection<String> productNames) {
        Set<String> names = new HashSet<>();
        if (productNames != null) {
            for (String name : productNames) {
                if (name != null && !name.isBlank()) {
                    names.add(name.trim());
                }
            }
        }

        MenuTemplate best = null;
        int bestHits = 0;
        for (MenuTemplate template : MenuTemplate.values()) {
            int hits = 0;
            for (MenuTemplate.MenuCategory category : template.getCategories()) {
                for (MenuTemplate.MenuProduct product : category.products()) {
                    if (names.contains(product.name())) {
                        hits++;
                    }
                }
            }
            if (hits > bestHits) {
                best = template;
                bestHits = hits;
            }
        }
        return bestHits == 0 ? null : best;
    }
}