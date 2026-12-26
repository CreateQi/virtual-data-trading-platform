package cn.gudeyou.controller;

import cn.gudeyou.service.VmqService;
import java.util.Map;
import javax.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class VmqController {
    private final VmqService service;

    public VmqController(VmqService service) { this.service = service; }

    @PostMapping({"/orders/{number}/alipay", "/orders/{number}/vmq"})
    public Map<String,Object> pay(@PathVariable String number, HttpSession session) {
        return service.payment(number, session, true);
    }

    @PostMapping({"/orders/{number}/alipay/status", "/orders/{number}/vmq/status"})
    public Map<String,Object> status(@PathVariable String number, HttpSession session) {
        return service.payment(number, session, false);
    }

    @GetMapping(value="/pay/vmq/notify", produces="text/plain")
    public String notifyPayment(@RequestParam String payId, @RequestParam String param, @RequestParam String type,
                                @RequestParam String price, @RequestParam String reallyPrice, @RequestParam String sign) {
        service.notifyPayment(payId, param, type, price, reallyPrice, sign);
        return "success";
    }
}
