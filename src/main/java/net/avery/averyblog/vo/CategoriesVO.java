package net.avery.averyblog.vo;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;
@Data
public class CategoriesVO {
    private List<CategoryVO> categoryVOList;
    public CategoriesVO() {
        this.categoryVOList = new ArrayList<>();
    }
}
