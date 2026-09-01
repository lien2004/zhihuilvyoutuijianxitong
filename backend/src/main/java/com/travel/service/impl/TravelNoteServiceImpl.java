package com.travel.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.common.BusinessException;
import com.travel.entity.TravelNote;
import com.travel.entity.UserBehavior;
import com.travel.mapper.TravelNoteMapper;
import com.travel.service.TravelNoteService;
import com.travel.service.UserBehaviorService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 旅游攻略（游记）Service 实现
 */
@Service
@RequiredArgsConstructor
public class TravelNoteServiceImpl extends ServiceImpl<TravelNoteMapper, TravelNote> implements TravelNoteService {

    private final UserBehaviorService userBehaviorService;

    @Override
    public IPage<TravelNote> pageQuery(Integer page, Integer size, String keyword, Integer destinationId) {
        return page(new Page<>(page == null ? 1 : page, size == null ? 10 : size),
                new LambdaQueryWrapper<TravelNote>()
                        // 智能搜索：标题 / 内容 任一命中
                        .and(StrUtil.isNotBlank(keyword), w -> w
                                .like(TravelNote::getTitle, keyword)
                                .or().like(TravelNote::getContent, keyword))
                        .eq(destinationId != null, TravelNote::getDestinationId, destinationId)
                        .eq(TravelNote::getStatus, 1)
                        .orderByDesc(TravelNote::getCreateTime));
    }

    @Override
    public TravelNote detailAndIncrementView(Integer noteId) {
        TravelNote note = getById(noteId);
        if (note == null || (note.getStatus() != null && note.getStatus() == 0)) {
            return null;
        }
        update(new LambdaUpdateWrapper<TravelNote>()
                .eq(TravelNote::getNoteId, noteId)
                .setSql("view_count = view_count + 1"));
        note.setViewCount((note.getViewCount() == null ? 0 : note.getViewCount()) + 1);
        return note;
    }

    @Override
    public TravelNote publish(Integer userId, TravelNote note) {
        if (StrUtil.isBlank(note.getTitle()) || StrUtil.isBlank(note.getContent())) {
            throw new BusinessException("标题和内容不能为空");
        }
        note.setNoteId(null);
        note.setUserId(userId);
        note.setStatus(1);
        note.setViewCount(0);
        note.setLikeCount(0);
        save(note);
        return getById(note.getNoteId());
    }

    @Override
    public Map<String, Object> like(Integer userId, Integer noteId) {
        TravelNote note = getById(noteId);
        if (note == null) {
            throw new BusinessException("攻略不存在");
        }
        LambdaQueryWrapper<UserBehavior> wrapper = new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getItemType, "note")
                .eq(UserBehavior::getItemId, noteId)
                .eq(UserBehavior::getActionType, "like");
        boolean liked;
        if (userBehaviorService.count(wrapper) > 0) {
            userBehaviorService.remove(wrapper);
            update(new LambdaUpdateWrapper<TravelNote>().eq(TravelNote::getNoteId, noteId)
                    .setSql("like_count = GREATEST(like_count - 1, 0)"));
            liked = false;
        } else {
            UserBehavior behavior = new UserBehavior();
            behavior.setUserId(userId);
            behavior.setItemType("note");
            behavior.setItemId(noteId);
            behavior.setActionType("like");
            try {
                userBehaviorService.save(behavior);
            } catch (DuplicateKeyException ignored) {
            }
            update(new LambdaUpdateWrapper<TravelNote>().eq(TravelNote::getNoteId, noteId)
                    .setSql("like_count = like_count + 1"));
            liked = true;
        }
        TravelNote latest = getById(noteId);
        return Map.of("liked", liked, "likeCount", latest.getLikeCount() == null ? 0 : latest.getLikeCount());
    }
}
