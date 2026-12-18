package com.campus.takeout.ai.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * AI 推荐的评分聚合查询：只读 review 表按菜品聚合，不建立整套评价模块。
 * product_id 为空（订单级评价）的行不参与聚合。
 */
@Mapper
public interface AiReviewMapper {

    /** 按候选菜品聚合平均分与评价数：只查本次候选集，避免每请求全表聚合 */
    @Select("<script>"
            + "SELECT product_id AS productId, ROUND(AVG(rating), 1) AS avgRating, COUNT(*) AS reviewCount "
            + "FROM review WHERE product_id IS NOT NULL AND product_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "GROUP BY product_id"
            + "</script>")
    List<RatingRow> selectProductRatingsByIds(@Param("ids") List<Long> ids);

    /** 聚合结果行 */
    record RatingRow(Long productId, Double avgRating, Long reviewCount) {
    }
}
