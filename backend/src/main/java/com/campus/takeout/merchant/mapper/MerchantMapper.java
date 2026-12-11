package com.campus.takeout.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.merchant.entity.Merchant;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商家主体 Mapper。常规增删改查由 BaseMapper 提供，复杂查询再在 MerchantMapper.xml 中补。
 */
@Mapper
public interface MerchantMapper extends BaseMapper<Merchant> {
}
