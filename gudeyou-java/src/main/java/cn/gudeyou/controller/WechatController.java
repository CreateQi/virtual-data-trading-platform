package cn.gudeyou.controller;

import cn.gudeyou.service.WechatService;
import cn.gudeyou.service.OrderService;
import cn.gudeyou.service.VmqService;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import javax.servlet.http.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api")
public class WechatController {
    private final WechatService service;

    private final OrderService orders;
    private final VmqService vmq;

    public WechatController(WechatService service, OrderService orders, VmqService vmq) {
        this.service = service;
        this.orders = orders;
        this.vmq = vmq;
    }

    @PostMapping("/orders/{number}/pay")
    public Map<String,?> pay(@PathVariable String number,HttpSession s) {
        if (orders.detail(number,s).get("material_id") != null) return vmq.payment(number,s,true);
        return service.pay(number, s);
    }

    @PostMapping("/pay/notify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void notifyPayment(@RequestBody String body,HttpServletRequest req) {
        service.notifyPayment(body, req);
    }

    @PostMapping("/admin/orders/{number}/reconcile")
    public Map<String,String> reconcile(@PathVariable String number) {
        return service.reconcile(number);
    }
}
