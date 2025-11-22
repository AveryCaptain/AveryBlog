package net.avery.averyblog.vo;

import lombok.Data;

@Data
public class RegisterVO {
    private Integer userId;
    private String userName;
    private String randomKey; //随机密钥（16位字符串）
}
