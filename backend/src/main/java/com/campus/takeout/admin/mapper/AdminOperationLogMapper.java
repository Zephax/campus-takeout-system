package com.campus.takeout.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.admin.entity.AdminOperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 管理端操作日志 Mapper。常规增删改查由 BaseMapper 提供。
 */
@Mapper
public interface AdminOperationLogMapper extends BaseMapper<AdminOperationLog> {
}