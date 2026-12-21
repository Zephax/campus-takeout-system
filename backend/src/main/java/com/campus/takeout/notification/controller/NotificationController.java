package com.campus.takeout.notification.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.takeout.common.Result;
import com.campus.takeout.notification.entity.Notification;
import com.campus.takeout.notification.service.NotificationService;
import com.campus.takeout.security.AuthInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内消息通知接口，学生端/商家端共用。
 * 用户身份取自 JWT，Service 层按 user_id 隔离，红点提示依据未读数轮询。
 */
@Tag(name = "消息通知")
@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Operation(summary = "未读通知数（红点）")
    @GetMapping("/unread-count")
    public Result<Long> unreadCount(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId) {
        return Result.ok(notificationService.unreadCount(userId));
    }

    @Operation(summary = "通知列表（新的在前）")
    @GetMapping
    public Result<Page<Notification>> list(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                           @RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size) {
        return Result.ok(notificationService.list(userId, page, size));
    }

    @Operation(summary = "标记单条已读")
    @PostMapping("/{id}/read")
    public Result<Void> markRead(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
                                 @PathVariable Long id) {
        notificationService.markRead(userId, id);
        return Result.ok();
    }

    @Operation(summary = "全部标记已读")
    @PostMapping("/read-all")
    public Result<Void> markAllRead(@RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId) {
        notificationService.markAllRead(userId);
        return Result.ok();
    }
}