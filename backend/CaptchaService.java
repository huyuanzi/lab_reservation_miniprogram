package com.example.lab.service;

import com.google.code.kaptcha.impl.DefaultKaptcha;
import com.google.code.kaptcha.util.Config;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CaptchaService {

    // 内存存储验证码：key=captchaKey, value=captchaCode
    private final Map<String, String> captchaStore = new ConcurrentHashMap<>();

    private final DefaultKaptcha kaptchaProducer;

    public CaptchaService() {
        DefaultKaptcha kaptcha = new DefaultKaptcha();
        java.util.Properties properties = new java.util.Properties();
        // 图片宽度
        properties.setProperty("kaptcha.image.width", "120");
        // 图片高度
        properties.setProperty("kaptcha.image.height", "40");
        // 字体大小
        properties.setProperty("kaptcha.textproducer.font.size", "30");
        // 字符长度（4位）
        properties.setProperty("kaptcha.textproducer.char.length", "4");
        // 字符范围（字母+数字）
        properties.setProperty("kaptcha.textproducer.char.string", "ABCDEFGHJKLMNPQRSTUVWXYZ23456789");
        // 干扰线
        properties.setProperty("kaptcha.noise.impl", "com.google.code.kaptcha.impl.DefaultNoise");
        // 背景渐变
        properties.setProperty("kaptcha.background.clear.from", "white");
        properties.setProperty("kaptcha.background.clear.to", "white");

        Config config = new Config(properties);
        kaptcha.setConfig(config);
        this.kaptchaProducer = kaptcha;
    }

    /**
     * 生成验证码
     * @return CaptchaResult 包含key和base64图片
     */
    public CaptchaResult generateCaptcha() {
        String captchaKey = java.util.UUID.randomUUID().toString().replace("-", "");
        String captchaCode = kaptchaProducer.createText();

        // 存储到内存
        captchaStore.put(captchaKey, captchaCode);

        // 生成图片
        BufferedImage image = kaptchaProducer.createImage(captchaCode);
        String base64Image = imageToBase64(image);

        return new CaptchaResult(captchaKey, base64Image);
    }

    /**
     * 验证验证码
     * @param captchaKey 验证码key
     * @param captchaCode 用户输入的验证码
     * @return 是否验证通过
     */
    public boolean verifyCaptcha(String captchaKey, String captchaCode) {
        if (captchaKey == null || captchaCode == null) {
            return false;
        }
        String storedCode = captchaStore.get(captchaKey);
        if (storedCode == null) {
            return false;
        }
        // 验证后删除（一次性使用）
        boolean result = storedCode.equalsIgnoreCase(captchaCode);
        if (result) {
            captchaStore.remove(captchaKey);
        }
        return result;
    }

    /**
     * 删除验证码
     */
    public void removeCaptcha(String captchaKey) {
        captchaStore.remove(captchaKey);
    }

    private String imageToBase64(BufferedImage image) {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ImageIO.write(image, "png", outputStream);
            byte[] imageBytes = outputStream.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
        } catch (IOException e) {
            throw new RuntimeException("验证码图片生成失败", e);
        }
    }

    // 内部类：验证码结果
    public static class CaptchaResult {
        private final String captchaKey;
        private final String base64Image;

        public CaptchaResult(String captchaKey, String base64Image) {
            this.captchaKey = captchaKey;
            this.base64Image = base64Image;
        }

        public String getCaptchaKey() {
            return captchaKey;
        }

        public String getBase64Image() {
            return base64Image;
        }
    }
}
