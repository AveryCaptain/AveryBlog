package net.avery.averyblog.vo;
import lombok.Data;
@Data
public class StatsVO {
    private Integer articleCount;
    private Integer userCount;
    private Integer commentCount;
    private Integer pendingReviews;
    private Integer todayArticles;
    private Integer todayComments;
}
