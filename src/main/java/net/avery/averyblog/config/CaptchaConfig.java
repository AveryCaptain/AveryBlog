package net.avery.averyblog.config;

import com.google.code.kaptcha.impl.DefaultKaptcha;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Properties;

@Configuration
public class CaptchaConfig {
    @Value("${captcha.height}")
    private String height;
    @Value("${captcha.width}")
    private String width;
    @Value("${captcha.length}")
    private String length;
    @Value("${captcha.expire}")
    private String expire;
    @Value("${captcha.font-size}")
    private String fontSize;

    @Bean
    public DefaultKaptcha captchaProducer() {
        DefaultKaptcha defaultKaptcha = new DefaultKaptcha();
        Properties properties = new Properties();

        properties.setProperty("kaptcha.border", "no");

        properties.setProperty("kaptcha.image.width", width);

        properties.setProperty("kaptcha.image.height", height);

        properties.setProperty("kaptcha.background.clear.from", "248,248,248");

        properties.setProperty("kaptcha.textproducer.char.string", "23456789abcdefhijkmnpqrstuvwxyz");

        properties.setProperty("kaptcha.textproducer.font.color", "0,0,255");

        properties.setProperty("kaptcha.obscurificator.impl", "com.google.code.kaptcha.impl.WaterRipple");

        properties.setProperty("kaptcha.textproducer.font.size", fontSize);

        properties.setProperty("kaptcha.textproducer.char.length", length);

        properties.setProperty("kaptcha.textproducer.char.space", "2");

        properties.setProperty("kaptcha.noise.impl", "com.google.code.kaptcha.impl.NoNoise");
        com.google.code.kaptcha.util.Config config = new com.google.code.kaptcha.util.Config(properties);
        defaultKaptcha.setConfig(config);
        return defaultKaptcha;
    }
}
