package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class PendingNicknamesVO {
    private List<PendingNicknameVO> pendingNicknameVOList;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

