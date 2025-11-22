package net.avery.averyblog;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("net.avery.averyblog.mapper")
public class AveryBlogApplication {

    public static void main(String[] args) {
        SpringApplication.run(AveryBlogApplication.class, args);
    }

}
