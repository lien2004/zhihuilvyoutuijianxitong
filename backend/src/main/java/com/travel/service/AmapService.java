package com.travel.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 高德地图 Web 服务：天气 / 逆地理编码 / IP 定位
 * 链路：景点经纬度 -> regeo 取 adcode -> 实况天气；结果分级缓存（adcode 永久、天气 30 分钟）
 */
@Slf4j
@Service
public class AmapService {

    @Value("${travel.amap.key}")
    private String key;

    private final RestClient restClient;
    /** 坐标 -> 逆地理行政区划（固定不变，永久缓存） */
    private final Map<String, JSONObject> regeoCache = new ConcurrentHashMap<>();
    /** adcode -> 天气（30 分钟缓存） */
    private final Map<String, CacheEntry> weatherCache = new ConcurrentHashMap<>();

    public AmapService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(8000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    /** 实时天气：按经纬度（内部先逆地理到 adcode）。无坐标或失败返回 null */
    public Map<String, Object> currentWeather(Double longitude, Double latitude) {
        if (longitude == null || latitude == null) {
            return null;
        }
        String adcode = adcodeOf(longitude, latitude);
        if (adcode == null) {
            return null;
        }
        return weatherByAdcode(adcode);
    }

    /** 实时天气：按城市名（先地理编码到 adcode，失败返回 null）。供 AI 智能体工具调用 */
    public Map<String, Object> weatherByCity(String city) {
        if (StrUtil.isBlank(city)) {
            return null;
        }
        try {
            String resp = restClient.get()
                    .uri("https://restapi.amap.com/v3/geocode/geo?key={key}&address={addr}", key, city.trim())
                    .retrieve().body(String.class);
            JSONObject json = JSONUtil.parseObj(resp);
            if (!"1".equals(json.getStr("status"))) {
                return null;
            }
            JSONArray geocodes = json.getJSONArray("geocodes");
            if (geocodes == null || geocodes.isEmpty()) {
                return null;
            }
            String adcode = geocodes.getJSONObject(0).getStr("adcode");
            return StrUtil.isBlank(adcode) ? null : weatherByAdcode(adcode);
        } catch (Exception e) {
            log.warn("高德城市天气查询失败 city={}: {}", city, e.getMessage());
            return null;
        }
    }

    /** IP 定位（粗粒度，市级）：返回 省/市/adcode；机房 IP 等无法识别时返回 null */
    public Map<String, Object> ipLocation(String clientIp) {
        try {
            String resp = restClient.get()
                    .uri("https://restapi.amap.com/v3/ip?key={key}&ip={ip}", key, clientIp)
                    .retrieve().body(String.class);
            JSONObject json = JSONUtil.parseObj(resp);
            if (!"1".equals(json.getStr("status"))) {
                log.warn("高德IP定位失败: {}", json.getStr("info"));
                return null;
            }
            // 高德对无法识别的 IP 会返回 JSON 数组 []（而非字符串），需容错
            String province = textOrNull(json.get("province"));
            String city = textOrNull(json.get("city"));
            String adcode = textOrNull(json.get("adcode"));
            if (province == null && city == null) {
                log.info("IP 无法定位（可能是机房/外网IP），交由浏览器 GPS 定位兜底");
                return null;
            }
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("province", province == null ? "" : province);
            result.put("city", city == null ? "" : city);
            result.put("adcode", adcode == null ? "" : adcode);
            result.put("source", "ip");
            return result;
        } catch (Exception e) {
            log.warn("高德IP定位异常: {}", e.getMessage());
            return null;
        }
    }

    /** 高德返回值可能是字符串或空数组，取纯文本 */
    private String textOrNull(Object value) {
        if (value instanceof JSONArray) {
            return null;
        }
        String s = value == null ? "" : value.toString().trim();
        return s.isEmpty() || "[]".equals(s) ? null : s;
    }

    /** 逆地理编码：经纬度 -> 省/市/adcode（结果永久缓存） */
    public Map<String, Object> regeo(Double longitude, Double latitude) {
        if (longitude == null || latitude == null) {
            return null;
        }
        String cacheKey = String.format("%.4f,%.4f", longitude, latitude);
        JSONObject component = regeoCache.computeIfAbsent(cacheKey, k -> {
            try {
                String resp = restClient.get()
                        .uri("https://restapi.amap.com/v3/geocode/regeo?key={key}&location={loc}",
                                key, String.format("%.6f,%.6f", longitude, latitude))
                        .retrieve().body(String.class);
                JSONObject json = JSONUtil.parseObj(resp);
                return json.getJSONObject("regeocode").getJSONObject("addressComponent");
            } catch (Exception e) {
                log.warn("高德逆地理失败: {}", e.getMessage());
                return null;
            }
        });
        if (component == null) {
            return null;
        }
        // 直辖市等场景高德会把 city 返回为空数组 []，统一走 textOrNull 容错，取不到时回退省名
        String province = StrUtil.nullToEmpty(textOrNull(component.get("province")));
        String city = textOrNull(component.get("city"));
        String adcode = StrUtil.nullToEmpty(textOrNull(component.get("adcode")));
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("province", province);
        result.put("city", city == null ? province : city);
        result.put("adcode", adcode);
        result.put("source", "gps");
        return result;
    }

    // ==================== 内部方法 ====================

    private String adcodeOf(Double lng, Double lat) {
        Map<String, Object> detail = regeo(lng, lat);
        if (detail == null || StrUtil.isBlank((String) detail.get("adcode"))) {
            return null;
        }
        return (String) detail.get("adcode");
    }

    private Map<String, String> adcodeDetail(String adcode) {
        try {
            String resp = restClient.get()
                    .uri("https://restapi.amap.com/v3/geocode/regeo?key={key}&location={loc}", key, "116.481028,39.989643")
                    .retrieve().body(String.class);
            // 仅需要省/市名时用 IP 或缓存里的信息即可，这里返回 adcode 对应省市的简单实现
        } catch (Exception ignored) {
        }
        Map<String, String> m = new java.util.HashMap<>();
        m.put("province", "");
        m.put("city", "");
        return m;
    }

    /** 高德实况天气（extensions=base，直接返回中文天气/风向/风力） */
    public Map<String, Object> weatherByAdcode(String adcode) {
        CacheEntry cached = weatherCache.get(adcode);
        if (cached != null && System.currentTimeMillis() - cached.time() < CACHE_MS) {
            return cached.data();
        }
        try {
            String resp = restClient.get()
                    .uri("https://restapi.amap.com/v3/weather/weatherInfo?key={key}&city={adcode}&extensions=base",
                            key, adcode)
                    .retrieve().body(String.class);
            JSONObject json = JSONUtil.parseObj(resp);
            JSONArray lives = json.getJSONArray("lives");
            if (!"1".equals(json.getStr("status")) || lives == null || lives.isEmpty()) {
                log.warn("高德天气查询失败: {}", json.getStr("info"));
                return null;
            }
            JSONObject live = lives.getJSONObject(0);
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("temperature", live.getStr("temperature"));
            result.put("weatherText", live.getStr("weather", "未知"));
            result.put("weatherIcon", weatherIcon(live.getStr("weather", "")));
            result.put("humidity", live.getStr("humidity"));
            result.put("windDirection", live.getStr("winddirection", "-") + "风");
            result.put("windPower", live.getStr("windpower", "-"));
            result.put("province", live.getStr("province", ""));
            result.put("city", live.getStr("city", ""));
            result.put("updateTime", live.getStr("reporttime", ""));
            result.put("source", "高德地图");
            weatherCache.put(adcode, new CacheEntry(result, System.currentTimeMillis()));
            return result;
        } catch (Exception e) {
            log.warn("高德天气异常: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 高德路径规划（驾车/步行），返回距离/耗时/步骤列表
     */
    public Map<String, Object> routePlan(String mode, double fromLng, double fromLat, double toLng, double toLat) {
        boolean walk = "walking".equals(mode);
        String api = walk
                ? "https://restapi.amap.com/v3/direction/walking?key={key}&origin={o}&destination={d}"
                : "https://restapi.amap.com/v3/direction/driving?key={key}&origin={o}&destination={d}";
        try {
            String origin = String.format("%.6f,%.6f", fromLng, fromLat);
            String dest = String.format("%.6f,%.6f", toLng, toLat);
            String resp = restClient.get()
                    .uri(api, key, origin, dest)
                    .retrieve().body(String.class);
            JSONObject json = JSONUtil.parseObj(resp);
            if (!"1".equals(json.getStr("status"))) {
                log.warn("路径规划失败: {}", json.getStr("info"));
                return Map.of("success", false, "message", json.getStr("info", "规划失败"));
            }
            JSONObject route = walk
                    ? json.getJSONObject("data").getJSONObject("paths")
                    : json.getJSONObject("route").getJSONArray("paths").getJSONObject(0);
            long distanceM = Long.parseLong(route.getStr("distance", "0"));
            long durationS = Long.parseLong(route.getStr("duration", "0"));
            var steps = (walk ? route.getJSONArray("steps") : route.getJSONArray("steps")).toList(JSONObject.class);
            var stepList = steps.stream().limit(12).map(st -> Map.of(
                    "instruction", st.getStr("instruction", "").replaceAll("<[^>]+>", ""),
                    "road", StrUtil.blankToDefault(st.getStr("road"), "道路"),
                    "distance", st.getStr("distance", "0"))).toList();
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("success", true);
            result.put("mode", walk ? "walking" : "driving");
            result.put("distanceText", distanceM >= 1000 ? String.format("%.1f 公里", distanceM / 1000.0) : distanceM + " 米");
            result.put("durationText", durationS >= 3600
                    ? String.format("%d小时%d分", durationS / 3600, durationS % 3600 / 60)
                    : String.format("%d 分钟", Math.max(durationS / 60, 1)));
            result.put("distance", distanceM);
            result.put("duration", durationS);
            result.put("steps", stepList);
            return result;
        } catch (Exception e) {
            log.warn("路径规划异常: {}", e.getMessage());
            return Map.of("success", false, "message", "路径规划服务暂不可用");
        }
    }

    private String weatherIcon(String text) {
        if (text.contains("雷")) return "⛈️";
        if (text.contains("雨")) return text.contains("小") ? "🌦️" : "🌧️";
        if (text.contains("雪")) return "❄️";
        if (text.contains("雾") || text.contains("霾")) return "🌫️";
        if (text.contains("阴")) return "☁️";
        if (text.contains("多云")) return "⛅";
        if (text.contains("晴")) return "☀️";
        return "🌡️";
    }

    private static final long CACHE_MS = 30 * 60 * 1000L;

    private record CacheEntry(Map<String, Object> data, long time) {
    }
}
