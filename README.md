# spring-security-demo

用一个小应用演示 Spring Security 的几种常见认证和授权方式。

- Java 25（LTS）
- Spring Boot 4.2.1、Spring Security 7.2
- Maven 3.6.3 或更高版本

## 运行

```bash
mvn spring-boot:run
```

也可以打包后运行：

```bash
mvn package
```

```bash
java -jar target/spring-security-demo-0.0.1-SNAPSHOT.jar
```

启动后访问 <http://localhost:8080>。

| 账号 | 角色 | 默认密码 | 覆盖密码的环境变量 |
|---|---|---|---|
| `user` | USER | `password` | `DEMO_USER_PASSWORD` |
| `admin` | USER、ADMIN | `password` | `DEMO_ADMIN_PASSWORD` |

## 三条过滤器链

不同的客户端需要不同的认证方式，所以 `WebSecurityConfig` 里配置了三条 `SecurityFilterChain`。请求由第一条匹配的链处理。

| 路径 | 认证方式 | 会话 |
|---|---|---|
| `/api/token` | HTTP Basic | 无 |
| `/api/**` | JWT Bearer token | 无 |
| 其他 | 表单登录、一次性令牌 | 有 |

## 示例 1：JWT 接口

先用账号密码换取 token，有效期 15 分钟：

```bash
curl -u user:password -X POST http://localhost:8080/api/token
```

再带上返回的 `access_token` 访问接口：

```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/time
```

| 接口 | 谁能访问 | 在哪里控制 |
|---|---|---|
| `GET /api/time` | 任何有效 token | 过滤器链 |
| `GET /api/secret` | ADMIN | 过滤器链，按 URL |
| `GET /api/users/{username}` | 本人或 ADMIN | `UserProfileService` 上的 `@PreAuthorize` |

没有有效 token 返回 401，身份有效但权限不够返回 403。

## 示例 2：多因素认证（Spring Security 7 新功能）

`/admin` 同时要求 ADMIN 角色、密码和一次性令牌：

1. 打开 <http://localhost:8080/admin>，用 `admin` 的密码登录。
2. 页面会跳转到登录页，要求提供第二个因素。点击发送令牌。
3. 令牌会打印在应用日志里（`One-time token (demo only)`），把它填进页面。

每通过一种认证，用户就多一个 `FACTOR_*` 权限，例如 `FACTOR_PASSWORD`、`FACTOR_OTT`，在首页可以看到。

## 不要直接用于生产

- 账号保存在内存里，并且有默认密码。
- 一次性令牌写进了日志，真实系统应该用邮件或短信发送。
- JWT 签名密钥在启动时生成，重启后旧 token 会失效，多实例部署时也不能互认。真实系统应该使用独立的授权服务器，并配置 `spring.security.oauth2.resourceserver.jwt.issuer-uri`。

## 测试

```bash
mvn test
```
