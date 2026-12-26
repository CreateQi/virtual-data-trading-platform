package cn.gudeyou.controller;

import cn.gudeyou.service.CatalogService;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import javax.servlet.http.HttpSession;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) { this.service = service; }

    @GetMapping("/images/{id}")
    public ResponseEntity<FileSystemResource> image(@PathVariable String id) {
        return service.image(id);
    }

    @GetMapping("/categories")
    public List<Map<String,Object>> categories() {
        return service.categories();
    }

    @GetMapping("/site")
    public Map<String,Object> site() {
        return service.site();
    }

    @GetMapping("/materials")
    public Map<String,Object> list(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") long category,@RequestParam(defaultValue="latest") String sort,@RequestParam(defaultValue="1") int page) {
        return service.list(q, category, sort, page);
    }

    @GetMapping("/materials/{id}")
    public Map<String,Object> detail(@PathVariable long id) {
        return service.detail(id);
    }

    @GetMapping("/materials/{id}/summary")
    public Map<String,Object> summary(@PathVariable long id,HttpSession session) {
        return service.summary(id, session);
    }

    @PostMapping("/materials/{id}/delivery")
    public Map<String,Object> delivery(@PathVariable long id,HttpSession s) {
        return service.delivery(id, s);
    }

    @GetMapping("/plans")
    public List<Map<String,Object>> plans() {
        return service.plans();
    }

    @GetMapping("/orders")
    public List<Map<String,Object>> orders(HttpSession s) {
        return service.orders(s);
    }
    @GetMapping("/member/purchases")
    public Map<String,Object> purchases(@RequestParam(defaultValue="1") int page,HttpSession session) {
        return service.purchases(page,session);
    }
    @PostMapping("/member/purchases/{number}/hide")
    public void hidePending(@PathVariable String number,HttpSession session) {
        service.hidePending(number,session);
    }

}
