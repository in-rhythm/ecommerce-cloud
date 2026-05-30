package com.ecommerce.user;  // 包名：公司域名倒写.项目名.模块名

// ===== 下面三个是Spring Boot启动类的标配 =====
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// ===== 这是微服务新增的注解 =====
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 用户服务启动类
 *
 * 注解解释：
 *
 * @SpringBootApplication：
 *   这是Spring Boot项目的标配注解，它是一个组合注解，包含了3个注解：
 *   1. @SpringBootConfiguration：标识这是一个配置类
 *   2. @EnableAutoConfiguration：开启自动配置（Spring Boot最核心的功能）
 *      - 根据你引入的依赖，自动配置相关组件
 *      - 比如引入了spring-boot-starter-web，就自动配置Spring MVC和Tomcat
 *      - 引入了nacos-discovery，就自动配置Nacos客户端
 *   3. @ComponentScan：扫描当前包及其子包下的@Component、@Service、@Controller等注解
 *
 * @EnableDiscoveryClient：
 *   开启"服务发现客户端"功能
 *   注意：这个注解名字里没有Nacos，因为Spring Cloud设计了一套统一的服务发现抽象
 *   不管底层是Nacos、Eureka还是Consul，都用这个注解
 *
 *   它的作用：
 *   1. 启动时：将当前服务注册到Nacos
 *   2. 运行时：定期发送心跳维持注册
 *   3. 获取其他服务列表：从Nacos拉取所有注册的服务信息，缓存到本地
 *
 *   补充：在Spring Cloud 2021.0.0之后，这个注解可以省略（自动开启）
 *   但我们写出来，代码意图更明确，面试时能讲清楚
 */
@SpringBootApplication(scanBasePackages = "com.ecommerce")
@EnableDiscoveryClient
public class UserApplication {

    public static void main(String[] args) {
        // SpringApplication.run()：启动Spring Boot应用
        // 参数1：启动类本身
        // 参数2：命令行参数
        // 这个方法做了很多事：
        //   1. 创建Spring容器
        //   2. 启动内嵌Tomcat
        //   3. 扫描并加载所有Bean
        //   4. 自动配置Nacos客户端
        //   5. 向Nacos注册服务
        //   6. 启动完成，等待请求
        SpringApplication.run(UserApplication.class, args);

    }
}