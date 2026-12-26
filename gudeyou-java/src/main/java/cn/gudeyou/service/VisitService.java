package cn.gudeyou.service;

import cn.gudeyou.mapper.VisitMapper;
import java.time.*;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class VisitService {
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    private final VisitMapper mapper;

    public VisitService(VisitMapper mapper) { this.mapper = mapper; }

    public void record(String visitor) {
        if (!visitor.matches("[0-9a-f]{32}")) throw Store.error(400, "访客标识无效");
        mapper.record(LocalDate.now(SHANGHAI), visitor);
    }

    public Map<String,Object> today() {
        ZonedDateTime now = ZonedDateTime.now(SHANGHAI);
        Map<String,Object> result = mapper.totals(now.toLocalDate());
        result.put("updatedAt", now.toInstant().toEpochMilli());
        return result;
    }
}
