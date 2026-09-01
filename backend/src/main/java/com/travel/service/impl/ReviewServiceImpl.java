package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.common.BusinessException;
import com.travel.dto.ReviewDTO;
import com.travel.entity.Review;
import com.travel.entity.User;
import com.travel.mapper.ReviewMapper;
import com.travel.service.ReviewService;
import com.travel.service.UserService;

import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 评价表 Service 实现
 */
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    private final UserService userService;

    @Override
    public IPage<Map<String, Object>> pageByItem(String itemType, Integer itemId, Integer page, Integer size) {
        IPage<Review> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<Review>()
                        .eq(Review::getItemType, itemType)
                        .eq(Review::getItemId, itemId)
                        .eq(Review::getStatus, 1)
                        .orderByDesc(Review::getReviewId));
        return enrich(result);
    }

    @Override
    public void submit(Integer userId, ReviewDTO dto) {
        if (dto.getRating() == null
                || dto.getRating().compareTo(BigDecimal.valueOf(0.5)) < 0
                || dto.getRating().compareTo(BigDecimal.valueOf(5)) > 0) {
            throw new BusinessException("评分须在 0.5 - 5.0 之间");
        }
        Review exist = getOne(new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId)
                .eq(Review::getItemType, dto.getItemType())
                .eq(Review::getItemId, dto.getItemId()));
        Review review = exist == null ? new Review() : exist;
        review.setUserId(userId);
        review.setItemType(dto.getItemType());
        review.setItemId(dto.getItemId());
        review.setRating(dto.getRating());
        review.setContent(dto.getContent());
        review.setStatus(0);
        saveOrUpdate(review);
    }

    @Override
    public IPage<Map<String, Object>> adminPage(Integer page, Integer size, String itemType, Integer status) {
        IPage<Review> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<Review>()
                        .eq(StrUtil.isNotBlank(itemType), Review::getItemType, itemType)
                        .eq(status != null, Review::getStatus, status)
                        .orderByDesc(Review::getReviewId));
        return enrich(result);
    }

    /** 批量补充用户名/头像 */
    private IPage<Map<String, Object>> enrich(IPage<Review> result) {
        Set<Integer> userIds = result.getRecords().stream().map(Review::getUserId).collect(Collectors.toSet());
        Map<Integer, User> users = userIds.isEmpty() ? Map.of()
                : userService.listByIds(userIds).stream()
                        .collect(Collectors.toMap(User::getUserId, u -> u, (a, b) -> a));
        return result.convert(review -> {
            Map<String, Object> map = new HashMap<>();
            map.put("reviewId", review.getReviewId());
            map.put("itemType", review.getItemType());
            map.put("itemId", review.getItemId());
            map.put("rating", review.getRating());
            map.put("content", review.getContent());
            map.put("status", review.getStatus());
            map.put("createTime", review.getCreateTime());
            User user = users.get(review.getUserId());
            map.put("userId", review.getUserId());
            map.put("username", user == null ? "匿名用户" : user.getUsername());
            map.put("avatar", user == null ? null : user.getAvatar());
            return map;
        });
    }
}
