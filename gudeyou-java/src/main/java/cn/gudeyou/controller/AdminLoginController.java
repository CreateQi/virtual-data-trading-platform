package cn.gudeyou.controller;

import cn.gudeyou.service.AdminLoginService;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/admin")
public class AdminLoginController {
    private final AdminLoginService service;

    public AdminLoginController(AdminLoginService service) { this.service = service; }

    @GetMapping("/login-key")
    public Map<String,String> loginKey(HttpSession session) {
        return service.loginKey(session);
    }

    @PostMapping("/login")
    public void login(@RequestBody Map<String,String> body, HttpServletRequest request) {
        service.login(body, request);
    }

    @PostMapping("/password")
    public void changePassword(@RequestBody Map<String,String> body, HttpSession session) {
        service.changePassword(body, session);
    }
}
