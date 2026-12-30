# SpringBoot + RESTful 实践（整合 Kafka / Nacos / Redis）

## 项目说明

基于 `ycyin/spring-boot-restful-demo` 扩展，保留原有 H2、JPA、Swagger、Greeting 示例，并完成以下中间件接入：

- **Kafka**：同步确认发送消息、`@KafkaListener` 消费消息、查询最近消费记录；支持通过环境变量连接 SASL 认证集群（原仓库硬编码的地址和账号已移除）。
- **Nacos**：服务注册发现 + 配置中心（`spring.config.import` 方式，支持配置动态刷新；Nacos 不可用时使用本地兜底配置，不阻塞启动）。
- **Redis**：支持 **单节点（standalone）**、**Cluster**、**哨兵（sentinel）** 三种模式，通过 Spring Profile 切换，提供缓存读写和模式自检接口。
- 修复原项目 Gradle 6.3 与 Spring Boot 2.6.3 不兼容的问题，Wrapper 升级为 Gradle 6.9.4。
- 项目开启 `@EnableWebMvc`，保留原有统一响应体 `ResponseVO`、全局异常处理、参数校验和 Swagger。

### 技术栈

| 组件 | 版本 / 说明 |
| --- | --- |
| Spring Boot | 2.6.3 |
| Spring Cloud | 2021.0.1 |
| Spring Cloud Alibaba | 2021.0.1.0（Nacos Client 1.4.2） |
| Spring Kafka | 2.8.2（Kafka Client 3.0.0） |
| Spring Data Redis | 2.6.1（Lettuce 6.2.7 + commons-pool2） |
| 构建工具 | Gradle 6.9.4（Wrapper） |
| JDK | 8 |
| 数据库 | H2 内存数据库 |

## 快速开始

### 1. 环境要求

- JDK 8
- Docker 与 Docker Compose（可选，用于一键启动本地 Kafka / Nacos / Redis）

### 2. 启动本地中间件（可选）

仓库提供了 `docker-compose.yml`，包含 Kafka（KRaft 单节点）、Nacos 单机版、Redis 单节点、Redis Cluster（3 主 3 从）：

```bash
docker compose up -d
docker compose ps
```

Redis 哨兵模式使用单独的文件（1 主 1 从 2 哨兵，占用 6379/6380/26379/26380）：

```bash
# 先停掉单节点 Redis，避免 6379 端口冲突
docker compose stop redis-standalone
docker compose -f docker-compose.sentinel.yml up -d
```

> 哨兵 compose 通过 `host.docker.internal` 让宿主机应用可以访问 Sentinel 返回的 master 地址，适用于 Docker Desktop（Windows/macOS）或能解析 `host.docker.internal` 的 Linux 环境；也可以直接使用本机安装的 Redis/Sentinel 或已有集群，只需修改下方环境变量。
>
> Redis Cluster 示例镜像 `grokzen/redis-cluster` 通过 `IP=0.0.0.0` 让**宿主机上**运行的应用经 `127.0.0.1:7000-7005` 访问各节点；如果应用本身也运行在容器中，需要改用容器网络内可路由的集群公告地址，或直接连接已有集群。

不使用 Docker 时，只要准备好可访问的 Kafka、Nacos、Redis 并按下文修改连接参数即可。

### 3. 启动应用

```bash
# Linux / macOS
./gradlew bootRun

# Windows
gradlew.bat bootRun
```

默认**不激活任何中间件 Profile**，应用启动时不会连接 Kafka / Nacos / Redis。需要联调哪个组件，就通过 `SPRING_PROFILES_ACTIVE` 只开启对应 Profile：

```bash
# 只测试 Kafka
SPRING_PROFILES_ACTIVE=kafka ./gradlew bootRun

# 只测试 Nacos
SPRING_PROFILES_ACTIVE=nacos ./gradlew bootRun

# 只测试 Redis 单节点
SPRING_PROFILES_ACTIVE=redis-standalone ./gradlew bootRun

# 同时测试 Kafka + Nacos + Redis 单节点
SPRING_PROFILES_ACTIVE=kafka,nacos,redis-standalone ./gradlew bootRun
```

对应本机默认地址：

- Kafka：`127.0.0.1:9092`
- Nacos：`127.0.0.1:8848`
- Redis：`127.0.0.1:6379`

启动后访问：

- Swagger：<http://localhost:8081/swagger-ui/index.html>
- H2 Console：<http://localhost:8081/h2-console/>
- Nacos 控制台：<http://localhost:8848/nacos>（默认账号密码 `nacos` / `nacos`）

> 即使开启 Profile 后 Kafka / Nacos / Redis 暂时没有启动，应用也可以启动；调用对应接口时会返回明确的失败信息。Kafka 消费者会周期性重连并打印 WARN 日志。

## 配置说明

| 文件 | 作用 |
| --- | --- |
| `application.yml` | 应用名、Swagger、H2、JPA、本地兜底配置（默认关闭 Nacos 自动连接） |
| `application-kafka.yml` | Kafka 地址、序列化器、消费组、Topic、发送超时等 |
| `application-kafka-sasl.yml` | Kafka SASL 认证配置（按需激活 `kafka-sasl` Profile） |
| `application-nacos.yml` | Nacos 服务发现、配置中心、`spring.config.import` |
| `application-redis-standalone.yml` | Redis 单节点模式 |
| `application-redis-cluster.yml` | Redis Cluster 模式 |
| `application-redis-sentinel.yml` | Redis 哨兵模式 |

### 切换 Redis 模式

Redis 三种模式**只能同时激活一个**，切换时同时保留 `kafka`、`nacos`（如果不需要可去掉）：

```bash
# 单节点
SPRING_PROFILES_ACTIVE=kafka,nacos,redis-standalone ./gradlew bootRun

# Cluster
SPRING_PROFILES_ACTIVE=kafka,nacos,redis-cluster ./gradlew bootRun

# 哨兵
SPRING_PROFILES_ACTIVE=kafka,nacos,redis-sentinel ./gradlew bootRun
```

Windows PowerShell：

```powershell
$env:SPRING_PROFILES_ACTIVE = 'kafka,nacos,redis-cluster'
.\gradlew.bat bootRun
```

也可以直接传启动参数：`java -jar build/libs/spring-boot-restful-demo-1.0.jar --spring.profiles.active=kafka,nacos,redis-cluster`。

三种模式的默认连接参数：

| 模式 | 默认配置 |
| --- | --- |
| 单节点 `redis-standalone` | `127.0.0.1:6379`，database `0`，无密码 |
| Cluster `redis-cluster` | `127.0.0.1:7000` ~ `127.0.0.1:7005`，`max-redirects=3`，无密码 |
| 哨兵 `redis-sentinel` | master 名 `mymaster`，哨兵 `127.0.0.1:26379,127.0.0.1:26380`，无密码 |

### 环境变量

**Kafka**

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `KAFKA_BOOTSTRAP_SERVERS` | `127.0.0.1:9092` | Broker 地址，多个用逗号分隔 |
| `KAFKA_TOPIC` | `TOPIC_Y` | 发送和监听的 Topic |
| `KAFKA_CONSUMER_GROUP` | `webGroup` | 消费组 |
| `KAFKA_SEND_TIMEOUT_MS` | `5000` | 发送消息同步等待 broker 确认的超时时间（毫秒） |
| `KAFKA_LISTENER_AUTO_STARTUP` | `true` | 是否自动启动 `@KafkaListener` 消费容器 |
| `KAFKA_ACKS` | `all` | 生产者 acks |
| `KAFKA_RETRIES` | `3` | 生产者重试次数 |

Kafka 开启 SASL 时，在 Profile 中追加 `kafka-sasl`，并设置：

| 环境变量 | 示例 |
| --- | --- |
| `KAFKA_SECURITY_PROTOCOL` | `SASL_PLAINTEXT` 或 `SASL_SSL` |
| `KAFKA_SASL_MECHANISM` | `SCRAM-SHA-512`、`PLAIN` 等 |
| `KAFKA_SASL_JAAS_CONFIG` | `org.apache.kafka.common.security.scram.ScramLoginModule required username="xxx" password="xxx";` |

**Nacos**

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `NACOS_SERVER_ADDR` | `127.0.0.1:8848` | Nacos 地址 |
| `NACOS_USERNAME` | `nacos` | 用户名 |
| `NACOS_PASSWORD` | `nacos` | 密码 |
| `NACOS_NAMESPACE` | 空 | 命名空间 ID |
| `NACOS_CONFIG_GROUP` | `DEFAULT_GROUP` | 配置分组 |
| `NACOS_DISCOVERY_GROUP` | `DEFAULT_GROUP` | 服务发现分组 |
| `NACOS_CONFIG_ENABLED` | `true` | 是否启用配置中心 |
| `NACOS_DISCOVERY_ENABLED` | `true` | 是否启用服务注册发现 |
| `NACOS_DISCOVERY_FAIL_FAST` | `false` | 注册失败是否阻止启动 |

**Redis**

| 环境变量 | 适用模式 | 默认值 |
| --- | --- | --- |
| `REDIS_HOST` / `REDIS_PORT` | 单节点 | `127.0.0.1` / `6379` |
| `REDIS_DATABASE` | 单节点、哨兵 | `0` |
| `REDIS_PASSWORD` | 全部（数据节点密码） | 空 |
| `REDIS_CLUSTER_NODES` | Cluster | `127.0.0.1:7000,...,127.0.0.1:7005` |
| `REDIS_SENTINEL_MASTER` | 哨兵 | `mymaster` |
| `REDIS_SENTINEL_NODES` | 哨兵 | `127.0.0.1:26379,127.0.0.1:26380` |
| `REDIS_SENTINEL_PASSWORD` | 哨兵（哨兵节点自身密码） | 空 |

### Nacos 配置中心验证

1. 启动后在 Nacos 控制台新建配置：
   - Data ID：`spring-boot-restful-demo.yaml`
   - Group：`DEFAULT_GROUP`
   - 配置格式：YAML
   - 配置内容：

     ```yaml
     demo:
       nacos:
         message: hello from nacos
     ```

2. 调用 `GET /nacos/config`，`message` 返回 `hello from nacos`（未创建配置时为本地兜底值 `local-fallback`）。
3. 在 Nacos 控制台修改 `demo.nacos.message` 并发布，无需重启应用，再次调用 `GET /nacos/config` 即可看到新值（由 `@RefreshScope` 动态刷新）。

`spring.config.import` 使用 `optional:nacos:...`，因此 Nacos 不可用或配置不存在时不会阻止启动。

## 接口说明

所有接口返回统一结构：`{"code": 200, "msg": "操作成功", "data": ...}`；失败时 `code` 为 500（或参数校验 400），`msg` 为失败原因。

### Kafka

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/send/{input}` | 保留原项目接口，发送消息并返回 topic、partition、offset |
| POST | `/kafka/messages` | JSON 请求体 `{"message":"hello"}` 发送消息 |
| GET | `/kafka/messages` | 查看当前实例最近消费到的消息（最多 100 条）和累计消费数量 |
| GET | `/kafka/listener` | 查看监听器 ID 与 Topic |

```bash
curl -X POST http://localhost:8081/kafka/messages \
  -H "Content-Type: application/json" \
  -d '{"message":"hello kafka"}'

# 稍等片刻，查看消费者收到的消息
curl http://localhost:8081/kafka/messages
```

### Nacos

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/nacos/config` | 查看当前配置中心开关、dataId、group 以及动态属性 `message` |
| GET | `/nacos/discovery` | 查看服务发现开关、Nacos 中已注册服务列表及当前服务实例列表 |

### Redis

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/redis/info` | 查看当前生效的 Redis 模式与连接参数（不会真正连接 Redis） |
| GET | `/redis/ping` | 执行 PING，验证 Redis 是否可连接，正常返回 `PONG` |
| POST | `/redis/cache` | 写入缓存，JSON：`{"key":"demo:greeting","value":"hello redis","ttlSeconds":60}`，`ttlSeconds` 可不传 |
| GET | `/redis/cache/{key}` | 读取缓存，返回 `exists`、`value` 和剩余 `ttlSeconds`（-1 表示永不过期） |
| DELETE | `/redis/cache/{key}` | 删除缓存，返回 `deleted` |

```bash
# 确认当前模式
curl http://localhost:8081/redis/info

# 连通性检查
curl http://localhost:8081/redis/ping

# 写入（60 秒过期）
curl -X POST http://localhost:8081/redis/cache \
  -H "Content-Type: application/json" \
  -d '{"key":"demo:greeting","value":"hello redis","ttlSeconds":60}'

# 读取 / 删除
curl http://localhost:8081/redis/cache/demo:greeting
curl -X DELETE http://localhost:8081/redis/cache/demo:greeting
```

## 测试

```bash
./gradlew test
```

测试使用 `test` Profile（`src/test/resources/application-test.yml`），不依赖外部中间件：

- 上下文启动测试及 Nacos 配置/服务发现接口测试；
- Redis 单节点、Cluster、哨兵三种 Profile 的连接工厂配置测试（校验实际生成的 host/port、nodes、master 等）；
- Redis 缓存服务、Kafka 消息服务的单元测试（Mockito）。

### 真实中间件联调记录

本项目已在本地使用真实进程完成端到端验证（端口均为默认配置）：

- **Kafka 3.6.2（ZooKeeper 模式）**：`POST /kafka/messages`、`GET /send/{input}` 发送成功并返回分区/offset；`@KafkaListener` 在 1 秒内消费到全部消息，`GET /kafka/messages` 可查到记录；参数校验失败返回 `code=400`。
- **Nacos 2.5.5 单机**：未发布配置时 `/nacos/config` 使用本地兜底值；通过 Nacos OpenAPI 发布及修改 `spring-boot-restful-demo.yaml` 后，`/nacos/config` 均在 1 秒左右自动刷新为新值；服务注册成功，`/nacos/discovery` 可查到服务列表与实例。
- **Redis 5.0.14.1**：单节点、3 主 3 从 Cluster、1 主 1 从 2 哨兵三种模式的 `PING`、缓存写入/读取/删除、TTL 均验证通过；哨兵模式下杀掉主节点后，Sentinel 约 1 秒完成主从切换，应用自动恢复读写且故障前写入的数据仍可读取。

> 仓库中的 `docker-compose*.yml` 仅作为本地一键启动示例，当前环境没有 Docker，未实际执行验证。

## 实现要点

- **Redis**：由 Spring Boot 自动配置根据属性创建 `LettuceConnectionFactory`，三种模式仅在对应 Profile 中设置 `spring.redis.*`，无需手写连接工厂；`/redis/info` 会从 `LettuceConnectionFactory` 读取实际生效的配置，避免“Profile 写错但以为已切换”的情况。另外，项目将 Spring Boot 2.6.3 默认管理的 Lettuce 6.1.6 升级为 6.2.7：6.1.6 在 Cluster 模式下用 `Properties.load` 解析 Redis `INFO`，遇到 Windows 版 Redis 返回的 `C:\...` 路径会抛出 `Malformed \uxxxx encoding`；6.2.7 改为正则解析，兼容 Java 8 与 Spring Data Redis 2.6.x。
- **Kafka**：`KafkaMessageService.send` 通过 `KafkaTemplate.send(...).get(timeout)` 同步等待 broker 确认；监听器将消息缓存在内存中供接口查询；发送失败会转换成 `ApiException` 并返回可读原因。
- **Nacos**：`NacosDemoProperties` 使用 `@RefreshScope + @ConfigurationProperties` 绑定 `demo.nacos.*`，Nacos 发布配置后自动重新绑定。

## 参考

- [SpringBoot三招组合拳，手把手教你打出优雅的后端接口](https://mp.weixin.qq.com/s/kwf-NCTdS5pRBuBa4hKM0A)
- [SpringBoot, controller return data through ResponseBodyAdvice occur an error (class can't cast to string)](https://stackoverflow.com/questions/51828879/springboot-controller-return-data-through-responsebodyadvice-occur-an-error-class-cant-cast-to-string)
- [ControllerAdvice ResponseBodyAdvice failed to enclose a String response](https://stackoverflow.com/questions/44121648/controlleradvice-responsebodyadvice-failed-to-enclose-a-string-response)
- [Spring Cloud Alibaba Nacos 配置中心](https://github.com/alibaba/spring-cloud-alibaba)
