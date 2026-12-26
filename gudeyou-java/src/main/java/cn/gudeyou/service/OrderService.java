package cn.gudeyou.service;

import org.springframework.stereotype.Service;

import cn.gudeyou.mapper.*;

import java.util.*;
import javax.servlet.http.HttpSession;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    final Store store;
    private final OrderMapper mapper;
    public OrderService(Store store, OrderMapper mapper){
        this.mapper = mapper;
        this.store = store;
    }

    public Map<String,Object> create(Map<String,String>b,HttpSession s) {
        long user=store.user(s);
        String number=UUID.randomUUID().toString().replace("-","");
        int count=mapper.createMembership(number, user, Store.positive(b,"plan",Integer.MAX_VALUE));
        if(count!=1)throw Store.error(404,"套餐已下架");
        return Store.required(mapper.createdOrder(number));
    }
    @Transactional public Map<String,Object> video(Map<String,String>b,HttpSession session) {
        long user=store.user(session);
        int id=Store.positive(b,"material",Integer.MAX_VALUE);
        Map<String,Object> account=Store.required(mapper.lockBuyer(user));
        Map<String,Object> video=Store.required(mapper.lockVideo(id));
        if(((Number)account.get("vip")).intValue()!=0)throw Store.error(409,"会员已生效，请刷新后领取");
        if(video.get("price")==null)throw Store.error(409,"此视频暂未定价");
        int cents=((java.math.BigDecimal)video.get("price")).movePointRight(2).intValueExact();
        if(!String.valueOf(cents).equals(b.get("expectedCents")))throw Store.error(409,"价格已更新，请刷新后确认");
        String method=Store.field(b,"method",12,true);
        if(!Arrays.asList("WECHAT","ALIPAY").contains(method))throw Store.error(400,"请选择支付方式");
        String email=Store.field(b,"email",190,false),note=Store.field(b,"note",500,false);
        if(!email.isEmpty() && !email.matches("[^ @]+@[^ @]+[.][^ @]+"))throw Store.error(400,"邮箱格式有误");
        List<String> existing=mapper.previousPurchase(user, id);
        if(!existing.isEmpty()){
            Map<String,Object> pending=detail(existing.get(0),session);
            if("PENDING".equals(pending.get("state")) && ((Number)pending.get("cents")).intValue()!=cents)
                throw Store.error(409,"已有待付款订单使用之前的价格，请到会员中心核对金额后继续");
            if("PENDING".equals(pending.get("state")) && !method.equals(pending.get("payment_method")))
                throw Store.error(409,"此视频已有其他支付方式的待付款订单，请到会员中心继续付款");
            return pending;
        }
        String number=UUID.randomUUID().toString().replace("-","");
        mapper.createVideoOrder(number, user, (String)video.get("title"), cents);
        mapper.createPurchase(number, user, id, (String)video.get("title"), method, email, note);
        if(cents==0)settle(number,"LOCAL-"+number,cents);
        return detail(number,session);
    }
    public Map<String,Object> detail(String number,HttpSession s) {
        return Store.required(mapper.orderForBuyer(number, store.user(s)));
    }
    @Transactional
    public void settle(String number,String transaction,int cents){
        Map<String,Object> row=Store.required(mapper.lockOrder(number));
        if(((Number)row.get("cents")).intValue()!=cents)throw Store.error(409,"金额不匹配");
        if("PAID".equals(row.get("state"))){
            if(!transaction.equals(row.get("transaction_id")))throw Store.error(409,"交易号不匹配");
            return;
        }
        mapper.markPaid(transaction, number);
        if(((Number)row.get("days")).intValue()==0)return;
        int days = ((Number) row.get("days")).intValue();
        long userId = ((Number) row.get("user_id")).longValue();
        mapper.extendMembership(days, userId);
        mapper.recordPayment(days, number, userId);
    }
}
