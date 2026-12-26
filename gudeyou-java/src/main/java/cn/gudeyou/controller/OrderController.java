package cn.gudeyou.controller;

import cn.gudeyou.service.OrderService;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import javax.servlet.http.HttpSession;

@RestController
@RequestMapping("/api")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) { this.service = service; }

    @PostMapping("/orders")
    public Map<String,Object> create(@RequestBody Map<String,String>b,HttpSession s) {
        return service.create(b, s);
    }

    @PostMapping("/video-orders")
    public Map<String,Object> video(@RequestBody Map<String,String>b,HttpSession session) {
        return service.video(b, session);
    }

    @GetMapping("/orders/{number}")
    public Map<String,Object> detail(@PathVariable String number,HttpSession s) {
        return service.detail(number, s);
    }
}
