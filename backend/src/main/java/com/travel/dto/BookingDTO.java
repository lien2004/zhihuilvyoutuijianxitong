package com.travel.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 酒店预订参数
 */
@Data
public class BookingDTO {

    @NotNull(message = "酒店不能为空")
    private Integer hotelId;

    /** 房型，默认标准间 */
    private String roomType;

    @NotNull(message = "入住日期不能为空")
    private LocalDate checkinDate;

    @NotNull(message = "退房日期不能为空")
    private LocalDate checkoutDate;

    @Min(1) @Max(5)
    private Integer rooms = 1;

    private String contactName;

    private String contactPhone;
}
