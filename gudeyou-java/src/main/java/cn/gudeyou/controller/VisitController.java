package cn.gudeyou.controller;

import cn.gudeyou.service.VisitService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class VisitController {
    private final VisitService visits;

    public VisitController(VisitService visits) { this.visits = visits; }

    @PostMapping("/api/visits")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void record(@CookieValue("gd_visitor") String visitor) { visits.record(visitor); }
}
