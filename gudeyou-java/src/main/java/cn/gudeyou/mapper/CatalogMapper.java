package cn.gudeyou.mapper;

import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface CatalogMapper {
    List<Map<String,Object>> categories();

    List<Map<String,Object>> settings();

    Long countMaterials(@Param("category") long category, @Param("term") String term, @Param("sort") String sort);

    List<Map<String,Object>> listMaterials(@Param("category") long category, @Param("term") String term, @Param("sort") String sort, @Param("offset") long offset);

    int incrementViews(@Param("id") long id);

    Map<String,Object> publishedDetail(@Param("id") long id);

    Map<String,Object> previousMaterial(@Param("id") long id);

    Map<String,Object> nextMaterial(@Param("id") long id);

    Integer purchaseCount(@Param("id") long id, @Param("user") long user);

    Long balance(@Param("user") long user);

    int incrementDownloads(@Param("id") long id, @Param("user") long user);

    Map<String,Object> delivery(@Param("id") long id);

    List<Map<String,Object>> activePlans();

    List<Map<String,Object>> buyerOrders(@Param("userId") long userId);
    long orderCount(@Param("userId") long userId);
    List<Map<String,Object>> orderPage(@Param("userId") long userId,@Param("offset") long offset);
    int hidePending(@Param("userId") long userId,@Param("number") String number);

}
