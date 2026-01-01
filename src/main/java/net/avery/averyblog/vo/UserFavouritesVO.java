package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class UserFavouritesVO {
    private List<UserFavouriteVO> userFavourite;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

