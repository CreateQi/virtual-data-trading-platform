package cn.gudeyou.config;

import cn.gudeyou.controller.ManagementController;
import cn.gudeyou.controller.WechatController;
import cn.gudeyou.service.Store;

import javax.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.config.annotation.*;

@Component
class Access implements WebMvcConfigurer, HandlerInterceptor {
    public void addInterceptors(InterceptorRegistry registry) { registry.addInterceptor(this).addPathPatterns("/api/**"); }
    public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler) {
        res.setHeader("Cache-Control","no-store");
        if (!(handler instanceof HandlerMethod)) return true;
        HandlerMethod method=(HandlerMethod)handler;
        boolean notification=WechatController.class.isAssignableFrom(method.getBeanType()) && "notifyPayment".equals(method.getMethod().getName());
        if (!"GET".equals(req.getMethod()) && !notification
                && !"web".equals(req.getHeader("X-Gudeyou-Client"))) throw Store.error(403,"请求无效");
        boolean adminAction=ManagementController.class.isAssignableFrom(method.getBeanType()) ||
                (WechatController.class.isAssignableFrom(method.getBeanType()) && "reconcile".equals(method.getMethod().getName()));
        if (adminAction
                && !Boolean.TRUE.equals(req.getSession().getAttribute("admin"))) throw Store.error(403,"请登录管理后台");
        if (adminAction && Boolean.TRUE.equals(req.getSession().getAttribute("editorOnly")) &&
                !java.util.Arrays.asList("materials","material","category","upload").contains(method.getMethod().getName()))
            throw Store.error(403,"此操作需要管理员权限");
        return true;
    }
}
