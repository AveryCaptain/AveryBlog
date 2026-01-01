package net.avery.averyblog.util;
import net.avery.averyblog.service.RedisService;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;
public class CacheCleaner {
    public static void main(String[] args) {

        ApplicationContext context = new ClassPathXmlApplicationContext("applicationContext.xml");

        RedisService redisService = context.getBean(RedisService.class);

        redisService.deleteByPattern("blog:categories:*");
        redisService.deleteByPattern("categories:*");
        System.out.println("缓存清理完成");
        ((ClassPathXmlApplicationContext) context).close();
    }
}
