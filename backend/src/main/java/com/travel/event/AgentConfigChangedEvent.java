package com.travel.event;

import org.springframework.context.ApplicationEvent;

/**
 * 智能体配置变更事件：AgentConfigService 变更配置后发布，
 * DynamicChatClientFactory 监听并失效缓存的 ChatModel / ChatClient
 */
public class AgentConfigChangedEvent extends ApplicationEvent {

    public AgentConfigChangedEvent(Object source) {
        super(source);
    }
}
