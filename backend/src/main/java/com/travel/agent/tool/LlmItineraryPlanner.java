package com.travel.agent.tool;

import cn.hutool.core.util.StrUtil;
import com.travel.agent.config.DynamicChatClientFactory;
import com.travel.entity.Attraction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 大模型行程规划器（深度规划版）：
 *  1. 候选池：Java 按目的地（含省份展开）查出平台真实景点，带 ID/名称/分类/门票/评分/简介
 *  2. 规划：大模型从候选池中挑选并编排每日行程（动线就近、节奏、人群与偏好适配），
 *     以结构化 JSON 输出（BeanOutputConverter 强约束）
 *  3. 校验：模型返回的 attractionId 必须存在于候选池（防幻觉编造景点），非法 ID 丢弃
 *  4. 落库：委托 ItineraryGenerator.savePlanned 确定性写 travel_route + route_attraction
 * 大模型失败/输出无效时自动回退规则版 generate()，保证"一键生成"永远有产出。
 * 模型由 DynamicChatClientFactory 按后台智能体配置动态提供（多协议），保留原有 AI 生成攻略能力。
 */
@Slf4j
@Component
public class LlmItineraryPlanner {

    private final DynamicChatClientFactory chatClientFactory;
    private final ItineraryGenerator itineraryGenerator;

    public LlmItineraryPlanner(DynamicChatClientFactory chatClientFactory,
                               ItineraryGenerator itineraryGenerator) {
        // 规划器使用纯净 ChatClient：不带对话记忆 advisor（避免规划过程污染用户会话记忆），
        // 也不带 TravelGenius 系统提示词（规划器有自己的角色设定），按当前默认智能体的模型动态构建
        this.chatClientFactory = chatClientFactory;
        this.itineraryGenerator = itineraryGenerator;
    }

    /** 结构化输出契约 */
    public record PlanDay(int dayNumber, String theme, List<Integer> attractionIds) {
    }

    public record ItineraryPlan(String title, String description, List<PlanDay> days) {
    }

    /**
     * 生成并落库。
     *
     * @return 结果摘要 JSON（含 routeId，同 ItineraryGenerator.generate）
     */
    public String planAndSave(Integer userId, String destinationName, int days, String preference) {
        List<Attraction> pool = itineraryGenerator.candidateAttractions(destinationName);
        if (pool.isEmpty()) {
            return "{\"error\":\"没有找到可选景点，无法生成行程\"}";
        }
        // 控制提示词规模：最多取 30 个候选
        List<Attraction> candidates = pool.size() > 30 ? pool.subList(0, 30) : pool;
        Set<Integer> validIds = candidates.stream()
                .map(Attraction::getAttractionId).collect(Collectors.toSet());

        try {
            ItineraryPlan plan = askLlm(destinationName, days, preference, candidates);
            List<List<Integer>> dayIds = validate(plan, validIds, days);
            if (dayIds == null || dayIds.isEmpty()) {
                log.warn("大模型规划结果无有效景点，回退规则版: dest={}", destinationName);
                return itineraryGenerator.generate(userId, destinationName, days, preference);
            }
            return itineraryGenerator.savePlanned(userId, destinationName, days, preference,
                    dayIds, plan.title(), plan.description());
        } catch (Exception e) {
            log.warn("大模型行程规划失败，回退规则版: {}", e.getMessage());
            return itineraryGenerator.generate(userId, destinationName, days, preference);
        }
    }

    private ItineraryPlan askLlm(String destinationName, int days, String preference, List<Attraction> candidates) {
        String catalog = candidates.stream()
                .map(a -> String.format("- ID=%d | %s | 目的地:%s | 门票:%s | 评分:%s | 简介:%s",
                        a.getAttractionId(), a.getName(),
                        StrUtil.blankToDefault(a.getAddress(), "未知"),
                        a.getTicketPrice() == null ? "免费/未知" : a.getTicketPrice() + "元",
                        a.getRating() == null ? "暂无" : a.getRating(),
                        StrUtil.maxLength(StrUtil.nullToEmpty(a.getDescription()).replaceAll("\\s+", " "), 60)))
                .collect(Collectors.joining("\n"));

        String userPrompt = String.format("""
                请为用户规划一份【%s】%d 天的旅游行程。%s
                以下是平台收录的真实候选景点（只能从中选择，禁止编造不存在的 ID）：
                %s

                规划要求：
                1. 每天 2-3 个景点，按地理位置就近串联、避免折返；
                2. 结合用户偏好安排主题与顺序（如亲子→互动型，历史→古迹博物馆，美食→就近餐饮区）；
                3. title 格式：「{目的地}{N}日游 · {主题}」；description 为 60-120 字的行程亮点介绍（不提价格数字）；
                4. days 数组长度必须等于 %d，每天给出 dayNumber(从1开始)、theme(当日主题)、attractionIds(当日景点ID列表)。
                """,
                destinationName, days,
                StrUtil.isBlank(preference) ? "" : ("用户偏好：" + preference + "。"),
                catalog, days);

        return ChatClient.create(chatClientFactory.chatModel())
                .prompt()
                .system("你是资深旅游行程规划师，只从给定候选景点中选择，严格按 JSON 结构输出。")
                .user(userPrompt)
                .call()
                .entity(ItineraryPlan.class);
    }

    /** 校验模型输出：ID 必须在候选池、去重、按 dayNumber 排序、总天数对齐 */
    private List<List<Integer>> validate(ItineraryPlan plan, Set<Integer> validIds, int days) {
        if (plan == null || plan.days() == null) {
            return null;
        }
        java.util.LinkedHashSet<Integer> seen = new java.util.LinkedHashSet<>();
        return plan.days().stream()
                .filter(d -> d.attractionIds() != null && !d.attractionIds().isEmpty())
                .sorted(java.util.Comparator.comparingInt(PlanDay::dayNumber))
                .limit(days)
                .map(d -> d.attractionIds().stream()
                        .filter(validIds::contains)
                        .filter(seen::add)
                        .limit(3)
                        .collect(Collectors.toList()))
                .filter(list -> !list.isEmpty())
                .collect(Collectors.toList());
    }
}
