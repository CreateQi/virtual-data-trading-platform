package cn.gudeyou.service;

import cn.gudeyou.mapper.SessionMapper;
import java.util.UUID;
import javax.servlet.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DisclaimerService {
    private final SessionMapper mapper;
    private final Store store;

    public DisclaimerService(SessionMapper mapper, Store store) {
        this.mapper = mapper;
        this.store = store;
    }

    private String guestKey(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("gd_reader".equals(cookie.getName()) && cookie.getValue().matches("[0-9a-f]{32}"))
                    return "guest:" + cookie.getValue();
            }
        }
        return null;
    }

    @Transactional
    public boolean hasRead(Long user, HttpServletRequest req) {
        String guest = guestKey(req);
        if (user == null) return guest != null && mapper.disclaimerRead(guest);
        String account = "user:" + user;
        if (guest != null && mapper.claimGuestRead(guest) == 1)
            mapper.acknowledgeDisclaimer(account);
        return mapper.disclaimerRead(account);
    }

    @Transactional
    public void acknowledge(HttpServletRequest req, HttpServletResponse res) {
        HttpSession session = req.getSession();
        if (session.getAttribute("user") != null) {
            mapper.acknowledgeDisclaimer("user:" + store.user(session));
            return;
        }
        String guest = guestKey(req);
        if (guest == null) {
            String token = UUID.randomUUID().toString().replace("-", "");
            Cookie cookie = new Cookie("gd_reader", token);
            cookie.setPath("/");
            cookie.setHttpOnly(true);
            cookie.setSecure(req.isSecure());
            cookie.setMaxAge(365 * 24 * 60 * 60);
            res.addCookie(cookie);
            guest = "guest:" + token;
        }
        mapper.acknowledgeDisclaimer(guest);
    }
}
