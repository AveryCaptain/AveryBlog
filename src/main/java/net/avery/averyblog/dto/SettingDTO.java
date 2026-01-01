package net.avery.averyblog.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
@Data
public class SettingDTO {
    @NotBlank(message = "主题不能为空")
    private String theme;
    @NotBlank(message = "语言不能为空")
    private String language;
    private Boolean receiveEmailNotify;
}

