package com.zhiyi.guandan.util;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Random;

/**
 * 4位纯数字图形验证码生成器
 */
public class CaptchaUtil {
    private static final Random RANDOM = new Random();

    public static CaptchaResult generate4Digit() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        String code = sb.toString();

        int width = 128;
        int height = 42;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 柔和科技渐变底色
        GradientPaint gp = new GradientPaint(0, 0, new Color(240, 245, 255), width, height, new Color(224, 234, 252));
        g.setPaint(gp);
        g.fillRect(0, 0, width, height);

        // 干扰曲线与噪点
        for (int i = 0; i < 6; i++) {
            g.setColor(new Color(140 + RANDOM.nextInt(80), 160 + RANDOM.nextInt(70), 200 + RANDOM.nextInt(50)));
            g.drawLine(RANDOM.nextInt(width), RANDOM.nextInt(height), RANDOM.nextInt(width), RANDOM.nextInt(height));
        }
        for (int i = 0; i < 45; i++) {
            g.setColor(new Color(160 + RANDOM.nextInt(70), 170 + RANDOM.nextInt(70), 210 + RANDOM.nextInt(40)));
            g.fillOval(RANDOM.nextInt(width), RANDOM.nextInt(height), 2, 2);
        }

        // 绘制4位数字
        Color[] colors = {
                new Color(29, 78, 216),
                new Color(15, 118, 110),
                new Color(124, 58, 237),
                new Color(190, 24, 93)
        };
        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        for (int i = 0; i < 4; i++) {
            g.setColor(colors[i % colors.length]);
            double angle = (RANDOM.nextInt(26) - 13) * Math.PI / 180.0;
            int x = 16 + i * 26;
            int y = 30 + (RANDOM.nextInt(5) - 2);
            g.rotate(angle, x, y);
            g.drawString(String.valueOf(code.charAt(i)), x, y);
            g.rotate(-angle, x, y);
        }
        g.dispose();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            String base64 = "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
            return new CaptchaResult(code, base64);
        } catch (Exception e) {
            throw new RuntimeException("生成图形验证码失败", e);
        }
    }

    public record CaptchaResult(String code, String imageBase64) {}
}
