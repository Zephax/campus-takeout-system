package com.campus.takeout.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.order.entity.Review;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单评价 Mapper。AI 推荐评分聚合查询见 ai 模块的 AiReviewMapper。
 */
@Mapper
public interface ReviewMapper extends BaseMapper<Review> {
}
