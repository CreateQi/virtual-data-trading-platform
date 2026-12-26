package cn.gudeyou.mapper;

import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface SessionMapper {
    boolean disclaimerRead(@Param("reader") String reader);
    int acknowledgeDisclaimer(@Param("reader") String reader);
    int claimGuestRead(@Param("reader") String reader);

    Integer sessionVersion(@Param("id") long id);
}
