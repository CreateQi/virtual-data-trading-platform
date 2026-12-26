package cn.gudeyou.service;

import cn.gudeyou.mapper.OrderMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;

@Service
public class VmqService {
    private final OrderService orders;
    private final OrderMapper mapper;
    private final RestTemplate http;
    private final ObjectMapper json;
    private final String base, key, notifyUrl;

    public VmqService(OrderService orders, OrderMapper mapper, RestTemplateBuilder builder, ObjectMapper json,
                      @Value("${vmq.base-url}") String base, @Value("${vmq.key}") String key,
                      @Value("${vmq.notify-url}") String notifyUrl) {
        this.orders = orders;
        this.mapper = mapper;
        this.json = json;
        this.http = builder.setConnectTimeout(Duration.ofSeconds(3)).setReadTimeout(Duration.ofSeconds(6)).build();
        this.base = base;
        this.key = key;
        this.notifyUrl = notifyUrl;
    }

    private String sign(String input) {
        if (key.trim().isEmpty()) throw Store.error(503, "V免签尚未配置通讯密钥");
        return DigestUtils.md5DigestAsHex((input + key).getBytes(StandardCharsets.UTF_8));
    }

    private JsonNode request(String path, MultiValueMap<String,String> form) {
        JsonNode response;
        try {
            String body = http.postForObject(base + path, form, String.class);
            response = json.readTree(body == null ? "" : body);
        } catch (org.springframework.web.client.RestClientException | IOException e) {
            throw Store.error(502, "无法连接 V免签，请稍后重试");
        }
        if (response == null || response.path("code").asInt() != 1)
            throw Store.error(502, response == null ? "支付服务未响应" : response.path("msg").asText("支付服务返回异常"));
        return response.path("data");
    }

    private int cents(String amount) {
        try {
            return new BigDecimal(amount).movePointRight(2).intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw Store.error(400, "支付金额格式错误");
        }
    }

    @Transactional
    public Map<String,Object> payment(String number, HttpSession session, boolean create) {
        // Serialize opening, renewing and settling the same local order.
        Map<String,Object> owner = orders.detail(number, session);
        if (owner.get("material_id") == null) throw Store.error(409, "此订单不是视频订单");
        String type = channel(owner.get("payment_method"));
        Map<String,Object> order = Store.required(mapper.lockOrder(number));
        if ("PAID".equals(order.get("state"))) return state("PAID");
        int original = ((Number) order.get("cents")).intValue();
        Map<String,Object> attempt = mapper.vmqPayment(number);
        if (attempt != null) {
            MultiValueMap<String,String> form = new LinkedMultiValueMap<>();
            form.add("orderId", attempt.get("gateway_id").toString());
            JsonNode data = request("/getOrder", form);
            verify(data, attempt.get("pay_id").toString(), original, type);
            if (!attempt.get("gateway_id").equals(data.path("orderId").asText())
                    || cents(data.path("reallyPrice").asText()) != ((Number)attempt.get("actual_cents")).intValue())
                throw Store.error(409, "支付单信息不一致");
            int status = data.path("state").asInt(-9);
            if (status == 1 || status == 2) {
                orders.settle(number, "VMQ-" + attempt.get("gateway_id"), original);
                return state("PAID");
            }
            if (status == 0) return pending(data);
            if (status != -1) throw Store.error(502, "未知支付状态");
            if (!create) return state("EXPIRED");
        } else if (!create) {
            return state("EXPIRED");
        }

        String payId = UUID.randomUUID().toString().replace("-", "");
        String price = BigDecimal.valueOf(original, 2).toPlainString();
        MultiValueMap<String,String> form = new LinkedMultiValueMap<>();
        form.add("payId", payId);
        form.add("type", type);
        form.add("price", price);
        form.add("notifyUrl", notifyUrl);
        form.add("sign", sign(payId + type + price));
        JsonNode data = request("/createOrder", form);
        verify(data, payId, original, type);
        Map<String,Object> result = pending(data);
        String gatewayId = data.get("orderId").asText();
        int actual = cents(data.get("reallyPrice").asText());
        if (attempt == null) mapper.insertVmqPayment(number, payId, gatewayId, actual);
        else mapper.renewVmqPayment(number, payId, gatewayId, actual);
        return result;
    }

    private String channel(Object method) {
        if ("WECHAT".equals(method)) return "1";
        if ("ALIPAY".equals(method)) return "2";
        throw Store.error(409, "订单支付方式不支持扫码付款");
    }

    private void verify(JsonNode data, String payId, int original, String type) {
        if (!payId.equals(data.path("payId").asText()) || !type.equals(data.path("payType").asText())
                || data.path("orderId").asText("").isEmpty() || cents(data.path("price").asText()) != original)
            throw Store.error(502, "支付服务返回的订单信息不一致");
    }

    private Map<String,Object> state(String value) {
        Map<String,Object> result = new HashMap<>();
        result.put("state", value);
        return result;
    }

    private Map<String,Object> pending(JsonNode data) {
        String url = data.path("payUrl").asText("");
        int actual = cents(data.path("reallyPrice").asText());
        if (url.trim().isEmpty() || actual <= 0 || data.path("timeOut").asInt() <= 0)
            throw Store.error(502, "请检查所选渠道的收款码和有效期配置");
        Map<String,Object> result = state("PENDING");
        result.put("codeUrl", url);
        result.put("actualCents", actual);
        result.put("expiresAt", data.path("date").asLong() + data.path("timeOut").asLong() * 60000L);
        return result;
    }

    @Transactional
    public void notifyPayment(String payId, String param, String type, String price, String actual, String signature) {
        String expected = sign(payId + param + type + price + actual);
        if (!param.isEmpty() || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                signature.getBytes(StandardCharsets.US_ASCII))) throw Store.error(403, "支付签名无效");
        String number = mapper.vmqOrderNumber(payId);
        if (number == null) throw Store.error(404, "支付单不存在");
        Map<String,Object> order = Store.required(mapper.lockOrder(number));
        Map<String,Object> attempt = mapper.vmqPayment(number);
        if (attempt == null || !type.equals(channel(attempt.get("payment_method"))) || !payId.equals(attempt.get("pay_id")) ||
                cents(actual) != ((Number)attempt.get("actual_cents")).intValue() ||
                cents(price) != ((Number)order.get("cents")).intValue()) throw Store.error(409, "支付单不匹配");
        orders.settle(number, "VMQ-" + attempt.get("gateway_id"), cents(price));
    }
}
