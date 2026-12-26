package cn.gudeyou.mapper;

import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface AdminAccountMapper {
    Integer countUsername(@Param("username") String username);

    int seedAdmin(@Param("username") String username, @Param("passwordHash") String passwordHash);

    List<Map<String,Object>> loginRecord(@Param("username") String username);

    String activePassword(@Param("id") long id);
    int changePassword(@Param("id") long id, @Param("oldHash") String oldHash, @Param("newHash") String newHash);
}
