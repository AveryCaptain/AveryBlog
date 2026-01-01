package net.avery.averyblog.dto;
import jakarta.validation.constraints.Min;
import lombok.Data;
@Data
public class UserFavoritesDTO {
    @Min(value = 1, message = "页码不能小于1")
    private Integer pageNum;
    @Min(value = 1, message = "每页数量不能小于1")
    private Integer pageSize;
}

