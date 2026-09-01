package com.travel.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.entity.Attraction;
import com.travel.entity.Hotel;
import com.travel.entity.Restaurant;
import com.travel.entity.TravelRoute;
import com.travel.entity.UserFavorite;
import com.travel.mapper.UserFavoriteMapper;
import com.travel.service.AttractionService;
import com.travel.service.HotelService;
import com.travel.service.RestaurantService;
import com.travel.service.TravelRouteService;
import com.travel.service.UserFavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户收藏表 Service 实现
 */
@Service
@RequiredArgsConstructor
public class UserFavoriteServiceImpl extends ServiceImpl<UserFavoriteMapper, UserFavorite> implements UserFavoriteService {

    private final AttractionService attractionService;
    private final HotelService hotelService;
    private final RestaurantService restaurantService;
    private final TravelRouteService routeService;

    @Override
    public boolean toggle(Integer userId, String itemType, Integer itemId) {
        UserFavorite exist = getOne(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getItemType, itemType)
                .eq(UserFavorite::getItemId, itemId));
        if (exist != null) {
            removeById(exist.getFavoriteId());
            return false;
        }
        UserFavorite favorite = new UserFavorite();
        favorite.setUserId(userId);
        favorite.setItemType(itemType);
        favorite.setItemId(itemId);
        save(favorite);
        return true;
    }

    @Override
    public boolean isFavorited(Integer userId, String itemType, Integer itemId) {
        return count(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getItemType, itemType)
                .eq(UserFavorite::getItemId, itemId)) > 0;
    }

    @Override
    public IPage<Map<String, Object>> pageMy(Integer userId, String itemType, Integer page, Integer size) {
        IPage<UserFavorite> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(itemType != null && !itemType.isBlank(), UserFavorite::getItemType, itemType)
                        .orderByDesc(UserFavorite::getFavoriteId));

        return result.convert(this::toMap);
    }

    /** 收藏记录补充项目名称 */
    private Map<String, Object> toMap(UserFavorite favorite) {
        Map<String, Object> map = new HashMap<>();
        map.put("favoriteId", favorite.getFavoriteId());
        map.put("itemType", favorite.getItemType());
        map.put("itemId", favorite.getItemId());
        map.put("createTime", favorite.getCreateTime());
        map.put("itemName", resolveName(favorite.getItemType(), favorite.getItemId()));
        return map;
    }

    private String resolveName(String itemType, Integer itemId) {
        return switch (itemType) {
            case "attraction" -> {
                Attraction a = attractionService.getById(itemId);
                yield a == null ? "（景点已删除）" : a.getName();
            }
            case "hotel" -> {
                Hotel h = hotelService.getById(itemId);
                yield h == null ? "（酒店已删除）" : h.getName();
            }
            case "restaurant" -> {
                Restaurant r = restaurantService.getById(itemId);
                yield r == null ? "（餐厅已删除）" : r.getName();
            }
            case "route" -> {
                TravelRoute route = routeService.getById(itemId);
                yield route == null ? "（路线已删除）" : route.getTitle();
            }
            default -> itemType + "#" + itemId;
        };
    }
}
