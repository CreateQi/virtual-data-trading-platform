# V免签前端
使用 Vue 3。安装依赖后执行 `npm run serve`，浏览器打开 http://localhost:5502 。开发代理默认连接本机 8081 端口的 Vmq，可用 VMQ_BACKEND 修改目标地址。Vmq 开发环境使用 SPRING_ACTIVE=dev。

执行 `npm run build` 后，将 dist 部署到独立站点根目录。以下 Nginx 配置示例使用 Vmq 当前生产配置的 21001 端口：
```nginx
location /vmq-api/ {
    proxy_pass http://127.0.0.1:21001/;
}
location ~ ^/(appHeart|appPush|createOrder|getOrder|checkOrder|closeOrder|getState)$ {
    proxy_pass http://127.0.0.1:21001;
}
location / {
    try_files $uri $uri/ /index.html;
}
```
在 Vmq 进程配置 VMQ_WEB_BASE_URL 为浏览器可访问的前端站点地址（含协议，无尾斜杠）。下单的 isHtml=1 模式跳转至此前端，isHtml=0 继续返回 JSON。监控端通过同一公网域名访问 appHeart 和 appPush。管理员会话由同源 /vmq-api/ 代理传递。
