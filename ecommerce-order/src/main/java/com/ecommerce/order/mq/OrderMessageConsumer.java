package com.ecommerce.order.mq;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 订单消息消费者
 *
 * @RocketMQMessageListener 注解详解：
 *
 * topic：监听哪个 Topic
 *   - 和生产者发送的 Topic 必须一致
 *   - 一个 Topic 可以有多个消费者组同时消费
 *
 * consumerGroup：消费者组名
 *   - 同一个组内的消费者共享消息（集群模式）
 *   - 不同组的消费者各自独立消费（广播模式）
 *   - 本例中只有这一个消费者，组名只起标识作用
 *
 * RocketMQListener<T> 接口：
 *   泛型 T = 消息体的类型
 *   onMessage(T message)：收到消息时自动调用
 *   - 方法正常返回 = 消费成功
 *   - 抛异常 = 消费失败，触发重试
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = OrderMessageProducer.TOPIC_ORDER_NOTIFICATION,
        consumerGroup = "order-notification-consumer-group"
)
public class OrderMessageConsumer implements RocketMQListener<String> {

    /**
     * 消费消息
     *
     * RocketMQ 的消息消费模型是 Push 模式：
     * Broker 有新消息时主动推送给 Consumer
     * Consumer 收到后调用此方法
     *
     * @param message 消息体（JSON 字符串）
     */
    @Override
    public void onMessage(String message) {
        log.info("========== 收到订单通知消息 ==========");
        log.info("消息内容: {}", message);

        try {
            // 模拟发送短信通知
            log.info("【模拟】发送短信通知: 您的订单已创建");

            // 模拟更新销售报表
            log.info("【模拟】更新销售报表数据");

            // 实际项目中：
            // 1. 解析 JSON 获取订单信息
            // 2. 调用短信服务 API 发送短信
            // 3. 写入报表数据库
            // 4. 同步到 Elasticsearch 搜索引擎

        } catch (Exception e) {
            log.error("消息处理失败: {}", e.getMessage());
            // ★ 关键：抛出异常会触发 RocketMQ 的重试机制
            // 默认重试 16 次，之后消息进入死信队列
            throw new RuntimeException("消息处理失败", e);
        }
    }
}