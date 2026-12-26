package cn.gudeyou.mapper;

import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface ManagementMapper {
    List<Map<String,Object>> siteSettings();

    List<Map<String,Object>> materials();

    int deleteUser(@Param("id") long id);

    List<Map<String,Object>> users();

    List<Map<String,Object>> plans();

    List<Map<String,Object>> orders();

    Map<String,Object> lockMaterial(@Param("id") long id);

    Map<String,Object> categoryExists(@Param("category") long category);

    List<Map<String,Object>> history(@Param("id") long id);

    int extendMembership(@Param("days") int days, @Param("id") long id);

    int recordExtension(@Param("days") int days, @Param("id") long id);

    int saveSetting(@Param("key") String key, @Param("v") String v);
}
