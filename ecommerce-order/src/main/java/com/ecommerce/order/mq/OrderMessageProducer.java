package com.ecommerce.order.mq;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * 订单消息生产者
 *
 * RocketMQTemplate：
 * Spring 封装的 RocketMQ 操作模板，类似 RestTemplate、JdbcTemplate
 * 封装了连接管理、序列化、发送重试等底层细节
 *
 * syncSend vs asyncSend：
 * syncSend：同步发送，等 Broker 确认后才返回，可靠性高
 * asyncSend：异步发送，发完就返回不等待，性能高但可能丢消息
 * 订单通知场景用 syncSend，保证消息不丢
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderMessageProducer {

    private final RocketMQTemplate rocketMQTemplate;

    // Topic 常量：约定优于配置，Topic 名使用业务含义明确的名称
    public static final String TOPIC_ORDER_NOTIFICATION = "order-notification-topic";

    /**
     * 发送订单通知消息
     *
     * MessageBuilder：
     * withPayload(orderInfo)：消息体
     * setHeader("source", "order-service")：消息头，可以放自定义信息
     *
     * @param orderInfo 订单信息 JSON
     */
    public void sendOrderNotification(String orderInfo) {
        Message<String> message = MessageBuilder
                .withPayload(orderInfo)
                .setHeader("source", "order-service")
                .build();

        rocketMQTemplate.syncSend(TOPIC_ORDER_NOTIFICATION, message);
        log.info("订单通知消息发送成功: {}", orderInfo);
    }
}