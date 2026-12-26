package cn.gudeyou.controller;

import cn.gudeyou.service.ManagementService;
import cn.gudeyou.service.VisitService;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin")
public class ManagementController {
    private final ManagementService service;

    private final VisitService visits;

    public ManagementController(ManagementService service, VisitService visits) {
        this.service = service;
        this.visits = visits;
    }

    @GetMapping("/stats/today")
    public Map<String,Object> todayStats() { return visits.today(); }

    @PostMapping(value="/images",consumes="multipart/form-data")
    public Map<String,String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        return service.upload(file);
    }

    @GetMapping("/materials")
    public List<Map<String,Object>> materials() {
        return service.materials();
    }

    @DeleteMapping("/users/{id}")
    public void deleteUser(@PathVariable long id) {
        service.deleteUser(id);
    }

    @GetMapping("/users")
    public List<Map<String,Object>> users() {
        return service.users();
    }

    @GetMapping("/plans")
    public List<Map<String,Object>> plans() {
        return service.plans();
    }

    @GetMapping("/orders")
    public List<Map<String,Object>> orders() {
        return service.orders();
    }

    @PostMapping("/materials")
    public void material(@RequestBody ObjectNode body) {
        service.material(body);
    }

    @PostMapping("/categories")
    public void category(@RequestBody Map<String,String>b) {
        service.category(b);
    }

    @PostMapping("/plans")
    public void plan(@RequestBody Map<String,String>b) {
        service.plan(b);
    }

    @GetMapping("/users/{id}/history")
    public List<Map<String,Object>> history(@PathVariable long id) {
        return service.history(id);
    }

    @PostMapping("/users/{id}/extend")
    public void extend(@PathVariable long id,@RequestBody Map<String,String>b) {
        service.extend(id, b);
    }

    @GetMapping("/site")
    public Map<String,Object> siteSettings() {
        return service.siteSettings();
    }

    @PostMapping("/site")
    public void site(@RequestBody Map<String,String>b) {
        service.site(b);
    }
}
