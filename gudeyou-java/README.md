# GOOD游戏素材库项目运行配置

Java 8、Maven、Spring Boot 2.7.18、MySQL 8。用户前台 gudeyou-web 与管理后台 gudeyou-admin 独立运行，共用本 Java 服务。开发服务器将同源请求 `/api` 转发到 8080，部署时也需要将该路径转发给 Java 服务，并为 Vue 页面启用 history 回退。

## 本地启动

1. 准备好名为 `gudeyou` 的数据库，配置以下环境变量。首次启动时后端通过 `schema.sql` 创建以 `gd_` 开头的表。数据库账号需要建表、更新表结构与读写权限。
2. 在 `gudeyou-java` 下执行 `mvn spring-boot:run`。分别在 `gudeyou-web` 和 `gudeyou-admin` 下执行 `npm install` 和 `npm run serve`。
3. 打开 `http://localhost:5501/`，使用默认管理员 gudeyouLove 和初始密码 123456 登录。先创建分类，再录入素材并勾选“已上架”，然后创建在售会员套餐。
4. 在 `http://localhost:5500/` 注册用户。开发环境可由管理员在“用户与会员”中延长会员有效期，验证链接交付。支付流程需要微信商户配置。

| 环境变量 | 用途 |
|---|---|
| GUDEYOU_DB_PASSWORD | 环境说明中数据库账号的密码 |
| GUDEYOU_DB_USER、GUDEYOU_DB_URL | 可覆盖默认账号和 gudeyou 数据库地址 |
| SMTP_HOST、SMTP_PORT、SMTP_USER、SMTP_PASSWORD | 注册邮箱验证码和找回密码，默认端口 587，使用 STARTTLS，发件人为 SMTP_USER |
| WECHAT_APP_ID、WECHAT_MERCHANT_ID | 微信支付应用 ID 和商户号 |
| WECHAT_SERIAL、WECHAT_PRIVATE_KEY_PATH | 商户证书序列号及 Java 服务可读取的商户 PEM 私钥文件路径 |
| WECHAT_API_V3_KEY | 微信支付 API v3 密钥 |
| WECHAT_NOTIFY_URL | 公网 HTTPS 地址，路径为 /api/pay/notify |

## 会员交付

订单保存下单时的金额和套餐天数。微信 Native 支付生成二维码；验签回调或后台向微信查单确认成功后，在同一数据库事务中更新订单、会员有效期和开通记录。已有会员从当前到期时间续期。前台“查询支付结果”读取本地订单状态，管理员可通过“向微信查单”处理回调延迟。

列表、搜索和素材详情只返回公开字段。每次领取都会检查登录状态、当前会员有效期和素材上架状态。到期后系统会停止向该账号提供链接；用户已保存的百度网盘分享链接仍由百度网盘控制。

## 素材图片

管理端默认端口 5501。“访问用户端”默认指向 5500，可在构建管理端时通过 VUE_APP_STOREFRONT_URL 设置用户站点地址。两个前端部署时都需要代理 /api 到同一后端。

管理员和编辑可向 POST /api/admin/images 提交 multipart/form-data，文件字段名为 file。成功响应形如 {"id":"32位随机十六进制ID"}。GET /api/images/{id} 返回图片内容。图片保存在 gudeyou-java/img/yyyy-MM-dd/ 文件夹，按上海时区归档，文件名由 ID 和图片实际格式确定。从其他目录启动打包后的服务时，请将工作目录设置到后端项目目录。

保存素材时传 cover_id 和 detail_images，后者为有序 ID 数组。gd_material.cover 保存新封面的 ID，原有 HTTPS 封面继续可读；gd_material.detail_images 使用英文逗号连接详情图片 ID。列表和详情接口均返回 cover_id、可直接显示的 cover 地址和 detail_images 数组；没有详情图时返回 []。启动时 schema.sql 自动补齐旧表的详情图片列。备份或迁移时应同时保留数据库和 img 目录。

管理员账号存储在 gd_admin 表中，密码使用 BCrypt 哈希。首次启动初始化默认账号，已有账号的密码不会被覆盖。角色 ADMIN 拥有管理权限，EDITOR 可维护素材和分类。管理端通过一次性登录挑战和 RSA-OAEP（SHA-256）提交密码，部署时使用 HTTPS 保护公钥和会话；本地开发可使用 localhost。
