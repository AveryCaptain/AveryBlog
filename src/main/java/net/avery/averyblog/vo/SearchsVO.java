package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class SearchsVO {
    private List<SearchVO> searchVOList;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

