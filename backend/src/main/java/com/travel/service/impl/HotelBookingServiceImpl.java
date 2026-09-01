package com.travel.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.common.BusinessException;
import com.travel.dto.BookingDTO;
import com.travel.entity.Hotel;
import com.travel.entity.HotelBooking;
import com.travel.entity.User;
import com.travel.mapper.HotelBookingMapper;
import com.travel.service.HotelBookingService;
import com.travel.service.HotelService;
import com.travel.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 酒店预订表 Service 实现
 */
@Service
@RequiredArgsConstructor
public class HotelBookingServiceImpl extends ServiceImpl<HotelBookingMapper, HotelBooking> implements HotelBookingService {

    private final HotelService hotelService;
    private final UserService userService;

    @Override
    public Map<String, Object> createBooking(Integer userId, BookingDTO dto) {
        if (!dto.getCheckoutDate().isAfter(dto.getCheckinDate())) {
            throw new BusinessException("退房日期必须晚于入住日期");
        }
        if (dto.getCheckinDate().isBefore(LocalDate.now())) {
            throw new BusinessException("入住日期不能早于今天");
        }
        Hotel hotel = hotelService.getById(dto.getHotelId());
        if (hotel == null || (hotel.getStatus() != null && hotel.getStatus() == 0)) {
            throw new BusinessException("酒店不存在或已下架");
        }

        long nights = ChronoUnit.DAYS.between(dto.getCheckinDate(), dto.getCheckoutDate());
        int rooms = dto.getRooms() == null ? 1 : dto.getRooms();
        BigDecimal unitPrice = hotel.getPrice() == null ? BigDecimal.ZERO : hotel.getPrice();

        HotelBooking booking = new HotelBooking();
        booking.setBookingNo("B" + DateUtil.format(new java.util.Date(), "yyyyMMddHHmmss") + RandomUtil.randomNumbers(3));
        booking.setUserId(userId);
        booking.setHotelId(hotel.getHotelId());
        booking.setRoomType(StrUtil.blankToDefault(dto.getRoomType(), "标准间"));
        booking.setCheckinDate(dto.getCheckinDate());
        booking.setCheckoutDate(dto.getCheckoutDate());
        booking.setNights((int) nights);
        booking.setRooms(rooms);
        booking.setUnitPrice(unitPrice);
        booking.setTotalAmount(unitPrice.multiply(BigDecimal.valueOf(nights * rooms)));
        booking.setContactName(dto.getContactName());
        booking.setContactPhone(dto.getContactPhone());
        booking.setStatus(0);
        save(booking);

        return Map.of(
                "bookingId", booking.getBookingId(),
                "bookingNo", booking.getBookingNo(),
                "nights", nights,
                "totalAmount", booking.getTotalAmount()
        );
    }

    @Override
    public IPage<Map<String, Object>> myPage(Integer userId, Integer status, Integer page, Integer size) {
        IPage<HotelBooking> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<HotelBooking>()
                        .eq(HotelBooking::getUserId, userId)
                        .eq(status != null, HotelBooking::getStatus, status)
                        .orderByDesc(HotelBooking::getBookingId));
        return result.convert(this::toMap);
    }

    @Override
    public void pay(Integer userId, Integer bookingId) {
        changeStatusSafely(bookingId, userId, 0, 1);
    }

    @Override
    public void cancel(Integer userId, Integer bookingId) {
        // 待支付/已确认均可取消
        HotelBooking booking = getById(bookingId);
        if (booking == null || !booking.getUserId().equals(userId)) {
            throw new BusinessException("预订不存在");
        }
        if (booking.getStatus() != 0 && booking.getStatus() != 1) {
            throw new BusinessException("当前状态不可取消");
        }
        changeStatusSafely(bookingId, userId, booking.getStatus(), 2);
    }

    @Override
    public IPage<Map<String, Object>> adminPage(Integer page, Integer size, String keyword, Integer status) {
        IPage<HotelBooking> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<HotelBooking>()
                        .and(StrUtil.isNotBlank(keyword), w -> w
                                .like(HotelBooking::getBookingNo, keyword)
                                .or().like(HotelBooking::getContactName, keyword))
                        .eq(status != null, HotelBooking::getStatus, status)
                        .orderByDesc(HotelBooking::getBookingId));
        return result.convert(this::toMap);
    }

    @Override
    public void adminChangeStatus(Integer bookingId, Integer status) {
        HotelBooking booking = getById(bookingId);
        if (booking == null) {
            throw new BusinessException("预订不存在");
        }
        boolean valid = switch (status) {
            case 1 -> booking.getStatus() == 0;
            case 3 -> booking.getStatus() == 1;
            case 2 -> booking.getStatus() == 0 || booking.getStatus() == 1;
            default -> false;
        };
        if (!valid) {
            throw new BusinessException("当前状态不允许该操作");
        }
        changeStatusSafely(bookingId, null, booking.getStatus(), status);
    }

    /** 状态流转（含支付时间回填），失败说明状态已被变更 */
    private void changeStatusSafely(Integer bookingId, Integer userId, int from, int to) {
        LambdaUpdateWrapper<HotelBooking> wrapper = new LambdaUpdateWrapper<HotelBooking>()
                .eq(HotelBooking::getBookingId, bookingId)
                .eq(HotelBooking::getStatus, from)
                .set(HotelBooking::getStatus, to)
                .set(to == 1, HotelBooking::getPayTime, LocalDateTime.now());
        if (userId != null) {
            wrapper.eq(HotelBooking::getUserId, userId);
        }
        if (!update(wrapper)) {
            throw new BusinessException("预订状态已变更，请刷新后查看");
        }
    }

    /** 补充酒店名称与用户名 */
    private Map<String, Object> toMap(HotelBooking booking) {
        Map<String, Object> map = new HashMap<>();
        map.put("bookingId", booking.getBookingId());
        map.put("bookingNo", booking.getBookingNo());
        map.put("userId", booking.getUserId());
        map.put("hotelId", booking.getHotelId());
        map.put("roomType", booking.getRoomType());
        map.put("checkinDate", booking.getCheckinDate());
        map.put("checkoutDate", booking.getCheckoutDate());
        map.put("nights", booking.getNights());
        map.put("rooms", booking.getRooms());
        map.put("unitPrice", booking.getUnitPrice());
        map.put("totalAmount", booking.getTotalAmount());
        map.put("contactName", booking.getContactName());
        map.put("contactPhone", booking.getContactPhone());
        map.put("status", booking.getStatus());
        map.put("createTime", booking.getCreateTime());
        map.put("payTime", booking.getPayTime());

        Hotel hotel = hotelService.getById(booking.getHotelId());
        map.put("hotelName", hotel == null ? "（酒店已删除）" : hotel.getName());

        if (booking.getUserId() != null) {
            User user = userService.getById(booking.getUserId());
            map.put("username", user == null ? "-" : user.getUsername());
        }
        return map;
    }
}
