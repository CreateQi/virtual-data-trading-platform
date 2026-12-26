package cn.gudeyou.mapper;

import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface AccountMapper {
    @org.apache.ibatis.annotations.Select("SELECT content FROM gd_site WHERE name='invalidEmails'")
    String invalidEmails();

    int reserveEmail(@Param("address") String address);

    int issueCode(@Param("codeHash") String codeHash, @Param("address") String address);

    List<String> lockCode(@Param("address") String address);

    int recordFailure(@Param("address") String address);

    int createUser(@Param("address") String address, @Param("passwordHash") String passwordHash);

    int consumeCode(@Param("address") String address);

    void recordLogin(@Param("id") long id);

    List<Map<String,Object>> loginRecord(@Param("email") String email);

    Map<String,Object> profile(@Param("userId") long userId);

    int requestReset(@Param("token") String token, @Param("address") String address);

    int resetPassword(@Param("passwordHash") String passwordHash, @Param("email") String email, @Param("token") String token);
}
