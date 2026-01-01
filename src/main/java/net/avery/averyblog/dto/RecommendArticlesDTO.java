package net.avery.averyblog.dto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data
public class RecommendArticlesDTO {
    @Min(value = 1, message = "数量不能小于1")
    @Max(value = 100, message = "数量不能大于100")
    @NotNull(message = "数量不能为空")
    private Integer limit = 10;
}

