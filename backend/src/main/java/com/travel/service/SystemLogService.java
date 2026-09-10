package com.travel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.entity.SystemLog;

/**
 * 系统行为日志 Service
 */
public interface SystemLogService extends IService<SystemLog> {

    /**
     * 分页查询行为日志
     *
     * @param keyword   关键字（操作内容/用户名/URI 模糊匹配）
     * @param module    业务模块（精确）
     * @param username  操作用户名（模糊）
     * @param statusCode 结果：1成功 0失败（null 全部）
     * @param startTime 开始时间
     * @param endTime   结束时间
     */
    IPage<SystemLog> pageQuery(Integer page, Integer size, String keyword, String module,
                               String username, Integer statusCode, String startTime, String endTime);

    /** 清理 N 天前的日志，返回清理条数 */
    int clearBefore(int days);
}
