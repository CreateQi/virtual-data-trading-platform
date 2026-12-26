package cn.gudeyou.service;

import java.util.*;
import javax.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import cn.gudeyou.mapper.SessionMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class Store {
    private final SessionMapper mapper;
    Store(SessionMapper mapper) { this.mapper = mapper; }

    static Map<String,Object> required(Map<String,Object> row) {
        if (row == null) throw error(404,"记录不存在");
        return row;
    }
    long user(HttpSession session) {
        Long id = (Long)session.getAttribute("user");
        if (id == null || !Objects.equals(session.getAttribute("version"),
                mapper.sessionVersion(id))) {
            session.removeAttribute("user");
            session.removeAttribute("version");
            throw error(401,"请先登录");
        }
        return id;
    }
    public static ResponseStatusException error(int status,String message) {
        return new ResponseStatusException(HttpStatus.valueOf(status),message);
    }
    static String field(Map<String,String> body,String key,int max,boolean required) {
        String v = Objects.toString(body.get(key),"").trim();
        if (v.length()>max || (required && v.isEmpty())) throw error(400,"请检查字段 "+key);
        return v;
    }
    static int positive(Map<String,String> body,String key,int max) {
        try {
            int n = Integer.parseInt(body.get(key));
            if (n>0 && n<=max) return n;
        } catch(NumberFormatException ignored) { }
        throw error(400,"请检查数值 "+key);
    }
}
