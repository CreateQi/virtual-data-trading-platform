package cn.gudeyou.service;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import java.time.Duration;

import cn.gudeyou.mapper.*;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.MGF1ParameterSpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Service
public class AdminLoginService implements ApplicationRunner {
    @Value("${server.servlet.session.timeout}") private Duration adminSessionTimeout;
    private final KeyPair keys;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(12);

    private final AdminAccountMapper mapper;
    public AdminLoginService(AdminAccountMapper mapper) throws GeneralSecurityException {
        this.mapper = mapper;

        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keys = generator.generateKeyPair();
    }

    @Override
    public void run(ApplicationArguments args) {
        String username = "gudeyouLove";
        if (mapper.countUsername(username) == 0) {
            mapper.seedAdmin(username, passwords.encode("123456"));
        }
    }

    private static final class Challenge implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        final String label = UUID.randomUUID().toString();
        final long expires = System.currentTimeMillis() + 120000;
        final AtomicBoolean used = new AtomicBoolean(false);
    }

    public Map<String,String> loginKey(HttpSession session) {
        Challenge challenge = new Challenge();
        session.setAttribute("adminChallenge", challenge);
        Map<String,String> result = new HashMap<>();
        result.put("publicKey", Base64.getEncoder().encodeToString(keys.getPublic().getEncoded()));
        result.put("challenge", challenge.label);
        return result;
    }

    public void login(Map<String,String> body, HttpServletRequest request) {
        String username = Store.field(body, "username", 80, true);
        String encrypted = Store.field(body, "encryptedPassword", 512, true);
        HttpSession session = request.getSession();
        Challenge challenge = consumeChallenge(session);
        String password = decrypt(encrypted, challenge.label);
        List<Map<String,Object>> rows = mapper.loginRecord(username);
        if (rows.isEmpty() || !passwords.matches(password, (String) rows.get(0).get("password_hash")))
            throw Store.error(401, "用户名或密码错误");
        request.changeSessionId();
        session.setMaxInactiveInterval(Math.toIntExact(adminSessionTimeout.getSeconds()));
        session.setAttribute("admin", true);
        session.setAttribute("adminId", rows.get(0).get("id"));
        session.setAttribute("editorOnly", !"ADMIN".equals(rows.get(0).get("role")));
    }

    private Challenge consumeChallenge(HttpSession session) {
        Challenge challenge = (Challenge) session.getAttribute("adminChallenge");
        if (challenge == null || challenge.expires < System.currentTimeMillis() || !challenge.used.compareAndSet(false, true))
            throw Store.error(401, "登录请求已过期，请重试");

        return challenge;
    }

    private String decrypt(String encrypted, String label) {
        try {
            OAEPParameterSpec oaep = new OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256,
                    new PSource.PSpecified(label.getBytes(StandardCharsets.UTF_8)));
            Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
            cipher.init(Cipher.DECRYPT_MODE, keys.getPrivate(), oaep);
            return new String(cipher.doFinal(Base64.getDecoder().decode(encrypted)), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw Store.error(401, "登录请求无效，请重试");
        }
    }

    public void changePassword(Map<String,String> body, HttpSession session) {
        Number id = (Number) session.getAttribute("adminId");
        if (id == null || !Boolean.TRUE.equals(session.getAttribute("admin")))
            throw Store.error(403, "请登录管理后台");
        Challenge challenge = consumeChallenge(session);
        String current = decrypt(Store.field(body, "currentPassword", 512, true), challenge.label + ":current");
        String next = decrypt(Store.field(body, "newPassword", 512, true), challenge.label + ":new");
        if (next.length() < 8 || next.getBytes(StandardCharsets.UTF_8).length > 72)
            throw Store.error(400, "新密码至少 8 位，最多 72 字节");
        String hash = mapper.activePassword(id.longValue());
        if (hash == null || !passwords.matches(current, hash))
            throw Store.error(400, "当前密码错误");
        if (current.equals(next)) throw Store.error(400, "新密码与当前密码相同");
        if (mapper.changePassword(id.longValue(), hash, passwords.encode(next)) != 1)
            throw Store.error(409, "账号已变更，请重新登录");
        session.invalidate();
    }
}
