package com.campus.takeout.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表 Mapper。常规增删改查由 BaseMapper 提供，复杂查询再在 UserMapper.xml 中补。
 */
@Mapper
public interface UserMapper extends BaseMapper<SysUser> {
}
