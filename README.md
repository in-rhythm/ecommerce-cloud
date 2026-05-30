# 电商微服务平台

> Spring Cloud Alibaba 全家桶实战项目，从零搭建的完整微服务学习项目

## 项目简介

模拟电商核心业务流程，系统拆分为**用户服务、商品服务、订单服务和 API 网关**四个独立微服务。每个服务拥有独立数据库，通过 OpenFeign 进行服务间调用，覆盖服务注册发现、远程调用、网关鉴权、熔断降级、分布式事务、异步解耦、缓存优化等完整微服务能力。

## 技术栈

表格





| 类别              | 技术                     | 版本       |
| :---------------- | :----------------------- | :--------- |
| 开发语言          | Java                     | 17         |
| 核心框架          | Spring Boot              | 3.2.5      |
| 微服务框架        | Spring Cloud             | 2023.0.1   |
| 微服务生态        | Spring Cloud Alibaba     | 2023.0.1.0 |
| 注册中心/配置中心 | Nacos                    | 2.4.0      |
| 远程调用          | OpenFeign + LoadBalancer | 4.x        |
| API 网关          | Spring Cloud Gateway     | 4.x        |
| 熔断降级          | Resilience4j             | 2.x        |
| 分布式事务        | Seata（AT 模式）         | 1.7.0      |
| 消息队列          | RocketMQ                 | 4.9.6      |
| 认证授权          | Spring Security + JWT    | 0.12.5     |
| ORM               | MyBatis-Plus             | 3.5.5      |
| 数据库            | MySQL                    | 8.0        |
| 缓存              | Redis                    | 7.0        |
| 容器化            | Docker + Docker Compose  | -          |

## 系统架构

plain

复制

```plain
┌─────────────────────────────────┐
│    Nacos（注册中心/配置中心）    │
└─────────────────────────────────┘
              ↑ 注册
              │
客户端 → API网关(8080) → 路由转发 → 用户服务(8081) → MySQL(ecommerce_user)
              │                    商品服务(8082) → MySQL(ecommerce_product) → Redis
              │                    订单服务(8083) → MySQL(ecommerce_order)
              │                         ↓
         JWT鉴权              RocketMQ（异步通知）
         熔断降级              Seata（分布式事务）
```

## 服务拆分

表格





| 服务              | 端口 | 职责                                       | 数据库            |
| :---------------- | :--- | :----------------------------------------- | :---------------- |
| ecommerce-gateway | 8080 | 统一入口、路由转发、JWT 鉴权               | -                 |
| ecommerce-user    | 8081 | 用户注册、登录、信息查询                   | ecommerce_user    |
| ecommerce-product | 8082 | 商品 CRUD、库存扣减、缓存管理              | ecommerce_product |
| ecommerce-order   | 8083 | 订单创建（跨服务调用+分布式事务+异步通知） | ecommerce_order   |

## 项目结构

plain

复制

```plain
ecommerce-cloud/
├── docker-compose.yml              # 中间件一键部署
├── sql/init.sql                    # 数据库初始化脚本
├── rocketmq-config/broker.conf     # RocketMQ Broker 配置
├── ecommerce-common/               # 公共模块
│   └── src/main/java/com/ecommerce/common/
│       ├── enums/ResultCode.java           # 状态码枚举
│       ├── exception/
│       │   ├── BusinessException.java
│       │   └── GlobalExceptionHandler.java
│       ├── result/Result.java              # 统一响应体
│       └── util/
│           ├── JwtUtil.java                # JWT 工具类
│           └── UserContext.java            # 用户上下文
├── ecommerce-gateway/              # API 网关（8080）
│   └── src/main/java/com/ecommerce/gateway/
│       ├── GatewayApplication.java
│       ├── filter/AuthGlobalFilter.java
│       └── util/JwtUtil.java
├── ecommerce-user/                 # 用户服务（8081）
│   └── src/main/java/com/ecommerce/user/
│       ├── UserApplication.java
│       ├── controller/UserController.java
│       ├── service/UserService.java
│       ├── service/impl/UserServiceImpl.java
│       ├── mapper/UserMapper.java
│       └── entity/User.java
├── ecommerce-product/              # 商品服务（8082）
│   └── src/main/java/com/ecommerce/product/
│       ├── ProductApplication.java
│       ├── config/RedisConfig.java
│       ├── controller/ProductController.java
│       ├── service/ProductService.java
│       ├── service/CacheService.java
│       ├── service/impl/ProductServiceImpl.java
│       ├── mapper/ProductMapper.java
│       └── entity/Product.java
└── ecommerce-order/                # 订单服务（8083）
    └── src/main/java/com/ecommerce/order/
        ├── OrderApplication.java
        ├── controller/OrderController.java
        ├── service/OrderService.java
        ├── service/impl/OrderServiceImpl.java
        ├── mapper/OrderMapper.java
        ├── entity/Order.java
        ├── feign/
        │   ├── UserFeignClient.java
        │   ├── ProductFeignClient.java
        │   └── fallback/
        │       ├── UserFeignClientFallbackFactory.java
        │       └── ProductFeignClientFallbackFactory.java
        └── mq/
            ├── OrderMessageProducer.java
            └── OrderMessageConsumer.java
```

## 核心亮点

### 1. 分布式事务（Seata AT 模式）

订单创建需协调三个服务、跨三个独立数据库。使用 Seata AT 模式，`@GlobalTransactional` 注解开启全局事务：

- **一阶段**：各服务执行业务 SQL 并记录 undo_log（数据修改前镜像）
- **二阶段**：Seata Server 根据所有服务执行结果通知全局提交或回滚
- 库存扣减使用乐观锁 `WHERE stock >= quantity` 防止并发超卖

### 2. 熔断降级（Resilience4j）

为 Feign 调用添加熔断保护，配置滑动窗口熔断策略：

- 失败率超过 50% 触发熔断（CLOSED → OPEN）
- 熔断 10 秒后进入 HALF_OPEN，放行 3 个请求试探
- 熔断期间走 FallbackFactory 降级逻辑，返回默认数据
- 有效防止服务雪崩

### 3. Seata 与 RocketMQ 的分工

- **核心交易链路**（扣库存 + 创建订单）→ Seata AT 模式，保证强一致性
- **非核心通知链路**（发短信 + 更新报表）→ RocketMQ 异步解耦，保证最终一致性
- 体现了根据业务场景做技术选型的架构思维

### 4. 缓存防护（Redis + 分布式锁）

- 商品查询优先走 Redis 缓存，TTL 30 分钟
- 缓存未命中时使用 SETNX 实现分布式锁，只放一个请求查数据库并回写缓存
- 双重校验：拿到锁后再查一次缓存，防止重复查库
- 锁设置 10 秒过期，防止死锁
- 商品更新/下架时主动删除缓存，保证数据一致性

### 5. 安全认证（JWT + Gateway 统一鉴权）

- 用户登录后返回 JWT Token，后续请求携带 Token
- Gateway 全局过滤器统一校验 Token 有效性
- 白名单放行注册、登录等公开接口
- 验证通过后将用户信息通过请求头传递给下游服务
- 无状态认证，服务器不存储 Session，易于水平扩展

### 6. 统一响应与异常处理

- 设计 `Result<T>` 统一响应体，所有接口返回格式一致
- `ResultCode` 枚举统一管理状态码（2xx成功、4xx客户端错误、5xx服务端错误、1xxx-3xxx业务错误）
- `GlobalExceptionHandler` 全局异常处理器，统一处理业务异常、参数校验异常和未知异常
- 请求体与实体类分离（RegisterRequest、ProductRequest），防止参数伪造

## 快速启动

### 前置条件

- JDK 17+
- Docker + Docker Compose
- Maven 3.8+
- IDEA（推荐）

### 1. 启动中间件

bash

复制

```bash
docker-compose up -d
```

启动后确认以下服务正常运行：

表格





| 中间件              | 端口  | 控制台地址                                      |
| :------------------ | :---- | :---------------------------------------------- |
| Nacos               | 8848  | http://localhost:8848/nacos（nacos/nacos）      |
| MySQL               | 3307  | root/root123                                    |
| Redis               | 6379  | 密码：redis123                                  |
| Seata               | 8091  | [http://localhost:7091](http://localhost:7091/) |
| RocketMQ NameServer | 9876  | -                                               |
| RocketMQ Broker     | 10911 | -                                               |

### 2. 初始化数据库

执行 `sql/init.sql` 创建数据库和表，插入测试数据。

### 3. 手动创建 RocketMQ Topic

bash

复制

```bash
docker exec -it rocketmq-broker sh mqadmin updateTopic -n rocketmq-namesrv:9876 -t order-notification-topic -c DefaultCluster
```

### 4. 启动业务服务

在 IDEA 中按顺序启动：

1. `GatewayApplication`（8080）
2. `UserApplication`（8081）
3. `ProductApplication`（8082）
4. `OrderApplication`（8083）

### 5. 验证服务注册

访问 http://localhost:8848/nacos → 服务列表，确认四个服务都已注册。

### 6. 测试接口

bash

复制

```bash
# 注册用户
curl -X POST http://localhost:8080/api/user/register   -H "Content-Type: application/json"   -d '{"username":"test","password":"123456"}'

# 登录获取 Token
curl -X POST http://localhost:8080/api/user/login   -H "Content-Type: application/json"   -d '{"username":"zhangsan","password":"123456"}'

# 查询商品列表
curl http://localhost:8080/api/product/list

# 查询商品详情（带缓存）
curl http://localhost:8080/api/product/1

# 创建订单（替换 <token>）
curl -X POST http://localhost:8080/api/order/create   -H "Content-Type: application/json"   -H "Authorization: Bearer <token>"   -d '{"userId":1,"productId":1,"quantity":1}'

# 无 Token 访问受保护接口（应返回 401）
curl -X POST http://localhost:8080/api/order/create   -H "Content-Type: application/json"   -d '{"userId":1,"productId":1,"quantity":1}'

# 库存不足测试分布式事务回滚（productId=4 库存为0）
curl -X POST http://localhost:8080/api/order/create   -H "Content-Type: application/json"   -H "Authorization: Bearer <token>"   -d '{"userId":1,"productId":4,"quantity":10}'
```

创建订单后观察控制台，应看到 RocketMQ 消息发送和消费日志。

## 技术难点与解决方案

### 难点1：分布式事务

**问题**：订单创建需要同时操作用户服务、商品服务、订单服务三个独立数据库，如何保证数据一致性？

**方案**：采用 Seata AT 模式。`@GlobalTransactional` 注解开启全局事务，一阶段各服务执行业务 SQL 并记录 undo_log，二阶段 Seata Server 根据所有服务结果通知全局提交或回滚。库存扣减额外使用乐观锁 `WHERE stock >= quantity` 防止并发超卖。

### 难点2：Docker 环境下 RocketMQ 网络连通性

**问题**：RocketMQ Broker 在 Docker 容器中运行，默认向 NameServer 注册容器名（rocketmq-broker），宿主机应用无法解析容器名导致消息发送超时。

**方案**：通过挂载 `broker.conf` 配置文件，设置 `brokerIP1=127.0.0.1` 让 Broker 注册宿主机可达的 IP 地址。同时选用 RocketMQ 4.9.6 版本避免 5.x 的额外网络复杂度。手动创建 Topic 解决自动创建失败问题。

### 难点3：Seata 客户端版本冲突

**问题**：Spring Cloud Alibaba 2023 默认引入 Seata 2.0，与 Docker 部署的 Seata Server 1.7.0 不兼容，启动报错 `service.vgroupMapping.default_tx_group configuration item is required`。

**方案**：在父 POM 中统一管理 Seata 版本为 1.7.0，子模块手动引入 `seata-all` 和 `seata-spring-boot-starter` 覆盖传递依赖的 2.0 版本。同时在 `application.yml` 中直接配置事务分组映射，避免依赖 Nacos 配置中心读取失败。

## 作者

YuZhiTang(唐俊) - 微服务学习项目





## 创建 SQL 初始化脚本

~~~python
```sql
-- ==================== 用户服务数据库 ====================
CREATE DATABASE IF NOT EXISTS ecommerce_user DEFAULT CHARACTER SET utf8mb4;
USE ecommerce_user;

CREATE TABLE t_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(20),
    status TINYINT DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE undo_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    branch_id BIGINT NOT NULL,
    xid VARCHAR(128) NOT NULL,
    context VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB NOT NULL,
    log_status INT NOT NULL,
    log_created DATETIME NOT NULL,
    log_modified DATETIME NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE=InnoDB;

-- ==================== 商品服务数据库 ====================
CREATE DATABASE IF NOT EXISTS ecommerce_product DEFAULT CHARACTER SET utf8mb4;
USE ecommerce_product;

CREATE TABLE t_product (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    price DECIMAL(10,2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    category VARCHAR(50),
    status TINYINT DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE undo_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    branch_id BIGINT NOT NULL,
    xid VARCHAR(128) NOT NULL,
    context VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB NOT NULL,
    log_status INT NOT NULL,
    log_created DATETIME NOT NULL,
    log_modified DATETIME NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE=InnoDB;

-- ==================== 订单服务数据库 ====================
CREATE DATABASE IF NOT EXISTS ecommerce_order DEFAULT CHARACTER SET utf8mb4;
USE ecommerce_order;

CREATE TABLE t_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE undo_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    branch_id BIGINT NOT NULL,
    xid VARCHAR(128) NOT NULL,
    context VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB NOT NULL,
    log_status INT NOT NULL,
    log_created DATETIME NOT NULL,
    log_modified DATETIME NOT NULL,
    UNIQUE KEY ux_undo_log (xid, branch_id)
) ENGINE=InnoDB;

-- ==================== 测试数据 ====================
USE ecommerce_user;
INSERT INTO t_user (username, password, email, phone) VALUES
('zhangsan', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'zhangsan@test.com', '13800138000');

USE ecommerce_product;
INSERT INTO t_product (name, description, price, stock, category) VALUES
('iPhone 16', '最新款苹果手机', 5999.00, 100, '手机'),
('MacBook Pro', '苹果笔记本电脑', 12999.00, 50, '电脑'),
('AirPods Pro', '苹果降噪耳机', 1999.00, 200, '耳机');
~~~