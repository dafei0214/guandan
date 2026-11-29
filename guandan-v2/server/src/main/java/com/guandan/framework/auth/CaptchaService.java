package com.guandan.framework.auth;

import com.guandan.common.exception.BizException;
import com.guandan.common.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** 4 位数字图形验证码 */
@Service
@RequiredArgsConstructor
public class CaptchaService {
    private static final String KEY = "captcha:";
    private static final SecureRandom RND = new SecureRandom();
    private final RedisCache redisCache;

    public Map<String, String> create() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 4; i++) code.append(RND.nextInt(10));
        String uuid = UUID.randomUUID().toString().replace("-", "");
        redisCache.set(KEY + uuid, code.toString(), 2, TimeUnit.MINUTES);
        Map<String, String> r = new HashMap<>();
        r.put("uuid", uuid);
        r.put("img", "data:image/png;base64," + render(code.toString()));
        return r;
    }

    public void verify(String uuid, String code) {
        if (uuid == null || code == null || code.isBlank()) throw new BizException("请输入验证码");
        String real = redisCache.getStr(KEY + uuid);
        redisCache.delete(KEY + uuid);
        if (real == null) throw new BizException("验证码已过期，请刷新");
        if (!real.equals(code.trim())) throw new BizException("验证码错误");
    }

    private String render(String code) {
        int w = 120, h = 40;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(245, 247, 250));
        g.fillRect(0, 0, w, h);
        for (int i = 0; i < 6; i++) {
            g.setColor(new Color(RND.nextInt(200), RND.nextInt(200), RND.nextInt(200)));
            g.drawLine(RND.nextInt(w), RND.nextInt(h), RND.nextInt(w), RND.nextInt(h));
        }
        for (int i = 0; i < 40; i++) {
            g.setColor(new Color(RND.nextInt(255), RND.nextInt(255), RND.nextInt(255)));
            g.fillRect(RND.nextInt(w), RND.nextInt(h), 2, 2);
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        for (int i = 0; i < code.length(); i++) {
            g.setColor(new Color(20 + RND.nextInt(110), 20 + RND.nextInt(110), 20 + RND.nextInt(110)));
            double theta = (RND.nextInt(40) - 20) * Math.PI / 180;
            int x = 14 + i * 26, y = 30;
            g.rotate(theta, x, y);
            g.drawString(String.valueOf(code.charAt(i)), x, y);
            g.rotate(-theta, x, y);
        }
        g.dispose();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", out);
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            throw new BizException("验证码生成失败");
        }
    }
}
