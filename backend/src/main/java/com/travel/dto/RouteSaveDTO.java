package com.travel.dto;

import com.travel.entity.RouteAttraction;
import com.travel.entity.TravelRoute;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 路线保存参数：路线基本信息 + 每日行程明细
 */
@Data
public class RouteSaveDTO {

    @NotNull(message = "路线信息不能为空")
    private TravelRoute route;

    /** 行程明细（route_attraction），可为空 */
    @Valid
    private List<RouteAttraction> items;
}
