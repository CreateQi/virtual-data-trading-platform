package cn.gudeyou.service;

import org.springframework.stereotype.Service;

import cn.gudeyou.mapper.*;

import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;
import com.wechat.pay.java.service.payments.nativepay.NativePayService;
import com.wechat.pay.java.service.payments.nativepay.model.*;
import com.wechat.pay.java.service.payments.model.Transaction;
import java.util.*;
import javax.servlet.http.*;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;

@Service
public class WechatService {
    final Environment env;
    final OrderService orders;
    RSAAutoCertificateConfig config;
    public WechatService(Environment env,OrderService orders){this.env=env;this.orders=orders;}
    String setting(String key){
        String value=env.getProperty("WECHAT_"+key);
        if(value==null || value.trim().isEmpty())throw Store.error(503,"微信支付尚未配置");
        return value;
    }
    synchronized RSAAutoCertificateConfig config(){
        if(config==null)config=new RSAAutoCertificateConfig.Builder().merchantId(setting("MERCHANT_ID"))
            .privateKeyFromPath(setting("PRIVATE_KEY_PATH")).merchantSerialNumber(setting("SERIAL"))
            .apiV3Key(setting("API_V3_KEY")).build();
        return config;
    }
    public Map<String,String> pay(String number,HttpSession s) {
        Map<String,Object> order=orders.detail(number,s);
        if(!"PENDING".equals(order.get("state")))throw Store.error(409,"订单已支付");
        if ("ALIPAY".equals(order.get("payment_method"))) throw Store.error(409,"请使用支付宝支付此订单");
        PrepayRequest r=new PrepayRequest();
        r.setAppid(setting("APP_ID"));r.setMchid(setting("MERCHANT_ID"));r.setNotifyUrl(setting("NOTIFY_URL"));
        r.setOutTradeNo(number);r.setDescription(order.get("material_id")==null?"GOOD游戏素材库会员":"GOOD游戏素材库视频素材");
        Amount amount=new Amount();amount.setTotal(((Number)order.get("cents")).intValue());r.setAmount(amount);
        Map<String,String> result = new HashMap<>();
        if (order.get("material_id") != null) {
            java.time.OffsetDateTime expiry = java.time.OffsetDateTime.now(java.time.ZoneOffset.ofHours(8)).plusMinutes(10).withNano(0);
            r.setTimeExpire(expiry.format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            result.put("expiresAt", String.valueOf(expiry.toInstant().toEpochMilli()));
        }
        NativePayService service=new NativePayService.Builder().config(config()).build();
        result.put("codeUrl", service.prepay(r).getCodeUrl());
        return result;
    }
    public void notifyPayment(String body,HttpServletRequest req) {
        RequestParam param=new RequestParam.Builder().serialNumber(req.getHeader("Wechatpay-Serial"))
            .nonce(req.getHeader("Wechatpay-Nonce")).signature(req.getHeader("Wechatpay-Signature"))
            .timestamp(req.getHeader("Wechatpay-Timestamp")).body(body).build();
        Transaction t=new NotificationParser(config()).parse(param,Transaction.class);
        applyPayment(t);
    }
    public Map<String,String> reconcile(String number) {
        QueryOrderByOutTradeNoRequest query=new QueryOrderByOutTradeNoRequest();
        query.setOutTradeNo(number);
        query.setMchid(setting("MERCHANT_ID"));
        NativePayService service=new NativePayService.Builder().config(config()).build();
        Transaction t=service.queryOrderByOutTradeNo(query);
        applyPayment(t);
        return Collections.singletonMap("state",t.getTradeState().name());
    }
    private void applyPayment(Transaction t){
        if(!setting("MERCHANT_ID").equals(t.getMchid()) || !setting("APP_ID").equals(t.getAppid()))throw Store.error(400,"商户信息不匹配");
        if(Transaction.TradeStateEnum.SUCCESS.equals(t.getTradeState()))orders.settle(t.getOutTradeNo(),t.getTransactionId(),t.getAmount().getTotal());
    }
}
