package cn.gudeyou.service;

import org.springframework.stereotype.Service;

import cn.gudeyou.mapper.*;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import javax.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static cn.gudeyou.service.Store.*;

@Service
public class AccountService {
    private final Store store;
    @Value("${gudeyou.user-session-timeout}") private java.time.Duration userSessionTimeout;
    private final AccountMail mail;
    private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
    @Value("${spring.mail.username}") private String from;
    private final AccountMapper mapper;
    public AccountService(Store store,AccountMail mail, AccountMapper mapper) {
        this.mapper = mapper;
        this.store = store;
        this.mail = mail;
    }

    private String email(Map<String,String>b) {
        String address=field(b,"email",190,true).toLowerCase(Locale.ROOT);
        if (!address.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw error(400,"邮箱格式错误");
        return address;
    }
    private String allowedAccountEmail(Map<String,String>b) {
        String address = email(b);
        String domain = address.substring(address.indexOf('@'));
        for (String entry : Objects.toString(mapper.invalidEmails(), "").split(",")) {
            if (entry.equals(address) || entry.equals(domain)) throw error(400, "暂不支持使用该邮箱");
        }
        return address;
    }
    private String hashPassword(Map<String,String>b) {
        String p=b.getOrDefault("password","");
        if(p==null || p.length()<8 || p.getBytes(StandardCharsets.UTF_8).length>72) throw error(400,"密码至少8位，最多72字节");
        return encoder.encode(p);
    }
    private final SecureRandom random=new SecureRandom();

    @Transactional
    public void sendRegistrationCode(Map<String,String>b) {
        String address=allowedAccountEmail(b);
        if(from.isEmpty()) throw error(503,"注册验证邮箱尚未配置");
        mapper.reserveEmail(address);
        String code=String.format(Locale.ROOT,"%06d",random.nextInt(1000000));
        int changed=mapper.issueCode(encoder.encode(code), address);
        if(changed==0) throw error(429,"请稍后再发送验证码");
        SimpleMailMessage message=new SimpleMailMessage();
        message.setFrom(from);message.setTo(address);message.setSubject("GOOD游戏素材库注册验证码");
        message.setText("您的注册验证码为 "+code+"，10 分钟内有效。");
        mail.send(message);
    }

    @Transactional(noRollbackFor=ResponseStatusException.class)
    public void register(Map<String,String>b,HttpServletRequest req) {
        String address=allowedAccountEmail(b), code=field(b,"code",6,true);
        String passwordHash=hashPassword(b);
        List<String> hashes=mapper.lockCode(address);
        if(hashes.isEmpty()) throw error(400,"请重新获取邮箱验证码");
        if(!encoder.matches(code,hashes.get(0))){
            mapper.recordFailure(address);
            throw error(400,"邮箱验证码有误");
        }
        try {mapper.createUser(address, passwordHash);}
        catch(DuplicateKeyException e){throw error(409,"邮箱已注册");}
        mapper.consumeCode(address);
        login(b,req);
    }
    public void login(Map<String,String>b,HttpServletRequest req) {
        List<Map<String,Object>> rows=mapper.loginRecord(allowedAccountEmail(b));
        if(rows.isEmpty() || !encoder.matches(b.get("password"),(String)rows.get(0).get("password_hash"))) throw error(401,"账号或密码错误");
        long userId = ((Number)rows.get(0).get("id")).longValue();
        mapper.recordLogin(userId);
        HttpSession session=req.getSession();
        req.changeSessionId();
        if (!Boolean.TRUE.equals(session.getAttribute("admin"))) {
            session.setMaxInactiveInterval(Math.toIntExact(userSessionTimeout.getSeconds()));
        }
        session.setAttribute("user",userId);
        session.setAttribute("version",rows.get(0).get("session_version"));
    }
    public Map<String,Boolean> session(HttpSession s) {
        Map<String,Boolean> result=new HashMap<>();
        result.put("admin",Boolean.TRUE.equals(s.getAttribute("admin")));
        result.put("editorOnly",Boolean.TRUE.equals(s.getAttribute("editorOnly")));
        return result;
    }
    public Map<String,Object> me(HttpSession s) {
        if(s.getAttribute("user")==null) return Collections.emptyMap();
        return Store.required(mapper.profile(store.user(s)));
    }
    public void logout(HttpSession s) {s.invalidate();}
    @Transactional
    public void requestReset(Map<String,String>b) {
        if(from.isEmpty()) throw error(503,"找回密码邮箱尚未配置");
        String address=email(b), token=UUID.randomUUID().toString();
        int count=mapper.requestReset(token, address);
        if(count==1){SimpleMailMessage m=new SimpleMailMessage();m.setFrom(from);m.setTo(address);m.setSubject("GOOD游戏素材库密码重置");m.setText("请在15分钟内输入重置码："+token);mail.send(m);}
    }
    public void reset(Map<String,String>b) {
        if(mapper.resetPassword(hashPassword(b), email(b), field(b,"token",64,true))!=1) throw error(400,"重置码无效或已过期");
    }
}
