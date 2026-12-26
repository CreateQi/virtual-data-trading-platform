package cn.gudeyou.mapper;

import java.util.*;
import org.apache.ibatis.annotations.Param;

public interface OrderMapper {
    int createMembership(@Param("number") String number, @Param("user") long user, @Param("plan") int plan);

    Map<String,Object> createdOrder(@Param("number") String number);

    Map<String,Object> lockBuyer(@Param("user") long user);

    Map<String,Object> lockVideo(@Param("id") long id);

    List<String> previousPurchase(@Param("user") long user, @Param("id") long id);

    int createVideoOrder(@Param("number") String number, @Param("user") long user, @Param("title") String title, @Param("cents") int cents);

    int createPurchase(@Param("number") String number, @Param("user") long user, @Param("id") long id, @Param("title") String title, @Param("method") String method, @Param("email") String email, @Param("note") String note);

    Map<String,Object> vmqPayment(@Param("number") String number);

    String vmqOrderNumber(@Param("payId") String payId);

    int insertVmqPayment(@Param("number") String number, @Param("payId") String payId,
                       @Param("gatewayId") String gatewayId, @Param("cents") int cents);

    int renewVmqPayment(@Param("number") String number, @Param("payId") String payId,
                       @Param("gatewayId") String gatewayId, @Param("cents") int cents);

    Map<String,Object> orderForBuyer(@Param("number") String number, @Param("userId") long userId);

    Map<String,Object> lockOrder(@Param("number") String number);

    int markPaid(@Param("transaction") String transaction, @Param("number") String number);

    int extendMembership(@Param("days") int days, @Param("userId") long userId);

    int recordPayment(@Param("days") int days, @Param("number") String number, @Param("userId") long userId);
}
