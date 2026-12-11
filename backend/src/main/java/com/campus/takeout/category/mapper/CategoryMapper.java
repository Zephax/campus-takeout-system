package com.campus.takeout.category.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.category.entity.Category;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜品分类 Mapper。
 */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
}
