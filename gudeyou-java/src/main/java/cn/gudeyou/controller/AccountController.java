package cn.gudeyou.controller;

import cn.gudeyou.service.AccountService;
import cn.gudeyou.service.DisclaimerService;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import javax.servlet.http.*;

@RestController
@RequestMapping("/api")
public class AccountController {
    private final AccountService service;

    private final DisclaimerService disclaimer;

    public AccountController(AccountService service, DisclaimerService disclaimer) {
        this.service = service;
        this.disclaimer = disclaimer;
    }

    @PostMapping("/register/code")
    public void sendRegistrationCode(@RequestBody Map<String,String>b) {
        service.sendRegistrationCode(b);
    }

    @PostMapping("/register")
    public void register(@RequestBody Map<String,String>b,HttpServletRequest req) {
        service.register(b, req);
    }

    @PostMapping("/login")
    public void login(@RequestBody Map<String,String>b,HttpServletRequest req) {
        service.login(b, req);
    }

    @GetMapping("/session")
    public Map<String,Boolean> session(HttpSession s) {
        return service.session(s);
    }

    @GetMapping("/me")
    public Map<String,Object> me(HttpServletRequest req) {
        Map<String,Object> profile = new HashMap<>(service.me(req.getSession()));
        Number id = (Number)profile.get("id");
        profile.put("disclaimerRead", disclaimer.hasRead(id == null ? null : id.longValue(), req));
        return profile;
    }

    @PostMapping("/disclaimer/acknowledge")
    public void acknowledgeDisclaimer(HttpServletRequest req, HttpServletResponse res) {
        disclaimer.acknowledge(req, res);
    }

    @PostMapping("/logout")
    public void logout(HttpSession s) {
        service.logout(s);
    }

    @PostMapping("/reset/request")
    public void requestReset(@RequestBody Map<String,String>b) {
        service.requestReset(b);
    }

    @PostMapping("/reset/confirm")
    public void reset(@RequestBody Map<String,String>b) {
        service.reset(b);
    }
}
