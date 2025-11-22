package net.avery.averyblog.util;
import com.google.code.kaptcha.Producer;
import net.avery.averyblog.mapper.CaptchaMapper;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.vo.CaptchaVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.UUID;

@Component
public class CaptchaUtil {
    @Autowired
    private RedisService redisService;

    @Autowired
    private Producer captchaProducer;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${captcha.expire}")
    private long expire;

    // 生成验证码：图片Base64 + key；并将“加密后的验证码”写入 Redis
    public CaptchaVO getCaptcha() {
        CaptchaVO captchaVO = new CaptchaVO();
        ByteArrayOutputStream jpegOutputStream = new ByteArrayOutputStream();
        try{
            String captchaKey = UUID.randomUUID().toString();
            String rawCode = captchaProducer.createText();
            BufferedImage challenge = captchaProducer.createImage(rawCode);

            // 对验证码进行加密存储，避免明文落地
            String hashed = passwordEncoder.encode(rawCode);
            redisService.set("captchaKey_"+captchaKey, hashed, expire, java.util.concurrent.TimeUnit.SECONDS);

            boolean writeSuccess = ImageIO.write(challenge, "jpeg", jpegOutputStream);
            if(!writeSuccess){
                throw new RuntimeException("验证码写入字节流失败");
            }
            // 正确的 Base64 生成方式：直接对字节数组编码
            String base64Str = Base64.getEncoder().encodeToString(jpegOutputStream.toByteArray());
            String captchaBase64 = "data:image/jpeg;base64," + base64Str;
            captchaVO.setCaptchaKey(captchaKey);
            captchaVO.setCaptchaImage(captchaBase64);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            try { jpegOutputStream.close(); } catch (Exception ignored) {}
        }
        return captchaVO;
    }

    // 校验验证码：从 Redis 取出“加密后的验证码”，与用户输入做 matches 校验
    public boolean matchCaptcha(String captchaKey, String inputCode) {
        String redisKey = "captchaKey_" + captchaKey;
        String hashed = redisService.get(redisKey);
        if (hashed == null) {
            throw new RuntimeException("验证码无效或已过期");
        }
        return passwordEncoder.matches(inputCode, hashed);
    }
}
