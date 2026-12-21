package com.campus.takeout.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.admin.entity.AdminOperationLog;
import com.campus.takeout.admin.service.AdminOperationLogService;
import com.campus.takeout.common.BusinessException;
import com.campus.takeout.common.ResultCode;
import com.campus.takeout.report.dto.ReportSubmitRequest;
import com.campus.takeout.report.dto.ShopReportView;
import com.campus.takeout.report.entity.ShopReport;
import com.campus.takeout.report.mapper.ShopReportMapper;
import com.campus.takeout.shop.entity.Shop;
import com.campus.takeout.shop.mapper.ShopMapper;
import com.campus.takeout.user.entity.SysUser;
import com.campus.takeout.user.mapper.UserMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 店铺举报服务：学生提交举报，管理员端审核。
 * <p>
 * 举报图片沿用评价图片的存储方式（JSON 数组 + 压缩后 dataURL，最多 6 张）。
 * 举报成立时可选「强制关闭店铺」，复用 shop 的 admin_control 管控字段。
 */
@Service
public class ShopReportService {

    /** 单页上限，防止前端传 size=999999 拖垮数据库 */
    private static final long MAX_PAGE_SIZE = 50;

    private final ShopReportMapper reportMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;
    private final AdminOperationLogService logService;
    private final ObjectMapper objectMapper;

    public ShopReportService(ShopReportMapper reportMapper, ShopMapper shopMapper, UserMapper userMapper,
                             AdminOperationLogService logService, ObjectMapper objectMapper) {
        this.reportMapper = reportMapper;
        this.shopMapper = shopMapper;
        this.userMapper = userMapper;
        this.logService = logService;
        this.objectMapper = objectMapper;
    }

    /**
     * 学生提交举报。店铺必须存在；图片压缩为 dataURL 后以 JSON 数组存储。
     */
    public ShopReportView submit(Long userId, Long shopId, ReportSubmitRequest request) {
        Shop shop = shopMapper.selectById(shopId);
        if (shop == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        String reason = request.getReason() == null ? "" : request.getReason().trim();
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "请填写举报原因");
        }
        ShopReport report = new ShopReport();
        report.setShopId(shopId);
        report.setReporterId(userId);
        report.setType(request.getType());
        report.setReason(reason);
        report.setImages(serializeImages(request.getImages()));
        report.setStatus(ShopReport.STATUS_PENDING);
        reportMapper.insert(report);
        return toView(report, shop, userMapper.selectById(userId), null);
    }

    /**
     * 学生查询自己的举报记录，按 id 倒序。
     */
    public Page<ShopReportView> myReports(Long userId, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        Page<ShopReport> source = reportMapper.selectPage(new Page<>(current, pageSize),
                new LambdaQueryWrapper<ShopReport>()
                        .eq(ShopReport::getReporterId, userId)
                        .orderByDesc(ShopReport::getId));
        return toViewPage(source);
    }

    /**
     * 管理端分页查询举报，支持按审核状态过滤、按店铺名 / 举报人关键字搜索。
     */
    public Page<ShopReportView> page(String keyword, String status, long page, long size) {
        long current = page < 1 ? 1 : page;
        long pageSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        String kw = keyword == null ? null : keyword.trim();

        LambdaQueryWrapper<ShopReport> wrapper = new LambdaQueryWrapper<ShopReport>()
                .eq(StringUtils.hasText(status), ShopReport::getStatus, status)
                .orderByDesc(ShopReport::getId);

        if (StringUtils.hasText(kw)) {
            Set<Long> shopIds = shopMapper.selectList(new LambdaQueryWrapper<Shop>()
                            .select(Shop::getId)
                            .like(Shop::getShopName, kw))
                    .stream().map(Shop::getId).collect(Collectors.toSet());
            Set<Long> reporterIds = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                            .select(SysUser::getId)
                            .and(w -> w.like(SysUser::getNickname, kw).or().like(SysUser::getUsername, kw)))
                    .stream().map(SysUser::getId).collect(Collectors.toSet());
            if (shopIds.isEmpty() && reporterIds.isEmpty()) {
                return new Page<>(current, pageSize, 0);
            }
            wrapper.and(w -> {
                boolean hasShop = !shopIds.isEmpty();
                boolean hasReporter = !reporterIds.isEmpty();
                if (hasShop) {
                    w.in(ShopReport::getShopId, shopIds);
                }
                if (hasReporter) {
                    if (hasShop) {
                        w.or();
                    }
                    w.in(ShopReport::getReporterId, reporterIds);
                }
            });
        }

        Page<ShopReport> source = reportMapper.selectPage(new Page<>(current, pageSize), wrapper);
        return toViewPage(source);
    }

    /**
     * 管理员审核举报：HANDLED（举报成立）/ DISMISSED（驳回）。
     * 举报成立且勾选「强制关闭店铺」时，同步强制关店并记录原因。
     */
    @Transactional(rollbackFor = Exception.class)
    public ShopReportView audit(Long id, String action, String note, Boolean forceCloseShop, Long operatorId) {
        boolean handled = ShopReport.STATUS_HANDLED.equals(action);
        boolean dismissed = ShopReport.STATUS_DISMISSED.equals(action);
        if (!handled && !dismissed) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "处理结果不合法");
        }
        String handleNote = note == null ? "" : note.trim();
        if (dismissed && !StringUtils.hasText(handleNote)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "驳回举报时必须填写驳回原因");
        }

        ShopReport report = reportMapper.selectById(id);
        if (report == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (!ShopReport.STATUS_PENDING.equals(report.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该举报已处理，请勿重复操作");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = reportMapper.update(null, new LambdaUpdateWrapper<ShopReport>()
                .eq(ShopReport::getId, id)
                .eq(ShopReport::getStatus, ShopReport.STATUS_PENDING)
                .set(ShopReport::getStatus, action)
                .set(ShopReport::getHandlerId, operatorId)
                .set(ShopReport::getHandleNote, handleNote)
                .set(ShopReport::getHandleTime, now));
        if (updated == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该举报已处理，请勿重复操作");
        }

        if (handled && Boolean.TRUE.equals(forceCloseShop)) {
            Shop shop = shopMapper.selectById(report.getShopId());
            if (shop != null && !Shop.ADMIN_CONTROL_FORCE_CLOSED.equals(shop.getAdminControlStatus())) {
                String reason = report.getReason().length() > 100
                        ? report.getReason().substring(0, 100) : report.getReason();
                shopMapper.update(null, new LambdaUpdateWrapper<Shop>()
                        .eq(Shop::getId, shop.getId())
                        .set(Shop::getBusinessStatus, Shop.STATUS_CLOSED)
                        .set(Shop::getAdminControlStatus, Shop.ADMIN_CONTROL_FORCE_CLOSED)
                        .set(Shop::getAdminControlReason, "举报成立强制关闭：" + reason));
            }
        }

        logService.record(operatorId, AdminOperationLog.ACTION_AUDIT_REPORT, AdminOperationLog.TARGET_REPORT, id,
                (handled ? "举报成立" : "驳回举报") + (StringUtils.hasText(handleNote) ? "：" + handleNote : ""));

        report.setStatus(action);
        report.setHandlerId(operatorId);
        report.setHandleNote(handleNote);
        report.setHandleTime(now);
        return toView(report, shopMapper.selectById(report.getShopId()),
                userMapper.selectById(report.getReporterId()),
                operatorId == null ? null : userMapper.selectById(operatorId));
    }

    /** 按页批量补齐店铺与用户信息，避免 N+1 查询 */
    private Page<ShopReportView> toViewPage(Page<ShopReport> source) {
        Page<ShopReportView> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        List<ShopReport> reports = source.getRecords();
        if (reports.isEmpty()) {
            result.setRecords(List.of());
            return result;
        }

        Set<Long> shopIds = reports.stream().map(ShopReport::getShopId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        Set<Long> userIds = new HashSet<>();
        reports.forEach(r -> {
            if (r.getReporterId() != null) {
                userIds.add(r.getReporterId());
            }
            if (r.getHandlerId() != null) {
                userIds.add(r.getHandlerId());
            }
        });

        Map<Long, Shop> shopMap = shopIds.isEmpty() ? Map.of()
                : shopMapper.selectBatchIds(shopIds).stream()
                        .collect(Collectors.toMap(Shop::getId, Function.identity()));
        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, Function.identity()));

        result.setRecords(reports.stream()
                .map(r -> toView(r, shopMap.get(r.getShopId()),
                        userMap.get(r.getReporterId()), userMap.get(r.getHandlerId())))
                .collect(Collectors.toList()));
        return result;
    }

    private ShopReportView toView(ShopReport report, Shop shop, SysUser reporter, SysUser handler) {
        ShopReportView view = new ShopReportView();
        view.setId(report.getId());
        view.setShopId(report.getShopId());
        view.setShopName(shop == null ? null : shop.getShopName());
        view.setShopLogo(shop == null ? null : shop.getLogo());
        view.setShopAddress(shop == null ? null : shop.getAddress());
        view.setReporterId(report.getReporterId());
        view.setReporterName(nameOf(reporter));
        view.setType(report.getType());
        view.setReason(report.getReason());
        view.setImages(parseImages(report.getImages()));
        view.setStatus(report.getStatus());
        view.setHandlerId(report.getHandlerId());
        view.setHandlerName(nameOf(handler));
        view.setHandleNote(report.getHandleNote());
        view.setHandleTime(report.getHandleTime());
        view.setCreateTime(report.getCreateTime());
        return view;
    }

    private String nameOf(SysUser user) {
        if (user == null) {
            return null;
        }
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    /** 校验并序列化举报图片：最多 6 张，仅接受 dataURL，返回 JSON 数组字符串（无图返回 null）。 */
    private String serializeImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        List<String> cleaned = new ArrayList<>(images.size());
        for (String image : images) {
            if (!StringUtils.hasText(image)) {
                continue;
            }
            String value = image.trim();
            if (!value.startsWith("data:image/")) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "举报图片格式不正确");
            }
            if (value.length() > 2_000_000) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "举报图片过大，请压缩后再上传");
            }
            cleaned.add(value);
        }
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(cleaned);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "举报图片处理失败");
        }
    }

    private List<String> parseImages(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            List<String> images = objectMapper.readValue(json, new TypeReference<List<String>>() { });
            return images == null ? List.of() : images;
        } catch (Exception e) {
            return List.of();
        }
    }
}