package cn.gudeyou.mapper;

import java.time.LocalDate;
import java.util.Map;
import org.apache.ibatis.annotations.*;

public interface VisitMapper {
    @Insert("INSERT INTO gd_daily_visit(visit_date,visitor_id,page_views) VALUES(#{day},#{visitor},1) " +
            "ON DUPLICATE KEY UPDATE page_views=page_views+1")
    int record(@Param("day") LocalDate day, @Param("visitor") String visitor);

    @Select("SELECT COUNT(*) AS uv, COALESCE(SUM(page_views),0) AS pv FROM gd_daily_visit WHERE visit_date=#{day}")
    Map<String,Object> totals(@Param("day") LocalDate day);
}
