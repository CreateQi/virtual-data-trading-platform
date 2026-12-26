# GOOD游戏素材库 · 虚拟资料自动发货系统

GOOD游戏素材库是一套可自行部署的**虚拟资料自动发货系统**。项目以游戏视频素材为例，适用于各类通过网盘链接和提取码交付的虚拟资料，例如电子书、学习资料、课程视频、设计模板、摄影素材和源码压缩包。

发布资料时，在后台填写商品介绍、价格、百度网盘链接和提取码即可。用户扫码付款后，系统确认到账并自动展示领取信息。只要资料仍在架，用户就可以从会员中心再次领取。原文件由网盘托管，无需上传到网站服务器。

**个人开发者无需直接对接微信支付或支付宝的官方商户 API。** 项目通过 V 免签（Vmq）使用收款码和 Android 监控端匹配订单。V 免签支持微信和支付宝收款码，当前网站结算页仅开放微信支付。

[界面预览](#界面预览) · [主要功能](#主要功能) · [项目结构](#项目结构) · [本地启动](#本地启动) · [邮箱验证码](#邮箱验证码) · [收款与自动发货](#收款与自动发货) · [部署说明](#部署说明) · [个人捐赠](#个人捐赠)

## 界面预览

[用户端](#用户端) · [运营后台](#运营后台) · [支付后台](#支付后台)

### 用户端

在素材库首页按分类或关键词查找资料，直接查看封面和价格。

![素材库首页，展示分类统计、搜索筛选、素材封面和单片价格](docs/images/library.png)

### 运营后台

管理员登录后可以发布素材、调整分类顺序、管理会员和查询订单。下图使用项目初始化时创建的默认账号和密码，首次登录后请立即修改密码。

![GOOD游戏素材库运营后台的管理员初始登录页面](docs/images/admin-login.png)

### 支付后台

V 免签首页展示今日订单总数、成功订单数、关闭订单数和收款金额，也可以查看累计订单和收款数据。左侧菜单提供收款码配置、监控端设置和订单查询入口。

![V 免签支付后台首页，展示订单与收款统计](docs/images/vmq-dashboard.png)

## 主要功能

| 模块 | 功能 |
| --- | --- |
| 素材库 | 按分类筛选、搜索游戏或素材名称，浏览最近更新、编辑推荐和热门素材。详情页支持预览图放大和上一篇、下一篇导航。 |
| 账号与订单 | 邮箱验证码注册、登录和找回密码。在会员中心查看订单、继续付款或再次领取已购素材。 |
| 素材交付 | 已购买该素材的用户和有效期内的会员可领取已上架素材。领取页支持复制链接和提取码、生成二维码或打开百度网盘。 |
| 运营后台 | 管理素材上下架、定价、游戏分类排序、用户与会员、支付订单和访问统计。可配置站点 Logo、邮箱限制、客服信息、用户协议和免责声明。 |
| 支付后台 | 查看当日和累计收款数据，配置监控端、订单有效期和收款码，按状态查询订单并处理补单。 |

## 项目结构

| 目录 | 用途 | 技术栈 | 本地地址 |
| --- | --- | --- | --- |
| [gudeyou-web](gudeyou-web/) | 用户端 | Vue 3、Element Plus | [localhost:5500](http://localhost:5500/) |
| [gudeyou-admin](gudeyou-admin/) | 运营后台 | Vue 3、Element Plus | [localhost:5501](http://localhost:5501/) |
| [gudeyou-java](gudeyou-java/) | 素材、账号、订单和交付接口 | Spring Boot 2.7、MyBatis-Plus、MySQL | `localhost:8080` |
| [vmq-web](vmq-web/) | V 免签支付后台 | Vue 3、Element Plus | [localhost:5502](http://localhost:5502/) |
| [Vmq](Vmq/) | 支付订单、收款匹配和异步通知 | Spring Boot 2.1、Spring Data JPA、MySQL | `localhost:8081` |

支付服务基于 [szvone/Vmq](https://github.com/szvone/Vmq) 改造。本项目使用 MySQL 存储支付数据，并将支付管理界面拆分为独立的 Vue 3 应用。

## 本地启动

只想体验资料浏览时，启动用户端和业务后端即可，无需配置邮箱或支付服务。

准备 JDK 8、Maven 3、MySQL 8、Node.js 和 npm。以下示例使用 PowerShell，每个服务在独立终端中从仓库根目录启动。两个 Java 服务默认使用 `dev` 环境。

### 1. 创建业务数据库

在本地 MySQL 中执行以下 SQL，给业务账号授予该库的建表、修改表结构和读写权限。

```sql
CREATE DATABASE IF NOT EXISTS gudeyou CHARACTER SET utf8mb4;
```

### 2. 启动业务后端

将示例账号和密码替换为本机的数据库凭据。图片目录需要可写。

```powershell
Set-Location .\gudeyou-java
$env:GUDEYOU_DB_URL = 'jdbc:mysql://127.0.0.1:3306/gudeyou?serverTimezone=GMT%2B8&characterEncoding=UTF-8'
$env:GUDEYOU_DB_USER = 'your_db_user'
$env:GUDEYOU_DB_PASSWORD = 'your_db_password'
$env:GUDEYOU_IMAGES_DIRECTORY = Join-Path $PWD 'img'
mvn spring-boot:run
```

服务启动时会执行 [schema.sql](gudeyou-java/src/main/resources/schema.sql) 初始化业务表。启动后访问 [分类接口](http://localhost:8080/api/categories)，新库没有分类时可以返回空列表。

### 3. 导入示例素材（可选）

在 MySQL 客户端中，用同一个连接完整执行 [test-game-categories.sql](gudeyou-java/sql/test-game-categories.sql)。脚本指定了 `USE gudeyou`，请在测试库中运行。如果使用其他库名，先修改这行。

脚本提供 18 个游戏分类和对应的示例素材，可用于测试筛选、搜索和详情页。示例网盘地址仅用于演示，截图中的封面和视频原文件不随脚本提供。

### 4. 启动用户端

```powershell
Set-Location .\gudeyou-web
npm ci
npm run serve
```

打开 [素材库首页](http://localhost:5500/)。导入示例数据后，可以搜索「钟楼密室」，打开详情页，再点击「获取链接」验证未登录时的登录跳转。

### 5. 发布自己的素材（可选）

```powershell
Set-Location .\gudeyou-admin
npm ci
npm run serve
```

打开 [运营后台](http://localhost:5501/)。业务后端首次启动时会创建管理员账号，初始化逻辑见 [AdminLoginService.run](gudeyou-java/src/main/java/cn/gudeyou/service/AdminLoginService.java)。

> 运营后台（`gudeyou-admin`）的管理员默认密码为 `123456`。请在首次登录后立即通过「修改密码」更换默认密码，再将后台开放到公网。

1. 在「游戏分类」中添加分类。排序值越大，分类在首页统计栏中越靠前。
2. 在「视频素材」中新建素材，填写游戏名、标题、价格、网盘链接和提取码，上传封面与预览图。
3. 将素材上架，回到用户端按标题搜索，检查价格、分类和预览图。

## 邮箱验证码

注册和找回密码需要可用的 SMTP 账号。在启动 `gudeyou-java` 的终端中配置以下环境变量，修改后重启该服务。

| 用途 | 服务器与端口 | 发件账号与授权码 |
| --- | --- | --- |
| 主邮箱 | `SMTP_HOST` 默认 `smtp.qq.com`，`SMTP_PORT` 默认 `587`，使用 STARTTLS | `SMTP_USER`、`SMTP_PASSWORD` |
| 备用邮箱（可选） | `SMTP_HOST1` 默认 `smtp.163.com`，端口 `465`，使用 SSL | `SMTP_USER1`、`SMTP_PASSWORD1` |

主邮箱认证失败时，系统会暂停使用主邮箱 3 分钟。如果已配置可用的备用邮箱，系统会尝试用它发送验证码。

## 收款与自动发货

以当前开放的微信扫码支付为例，自动发货流程分为三步。

1. **用户下单**。业务后端向 V 免签创建订单，支付页展示微信收款码、实际应付金额和倒计时。
2. **匹配到账通知**。Android 监控端将收到的到账通知上报给 V 免签。V 免签按收款渠道和实际金额匹配订单，再通知业务后端。
3. **自动发货**。业务后端核对签名、订单和金额，确认付款后开放领取权限。支付页轮询到付款成功后，自动跳转至展示网盘链接和提取码的领取页。

自动发货依赖监控端正常接收并上报收款通知。请保持监控端在线，并确保已授予通知读取权限。若到账后订单仍未更新，请先核实收款记录，再在支付后台处理补单。

### 启动支付服务

在 MySQL 中执行 `CREATE DATABASE IF NOT EXISTS vmq CHARACTER SET utf8mb4;`，然后在单独的终端中启动 V 免签。首次启动时，JPA 会在该库中创建所需的表。

```powershell
Set-Location .\Vmq
$env:VMQ_DB_URL = 'jdbc:mysql://127.0.0.1:3306/vmq?serverTimezone=GMT%2B8&characterEncoding=UTF-8'
$env:VMQ_DB_USER = 'your_vmq_user'
$env:VMQ_DB_PASSWORD = 'your_vmq_password'
mvn spring-boot:run
```

另开终端启动支付后台。

```powershell
Set-Location .\vmq-web
npm ci
npm run serve
```

### 连接业务后端与支付服务

1. 打开 [支付后台](http://localhost:5502/)，首次登录信息见 [MyApplicationRunner](Vmq/src/main/java/com/vone/mq/utils/MyApplicationRunner.java)。在「系统设置」中修改初始密码，设置独立的通讯密钥和订单有效期，上传微信收款码。
2. 在「监控端设置」中连接 [V 免签 Android 监控端](https://github.com/szvone/VmqApk)。手机需要能访问支付服务，手机上的 `127.0.0.1` 指向手机自身。
3. 在 `gudeyou-java` 的开发环境中设置下表变量并重启业务后端。示例地址适用于两个 Java 服务运行在同一台机器的情况。

| 变量 | 本地示例 | 用途 |
| --- | --- | --- |
| `VMQ_BASE_URL` | `http://127.0.0.1:8081` | 业务后端访问 V 免签服务的地址 |
| `VMQ_KEY` | 自行生成的通讯密钥 | 必须与支付后台「通讯密钥」一致 |
| `VMQ_NOTIFY_URL` | `http://127.0.0.1:8080/api/pay/vmq/notify` | V 免签能访问的业务后端异步通知接口 |

同一时间有多笔相同金额的订单时，实际应付金额可能与标价不同。请按支付页显示的金额付款。排查已付款但未跳转的问题时，先核对支付后台订单状态和异步通知地址，再检查会员中心的订单状态。

## 部署说明

- **后端**　分别在 `gudeyou-java` 和 `Vmq` 目录执行 `mvn clean package`，使用 `java -jar` 启动各自 `target` 目录中的应用 JAR。如需跳过测试，可用 `mvn clean package -DskipTests`。设置 `SPRING_ACTIVE=prod` 启用生产配置。当前业务后端和支付服务的生产端口分别为 `21000` 和 `21001`。
- **前端**　在所需的前端目录中分别执行 `npm ci` 和 `npm run build`，将各自的 `dist` 部署到独立站点。用户端和运营后台需将 `/api/` 代理到业务后端并保留路径前缀。支付后台的代理规则见 [vmq-web 部署示例](vmq-web/README.md)。
- **配置与数据**　上线前核对两个后端的 `application-prod.properties`，尤其是数据库连接、支付回调地址和图片目录。请持久化并备份 MySQL 数据和上传图片目录。
- **公开仓库**　提交前清除配置文件、初始化代码和 Git 历史中的真实凭据。请勿提交本地邮件配置、数据库备份、用户上传文件或真实订单截图。

## 个人捐赠

如果这个项目帮到了你，欢迎点一个 Star，或通过微信自愿支持作者的开发和维护。捐赠与站内素材购买无关，不会创建订单或开通会员。

<p align="center">
  <img src="docs/images/wechat-donation.png" width="300" alt="作者个人微信收款码，用于自愿捐赠">
</p>
