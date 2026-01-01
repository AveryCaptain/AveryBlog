package net.avery.averyblog.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import net.avery.averyblog.dto.AdminLoginDTO;
import net.avery.averyblog.dto.AdminLogoutDTO;
import net.avery.averyblog.dto.ApproveCommentDTO;
import net.avery.averyblog.dto.ApproveReviewDTO;
import net.avery.averyblog.dto.PublishArticleDTO;
import net.avery.averyblog.entity.Admin;
import net.avery.averyblog.entity.Articles;
import net.avery.averyblog.entity.Comment;
import net.avery.averyblog.entity.User;
import net.avery.averyblog.entity.ReviewLog;
import net.avery.averyblog.entity.ArticleTag;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.mapper.AdminMapper;
import net.avery.averyblog.mapper.ArticlesMapper;
import net.avery.averyblog.mapper.CommentMapper;
import net.avery.averyblog.mapper.UserMapper;
import net.avery.averyblog.mapper.ReviewLogMapper;
import net.avery.averyblog.mapper.CategoryMapper;
import net.avery.averyblog.mapper.ArticleTagMapper;
import net.avery.averyblog.mapper.TagMapper;
import net.avery.averyblog.security.CustomUserDetails;
import net.avery.averyblog.service.AdminService;
import net.avery.averyblog.service.MinioStorageService;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.util.CaptchaUtil;
import net.avery.averyblog.util.JwtUtil;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
@Service
public class AdminServiceImpl implements AdminService {
    @Autowired
    private MinioStorageService minioStorageService;
    private static final String ACCESS_TOKEN_BLACKLIST = "auth:token:blacklist:";
    private static final String REFRESH_TOKEN_BLACKLIST = "auth:refresh:blacklist:";
    @Autowired
    private CaptchaUtil captchaUtil;
    @Autowired
    private AdminMapper adminMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    JwtUtil jwtUtil;
    @Autowired
    private RedisService redisService;
    @Autowired
    RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private ArticlesMapper articlesMapper;
    @Autowired
    private ReviewLogMapper reviewLogMapper;
    @Autowired
    private CategoryMapper categoryMapper;
    @Autowired
    private ArticleTagMapper articleTagMapper;
    @Autowired
    private TagMapper tagMapper;
    @Autowired
    private net.avery.averyblog.mapper.FeedbackMapper feedbackMapper;
    @Override
    public FeedbacksVO getFeedbacks(Integer pageNum, Integer pageSize, String type, Integer status) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        Page<net.avery.averyblog.entity.Feedback> page = new Page<>(pn, ps);
        page.addOrder(OrderItem.desc("created_at"));
        LambdaQueryWrapper<net.avery.averyblog.entity.Feedback> qw = new LambdaQueryWrapper<>();
        qw.eq(net.avery.averyblog.entity.Feedback::getStatus, status == null ? 0 : status);
        if (type != null && !type.isBlank()) qw.eq(net.avery.averyblog.entity.Feedback::getType, type);
        qw.eq(net.avery.averyblog.entity.Feedback::getUserId, null).or().isNotNull(net.avery.averyblog.entity.Feedback::getUserId); // no-op to ensure proper wrapper usage
        IPage<net.avery.averyblog.entity.Feedback> fp = feedbackMapper.selectPage(page, qw);
        FeedbacksVO vo = new FeedbacksVO();
        List<FeedbackVO> list = new ArrayList<>();
        if (fp != null && fp.getRecords() != null) {
            for (net.avery.averyblog.entity.Feedback f : fp.getRecords()) {
                FeedbackVO v = new FeedbackVO();
                v.setFeedbackId(f.getId());
                v.setFeedbackTitle(f.getTitle());
                v.setFeedbackContent(f.getContent());
                list.add(v);
            }
        }
        vo.setFeedbackVOList(list);
        vo.setTotal((int) fp.getTotal());
        vo.setPageNum(pn);
        vo.setPageSize(ps);
        return vo;
    }
    @Override
    @Transactional
    public void handleFeedback(Integer feedbackId, Integer status, String reply) {
        if (feedbackId == null) throw new BusinessException(400, "feedbackId 不能为空");
        net.avery.averyblog.entity.Feedback fb = feedbackMapper.selectById(feedbackId);
        if (fb == null) throw new BusinessException(404, "反馈不存在");
        if (status == null) throw new BusinessException(400, "status 不能为空");
        fb.setStatus(status);
        fb.setAdminReply(reply);
        fb.setUpdatedAt(LocalDateTime.now());
        feedbackMapper.updateById(fb);
    }
    @Override
    public TagVO createTag(String tagName, String slug) {
        if (tagName == null || tagName.isBlank()) throw new BusinessException(400, "tagName 不能为空");
        net.avery.averyblog.entity.Tag tag = new net.avery.averyblog.entity.Tag();
        tag.setName(tagName);
        tag.setSlug(slug);
        tag.setCreatedAt(LocalDateTime.now());
        tagMapper.insert(tag);
        TagVO vo = new TagVO();
        vo.setTagId(tag.getId());
        vo.setTagName(tag.getName());
        vo.setSlug(tag.getSlug());
        vo.setArticleCount(0);
        try { redisService.deleteByPattern("tag*"); } catch (Exception ignored) {}
        try { redisService.deleteByPattern("blog:tags:*"); } catch (Exception ignored) {}
        return vo;
    }
    @Override
    public void deleteTag(Integer tagId) {
        if (tagId == null) throw new BusinessException(400, "tagId 不能为空");
        tagMapper.deleteById(tagId);
        try { redisService.deleteByPattern("tag*"); } catch (Exception ignored) {}
    }
    @Override
    public List<TagVO> getAdminTags() {
        List<net.avery.averyblog.entity.Tag> tags = tagMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<net.avery.averyblog.entity.Tag>());
        List<TagVO> result = new ArrayList<>();
        if (tags != null) for (net.avery.averyblog.entity.Tag t : tags) {
            TagVO v = new TagVO();
            v.setTagId(t.getId());
            v.setTagName(t.getName());
            v.setSlug(t.getSlug());
            v.setArticleCount(0);
            result.add(v);
        }
        return result;
    }
    @Override
    public CategoryVO createCategory(CategoryVO dto) {
        if (dto == null || dto.getCategoryName() == null || dto.getCategoryName().isBlank()) throw new BusinessException(400, "categoryName 不能为空");
        net.avery.averyblog.entity.Category c = new net.avery.averyblog.entity.Category();
        c.setName(dto.getCategoryName());
        c.setSlug(dto.getSlug());
        c.setParentId(dto.getParentId() == null ? 0 : dto.getParentId());
        c.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        c.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        c.setCreatedAt(LocalDateTime.now());
        categoryMapper.insert(c);
        dto.setCategoryId(c.getId());
        dto.setArticleCount(0);
        try {
            redisService.deleteByPattern("blog:categories:*");
            redisService.deleteByPattern("categories:*");
        } catch (Exception ignored) {}
        return dto;
    }
    @Override
    public void updateCategory(Integer categoryId, CategoryVO dto) {
        if (categoryId == null) throw new BusinessException(400, "categoryId 不能为空");
        net.avery.averyblog.entity.Category c = categoryMapper.selectById(categoryId);
        if (c == null) throw new BusinessException(404, "分类不存在");
        if (dto.getCategoryName() != null) c.setName(dto.getCategoryName());
        if (dto.getSlug() != null) c.setSlug(dto.getSlug());
        if (dto.getParentId() != null) c.setParentId(dto.getParentId());
        if (dto.getSortOrder() != null) c.setSortOrder(dto.getSortOrder());
        if (dto.getStatus() != null) c.setStatus(dto.getStatus());
        c.setUpdatedAt(LocalDateTime.now());
        categoryMapper.updateById(c);
        try {
            redisService.deleteByPattern("blog:categories:*");
            redisService.deleteByPattern("categories:*");
        } catch (Exception ignored) {}
    }
    @Override
    public void deleteCategory(Integer categoryId) {
        if (categoryId == null) throw new BusinessException(400, "categoryId 不能为空");
        categoryMapper.deleteById(categoryId);
        try {
            redisService.deleteByPattern("blog:categories:*");
            redisService.deleteByPattern("categories:*");
        } catch (Exception ignored) {}
    }
    @Override
    public List<CategoryVO> getAdminCategories() {
        List<net.avery.averyblog.entity.Category> cats = categoryMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<net.avery.averyblog.entity.Category>());
        List<CategoryVO> list = new ArrayList<>();
        if (cats != null) for (net.avery.averyblog.entity.Category c : cats) {
            CategoryVO v = new CategoryVO();
            v.setCategoryId(c.getId());
            v.setCategoryName(c.getName());
            v.setSlug(c.getSlug());
            v.setParentId(c.getParentId());
            v.setSortOrder(c.getSortOrder());
            v.setStatus(c.getStatus());
            v.setArticleCount(0);
            list.add(v);
        }
        return list;
    }
    @Override
    public AdminLoginVO adminLogin(AdminLoginDTO dto,String ip) {
        boolean pass = captchaUtil.matchCaptcha(dto.getCaptchaKey(),dto.getCaptchaCode());
        if(!pass){
            throw new BusinessException("验证码错误");
        }
        Admin admin = adminMapper.selectOne(new LambdaQueryWrapper<Admin>().eq(Admin::getUsername,dto.getUsername()));
        if(admin == null){
            throw new BusinessException("管理员不存在");
        }
        if(!passwordEncoder.matches(dto.getPassword(),admin.getPassword())){
            throw new BusinessException("密码错误");
        }
        CustomUserDetails cud = new CustomUserDetails(admin);
        String access = jwtUtil.generateAccessToken(cud);
        String refresh = jwtUtil.generateRefreshToken(cud);
        redisService.setRefreshToken(String.valueOf(admin.getId()),refresh, jwtUtil.getRefreshTokenExpire());
        admin.setLastLoginIp(ip);
        admin.setLastLoginTime(LocalDateTime.now());
        admin.setLoginCount(admin.getLoginCount()+1);
        adminMapper.updateById(admin);
        AdminInfoVO adminInfoVO = new AdminInfoVO();
        AdminLoginVO adminLoginVO = new AdminLoginVO();
        adminInfoVO.setUsername(admin.getUsername());
        adminInfoVO.setAdminId(admin.getId());
        adminInfoVO.setRole(admin.getRole());
        adminLoginVO.setAdminInfo(adminInfoVO);
        adminLoginVO.setAccessToken(access);
        adminLoginVO.setRefreshToken(refresh);
        adminLoginVO.setTokenType("JWT");
        adminLoginVO.setRefreshTokenExpire(jwtUtil.getRefreshTokenExpire());
        adminLoginVO.setAccessTokenExpire(jwtUtil.getAccessTokenExpire());
        return adminLoginVO;
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminLogout(AdminLogoutDTO dto, String accessToken) {
        String refreshToken = dto.getRefreshToken();
        if (accessToken == null || accessToken.isBlank()) {
            throw new BusinessException(401, "无效的登录状态");
        }
        String userId = String.valueOf(jwtUtil.getUserId(accessToken));
        Long expSeconds = jwtUtil.getAccessTokenExpire();
        if (userId == null || expSeconds == null) {
            throw new BusinessException(401, "Token 已损坏");
        }
        long remainSeconds = expSeconds - System.currentTimeMillis() / 1000;
        if (remainSeconds > 0) {
            redisTemplate.opsForValue()
                    .set(ACCESS_TOKEN_BLACKLIST + accessToken, "1", remainSeconds, TimeUnit.SECONDS);
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            long refreshExp = jwtUtil.getRefreshTokenExpire();
            long remain = refreshExp - System.currentTimeMillis() / 1000;
            if (remain > 0) {
                redisTemplate.opsForValue()
                        .set(REFRESH_TOKEN_BLACKLIST + refreshToken, "1", remain, TimeUnit.SECONDS);
            }
        }
        SecurityContextHolder.clearContext();
    }
    @Override
    public AdminRefreshTokenVO refresh(String refreshToken) {
        if (jwtUtil.isExpired(refreshToken)) {
            throw new BusinessException("refresh token 已过期");
        }
        Integer adminId = jwtUtil.getUserId(refreshToken);
        if (adminId == null) {
            throw new BusinessException(400,"非法 token");
        }
        String cached = redisService.getRefreshToken(String.valueOf(adminId));
        if (!refreshToken.equals(cached)) {
            throw new BusinessException("refresh token 不匹配");
        }
        Admin admin = adminMapper.selectById(adminId);
        if (admin== null) {
            throw new BusinessException("用户无效");
        }
        CustomUserDetails cud = new CustomUserDetails(admin);
        String newAccess = jwtUtil.generateAccessToken(cud);
        String newRefresh = jwtUtil.generateRefreshToken(cud);
        redisService.setRefreshToken(String.valueOf(adminId), newRefresh, jwtUtil.getRefreshTokenExpire());
        AdminRefreshTokenVO adminRefreshTokenVO = new AdminRefreshTokenVO();
        adminRefreshTokenVO.setAccessToken(newAccess);
        adminRefreshTokenVO.setAccessTokenExpire(jwtUtil.getAccessTokenExpire());
        adminRefreshTokenVO.setRefreshToken(newRefresh);
        return adminRefreshTokenVO;
    }
    @Override
    public PendingCommentsVO getPendingComments(Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        PendingCommentsVO vo = new PendingCommentsVO();
        Page<Comment> page = new Page<>(pn, ps);
        page.addOrder(com.baomidou.mybatisplus.core.metadata.OrderItem.desc("created_at"));
        LambdaQueryWrapper<Comment> qw = new LambdaQueryWrapper<>();
        qw.eq(Comment::getDeleted, 0);
        qw.ne(Comment::getStatus, 1);
        IPage<Comment> commentPage = commentMapper.selectPage(page, qw);
        List<Comment> comments = commentPage.getRecords();
        if (comments == null || comments.isEmpty()) {
            vo.setPendingCommentVOList(Collections.emptyList());
            vo.setTotal((int) commentPage.getTotal());
            vo.setPageNum(pn);
            vo.setPageSize(ps);
            return vo;
        }
        Set<Integer> userIds = new HashSet<>();
        Set<Integer> articleIds = new HashSet<>();
        for (Comment c : comments) {
            if (c.getUserId() != null) userIds.add(c.getUserId());
            if (c.getArticleId() != null) articleIds.add(c.getArticleId());
        }
        Map<Integer, User> cachedUsers = new HashMap<>();
        Map<Integer, Articles> cachedArticles = new HashMap<>();
        List<Integer> missUser = new ArrayList<>();
        List<Integer> missArticle = new ArrayList<>();
        for (Integer uid : userIds) {
            User u = redisService.getObject("user" + uid, User.class);
            if (u != null) cachedUsers.put(uid, u);
            else missUser.add(uid);
        }
        for (Integer aid : articleIds) {
            Articles a = redisService.getObject("article" + aid, Articles.class);
            if (a != null) cachedArticles.put(aid, a);
            else missArticle.add(aid);
        }
        if (!missUser.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(missUser);
            if (users != null) {
                for (User u : users) {
                    if (u != null) {
                        cachedUsers.put(u.getId(), u);
                        redisService.setObject("user" + u.getId(), u, 30, TimeUnit.MINUTES);
                    }
                }
            }
        }
        if (!missArticle.isEmpty()) {
            List<Articles> arts = articlesMapper.selectBatchIds(missArticle);
            if (arts != null) {
                for (Articles a : arts) {
                    if (a != null) {
                        cachedArticles.put(a.getId(), a);
                        redisService.setObject("article" + a.getId(), a, 30, TimeUnit.MINUTES);
                    }
                }
            }
        }
        List<PendingCommentVO> pendingList = new ArrayList<>();
        for (Comment c : comments) {
            PendingCommentVO pc = new PendingCommentVO();
            pc.setCommentId(c.getId());
            pc.setContent(c.getContent());
            pc.setPublishDate(c.getCreatedAt());
            User u = cachedUsers.get(c.getUserId());
            AuthorVO author = new AuthorVO();
            if (u != null) {
                author.setUserId(u.getId());
                author.setUsername(u.getUsername());
                author.setNickname(u.getNickname());
                if (u.getAvatar() != null) {
                    try {
                        author.setAvatar(minioStorageService.getPresignedUrl(u.getAvatar()));
                    } catch (Exception e) {
                        author.setAvatar(u.getAvatar()); // 失败时使用原始路�?
                    }
                }
            } else {
                author.setUserId(c.getUserId());
            }
            pc.setUser(author);
            Articles art = cachedArticles.get(c.getArticleId());
            ArticleTitleVO at = new ArticleTitleVO();
            if (art != null) {
                at.setArticleId(art.getId());
                at.setTitle(art.getTitle());
            } else {
                at.setArticleId(c.getArticleId());
            }
            pc.setArticleTitle(at);
            pendingList.add(pc);
        }
        vo.setPendingCommentVOList(pendingList);
        vo.setTotal((int) commentPage.getTotal());
        vo.setPageNum(pn);
        vo.setPageSize(ps);
        return vo;
    }
    @Override
    @Transactional
    public void approveComment(Integer commentId, ApproveCommentDTO dto) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(404, "评论不存在");
        }
        String statusStr = dto.getStatus();
        if (statusStr == null || statusStr.isBlank()) {
            throw new BusinessException(400, "缺少 status 参数");
        }
        int newStatus;
        if ("approved".equalsIgnoreCase(statusStr)) {
            newStatus = 1; // 通过
        } else if ("rejected".equalsIgnoreCase(statusStr)) {
            newStatus = 2; // 拒绝
        } else {
            throw new BusinessException(400, "非法�?status 值，支持: approved / rejected");
        }
        Integer adminId = null;
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails cud) {
            adminId = cud.getUserId();
        }
        if (Objects.equals(comment.getStatus(), newStatus)) {
            return;
        }
        Integer oldStatus = comment.getStatus();
        comment.setStatus(newStatus);
        comment.setUpdatedAt(LocalDateTime.now());
        commentMapper.updateById(comment);
        if (newStatus == 1) {
            Integer articleId = comment.getArticleId();
            if (articleId != null) {
                Articles article = articlesMapper.selectById(articleId);
                if (article != null) {
                    int oldCount = article.getCommentCount() == null ? 0 : article.getCommentCount();
                    article.setCommentCount(oldCount + 1);
                    articlesMapper.updateById(article);

                    Articles latest = articlesMapper.selectById(articleId);
                    if (latest != null) {
                        redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
                    }
                }
            }
        }
        ReviewLog reviewLog = new ReviewLog();
        reviewLog.setReviewType("comment");
        reviewLog.setUserId(comment.getUserId());
        reviewLog.setOldValue(oldStatus == null ? null : String.valueOf(oldStatus));
        reviewLog.setNewValue(String.valueOf(newStatus));
        reviewLog.setAdminId(adminId);
        reviewLog.setStatus(newStatus);
        reviewLog.setRemark(dto.getReason());
        reviewLog.setCreatedAt(LocalDateTime.now());
        reviewLog.setReviewedAt(LocalDateTime.now());
        reviewLogMapper.insert(reviewLog);
        try {
            redisService.deleteByPattern("PendingCommentsVO*");
        } catch (Exception ignored) {
        }
    }
    @Override
    public PendingAvatarsVO getPendingAvatars(Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        PendingAvatarsVO vo = new PendingAvatarsVO();
        Page<User> page = new Page<>(pn, ps);
        page.addOrder(com.baomidou.mybatisplus.core.metadata.OrderItem.desc("updated_at"));
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.eq(User::getDeleted, 0);
        qw.eq(User::getAvatarStatus, 1);
        IPage<User> userPage = userMapper.selectPage(page, qw);
        List<User> users = userPage.getRecords();
        List<PendingAvatarVO> list = new ArrayList<>();
        if (users != null && !users.isEmpty()) {
            for (User u : users) {
                PendingAvatarVO p = new PendingAvatarVO();
                p.setReviewId(u.getId());
                p.setUserId(u.getId());
                p.setUsername(u.getUsername());
                p.setCurrentAvatar(u.getAvatar());
                p.setNewAvatar(u.getRandomKey());
                p.setApplyTime(u.getUpdateAt());
                list.add(p);
            }
        }
        vo.setPendingAvatarVOList(list);
        vo.setTotal((int) userPage.getTotal());
        vo.setPageNum(pn);
        vo.setPageSize(ps);
        return vo;
    }
    @Override
    public PendingNicknamesVO getPendingNicknames(Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        PendingNicknamesVO vo = new PendingNicknamesVO();
        Page<User> page = new Page<>(pn, ps);
        page.addOrder(com.baomidou.mybatisplus.core.metadata.OrderItem.desc("updated_at"));
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.eq(User::getDeleted, 0);
        qw.eq(User::getNicknameStatus, 1);
        IPage<User> userPage = userMapper.selectPage(page, qw);
        List<User> users = userPage.getRecords();
        List<PendingNicknameVO> list = new ArrayList<>();
        if (users != null && !users.isEmpty()) {
            for (User u : users) {
                PendingNicknameVO p = new PendingNicknameVO();
                p.setReviewId(u.getId());
                p.setUserId(u.getId());
                p.setUsername(u.getUsername());
                p.setCurrentNickname(u.getNickname());
                p.setNewNickname(u.getRandomKey());
                p.setApplyTime(u.getUpdateAt());
                list.add(p);
            }
        }
        vo.setPendingNicknameVOList(list);
        vo.setTotal((int) userPage.getTotal());
        vo.setPageNum(pn);
        vo.setPageSize(ps);
        return vo;
    }
    @Override
    @Transactional
    public void approveAvatar(Integer reviewId, ApproveReviewDTO dto) {
        User user = userMapper.selectById(reviewId);
        if (user == null) throw new BusinessException(404, "用户不存在");
        String statusStr = dto.getStatus();
        if (statusStr == null || statusStr.isBlank()) throw new BusinessException(400, "缺少 status 参数");
        int newStatus = "approved".equalsIgnoreCase(statusStr) ? 2 : 3;
        if (Objects.equals(user.getAvatarStatus(), newStatus)) return;
        Integer old = user.getAvatarStatus();
        user.setAvatarStatus(newStatus);
        user.setUpdateAt(LocalDateTime.now());
        userMapper.updateById(user);
        if (newStatus == 2) {
            String temp = user.getRandomKey();
            if (temp != null && !temp.isBlank()) {
                user.setAvatar(temp);
                userMapper.updateById(user);
                redisService.delete("user:profile:" + user.getId());
            }
        }
        Integer adminId = null;
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails cud) adminId = cud.getUserId();
        ReviewLog reviewLog = new ReviewLog();
        reviewLog.setReviewType("avatar");
        reviewLog.setUserId(user.getId());
        reviewLog.setOldValue(old == null ? null : String.valueOf(old));
        reviewLog.setNewValue(String.valueOf(newStatus));
        reviewLog.setAdminId(adminId);
        reviewLog.setStatus(newStatus);
        reviewLog.setRemark(dto.getReason());
        reviewLog.setCreatedAt(LocalDateTime.now());
        reviewLog.setReviewedAt(LocalDateTime.now());
        reviewLogMapper.insert(reviewLog);
        try { redisService.deleteByPattern("PendingAvatarsVO*"); } catch (Exception ignored) {}
    }
    @Override
    @Transactional
    public void approveNickname(Integer reviewId, ApproveReviewDTO dto) {
        User user = userMapper.selectById(reviewId);
        if (user == null) throw new BusinessException(404, "用户不存在");
        String statusStr = dto.getStatus();
        if (statusStr == null || statusStr.isBlank()) throw new BusinessException(400, "缺少 status 参数");
        int newStatus = "approved".equalsIgnoreCase(statusStr) ? 2 : 3; // 2-已修�?3-未通过
        if (Objects.equals(user.getNicknameStatus(), newStatus)) return;
        Integer old = user.getNicknameStatus();
        user.setNicknameStatus(newStatus);
        user.setUpdateAt(LocalDateTime.now());
        userMapper.updateById(user);
        if (newStatus == 2) {
            String temp = user.getRandomKey();
            if (temp != null && !temp.isBlank()) {
                user.setNickname(temp);
                userMapper.updateById(user);
                redisService.delete("user:profile:" + user.getId());
            }
        }
        Integer adminId = null;
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails cud) adminId = cud.getUserId();
        ReviewLog reviewLog = new ReviewLog();
        reviewLog.setReviewType("nickname");
        reviewLog.setUserId(user.getId());
        reviewLog.setOldValue(old == null ? null : String.valueOf(old));
        reviewLog.setNewValue(String.valueOf(newStatus));
        reviewLog.setAdminId(adminId);
        reviewLog.setStatus(newStatus);
        reviewLog.setRemark(dto.getReason());
        reviewLog.setCreatedAt(LocalDateTime.now());
        reviewLog.setReviewedAt(LocalDateTime.now());
        reviewLogMapper.insert(reviewLog);
        try { redisService.deleteByPattern("PendingNicknamesVO*"); } catch (Exception ignored) {}
    }
    @Override
    public ArticlesVO getAdminArticles(Integer pageNum, Integer pageSize, String status, String keyword, Integer authorId) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 10 : pageSize;
        Page<Articles> page = new Page<>(pn, ps);
        page.addOrder(OrderItem.desc("published_at"));
        LambdaQueryWrapper<Articles> qw = new LambdaQueryWrapper<>();
        qw.eq(Articles::getDeleted, 0);
        if (status != null && !status.isBlank()) {
            switch (status.toLowerCase()) {
                case "published":
                    qw.eq(Articles::getStatus, 1);
                    break;
                case "draft":
                    qw.eq(Articles::getStatus, 0);
                    break;
                case "hidden":
                    qw.eq(Articles::getStatus, 2);
                    break;
                default:
            }
        }
        if (authorId != null) {
            qw.eq(Articles::getAuthorId, authorId);
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Articles::getTitle, keyword).or().like(Articles::getSummary, keyword));
        }
        IPage<Articles> articlePage = articlesMapper.selectPage(page, qw);
        List<Articles> records = articlePage.getRecords();
        List<net.avery.averyblog.vo.ArticleVO> voList = new ArrayList<>();
        if (records != null && !records.isEmpty()) {
            // 批量查询作者信�?
            Set<Integer> uids = new HashSet<>();
            for (Articles a : records) if (a.getAuthorId() != null) uids.add(a.getAuthorId());
            Map<Integer, User> users = new HashMap<>();
            if (!uids.isEmpty()) {
                List<User> us = userMapper.selectBatchIds(new ArrayList<>(uids));
                if (us != null) for (User u : us) users.put(u.getId(), u);
            }
            for (Articles a : records) {
                ArticleVO item = new ArticleVO();
                item.setArticleId(a.getId());
                item.setTitle(a.getTitle());
                item.setSummary(a.getSummary());
                item.setCoverImage(a.getCoverImage());
                item.setViewCount(a.getViewCount());
                item.setCommentCount(a.getCommentCount());
                item.setFavoriteCount(a.getCollectCount());
                item.setLikeCount(a.getLikeCount());
                item.setPublishDate(a.getPublishedAt());
                item.setUpdateDate(a.getUpdatedAt());
                item.setArticlesStatus(a.getArticlesStatus());
                AuthorVO auth = new AuthorVO();
                User u = users.get(a.getAuthorId());
                if (u != null) {
                    auth.setUserId(u.getId());
                    auth.setUsername(u.getUsername());
                } else if (a.getAuthorId() != null) {
                    auth.setUserId(a.getAuthorId());
                }
                item.setAuthor(auth);
                voList.add(item);
            }
        }
        ArticlesVO articlesVO = new ArticlesVO();
        articlesVO.setArticleVOList(voList);
        articlesVO.setTotal((int) articlePage.getTotal());
        articlesVO.setPageNum(pn);
        articlesVO.setPageSize(ps);
        return articlesVO;
    }
    @Override
    public ArticlesVO getPendingReviewArticles(Integer pageNum, Integer pageSize, String keyword, Integer authorId) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 10 : pageSize;
        Page<Articles> page = new Page<>(pn, ps);
        page.addOrder(OrderItem.desc("created_at"));
        LambdaQueryWrapper<Articles> qw = new LambdaQueryWrapper<>();
        qw.eq(Articles::getDeleted, 0);
        qw.in(Articles::getArticlesStatus, 1, 3);
        if (authorId != null) {
            qw.eq(Articles::getAuthorId, authorId);
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Articles::getTitle, keyword).or().like(Articles::getSummary, keyword));
        }
        IPage<Articles> articlePage = articlesMapper.selectPage(page, qw);
        List<Articles> records = articlePage.getRecords();
        List<net.avery.averyblog.vo.ArticleVO> voList = new ArrayList<>();
        if (records != null && !records.isEmpty()) {
            Set<Integer> uids = new HashSet<>();
            for (Articles a : records) if (a.getAuthorId() != null) uids.add(a.getAuthorId());
            Map<Integer, User> users = new HashMap<>();
            if (!uids.isEmpty()) {
                List<User> us = userMapper.selectBatchIds(new ArrayList<>(uids));
                if (us != null) for (User u : us) users.put(u.getId(), u);
            }
            for (Articles a : records) {
                ArticleVO item = new ArticleVO();
                item.setArticleId(a.getId());
                item.setTitle(a.getTitle());
                item.setSummary(a.getSummary());
                item.setCoverImage(a.getCoverImage());
                item.setViewCount(a.getViewCount());
                item.setCommentCount(a.getCommentCount());
                item.setFavoriteCount(a.getCollectCount());
                item.setLikeCount(a.getLikeCount());
                item.setPublishDate(a.getPublishedAt());
                item.setUpdateDate(a.getUpdatedAt());
                item.setArticlesStatus(a.getArticlesStatus());
                AuthorVO auth = new AuthorVO();
                User u = users.get(a.getAuthorId());
                if (u != null) {
                    auth.setUserId(u.getId());
                    auth.setUsername(u.getUsername());
                } else if (a.getAuthorId() != null) {
                    auth.setUserId(a.getAuthorId());
                }
                item.setAuthor(auth);
                voList.add(item);
            }
        }
        ArticlesVO articlesVO = new ArticlesVO();
        articlesVO.setArticleVOList(voList);
        articlesVO.setTotal((int) articlePage.getTotal());
        articlesVO.setPageNum(pn);
        articlesVO.setPageSize(ps);
        return articlesVO;
    }
    @Override
    @Transactional
    public void updateArticleStatus(Integer articleId, Integer status) {
        if (articleId == null) throw new BusinessException(400, "articleId 不能为空");
        if (status == null) throw new BusinessException(400, "status 不能为空");
        Articles article = articlesMapper.selectById(articleId);
        if (article == null) throw new BusinessException(404, "文章不存在");
        article.setArticlesStatus(status);
        article.setUpdatedAt(LocalDateTime.now());
        if (status == 1 && article.getPublishedAt() == null) {
            article.setPublishedAt(LocalDateTime.now());
        }
        articlesMapper.updateById(article);
        Articles latest = articlesMapper.selectById(articleId);
        if (latest != null) {
            redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
        }
        try {
            redisService.deleteByPattern("AdminArticlesVO*");
            redisService.deleteByPattern("articles*");
            redisService.deleteByPattern("hotArticles*");
            redisService.deleteByPattern("recommendArticles*");
            redisService.deleteByPattern("tags*");
            redisService.deleteByPattern("categories*");
        } catch (Exception e) {
        }
    }
    @Override
    @Transactional
    public void approveArticle(Integer articleId, Integer articlesStatus, String reviewReason) {
        if (articleId == null) throw new BusinessException(400, "articleId 不能为空");
        if (articlesStatus == null) throw new BusinessException(400, "articlesStatus 不能为空");
        if (articlesStatus != 2 && articlesStatus != 3) {
            throw new BusinessException(400, "审核状态只能是2（审核成功）�?（审核失败）");
        }
        Articles article = articlesMapper.selectById(articleId);
        if (article == null) throw new BusinessException(404, "文章不存在");
        article.setArticlesStatus(articlesStatus);
        article.setUpdatedAt(LocalDateTime.now());
        articlesMapper.updateById(article);
        Articles latest = articlesMapper.selectById(articleId);
        if (latest != null) {
            redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
        }
        try {
            redisService.deleteByPattern("AdminArticlesVO*");
            redisService.deleteByPattern("articles*");
            redisService.deleteByPattern("hotArticles*");
            redisService.deleteByPattern("recommendArticles*");
            redisService.deleteByPattern("tags*");
            redisService.deleteByPattern("categories*");
        } catch (Exception e) {
        }
    }
    @Override
    @Transactional
    public void updateArticleByAdmin(Integer articleId, PublishArticleDTO dto) {
        if (articleId == null) throw new BusinessException(400, "articleId 不能为空");
        Articles article = articlesMapper.selectById(articleId);
        if (article == null) throw new BusinessException(404, "文章不存在");
        if (dto.getCategoryId() != null && categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BusinessException(400, "分类不存在");
        }
        if (dto.getTitle() != null) article.setTitle(dto.getTitle());
        if (dto.getContent() != null) article.setContent(dto.getContent());
        if (dto.getSummary() != null) article.setSummary(dto.getSummary());
        if (dto.getCoverImage() != null) article.setCoverImage(dto.getCoverImage());
        if (dto.getCategoryId() != null) article.setCategoryId(dto.getCategoryId());
        if (dto.getIsPublic() != null) article.setStatus(dto.getIsPublic() ? 1 : 0);
        article.setUpdatedAt(LocalDateTime.now());
        if (article.getStatus() == 1 && article.getPublishedAt() == null) {
            article.setPublishedAt(LocalDateTime.now());
        }
        articlesMapper.updateById(article);
        articleTagMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId));
        if (dto.getTagIds() != null && !dto.getTagIds().isEmpty()) {
            for (Integer tagId : dto.getTagIds()) {
                ArticleTag at = new ArticleTag();
                at.setArticleId(articleId);
                at.setTagId(tagId);
                at.setCreatedAt(LocalDateTime.now());
                articleTagMapper.insert(at);
            }
        }
        Articles latest = articlesMapper.selectById(articleId);
        if (latest != null) redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
        List<ArticleTag> tags = articleTagMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId));
        List<TagsVO> tagsVOList = new ArrayList<>();
        if (tags != null && !tags.isEmpty()) {
            for (ArticleTag at : tags) {
                TagsVO t = new TagsVO();
                t.setTagId(at.getTagId());
                String tagName = redisService.get("tagName:" + at.getTagId());
                if (tagName == null) {
                    var tag = tagMapper.selectById(at.getTagId());
                    tagName = tag != null ? tag.getName() : null;
                    if (tagName != null) redisService.set("tagName:" + at.getTagId(), tagName, 60, TimeUnit.MINUTES);
                }
                t.setTagName(tagName);
                tagsVOList.add(t);
            }
        }
        redisService.setArticleTagsCache(articleId, tagsVOList);
        try { redisService.deleteByPattern("AdminArticlesVO*"); } catch (Exception ignored) {}
    }
    @Override
    public PublishArticleDTO getAdminArticleDetail(Integer articleId) {
        Articles article = articlesMapper.selectById(articleId);
        if (article == null) throw new BusinessException(404, "文章不存在");
        PublishArticleDTO dto = new PublishArticleDTO();
        dto.setTitle(article.getTitle());
        dto.setContent(article.getContent());
        dto.setSummary(article.getSummary());
        dto.setCoverImage(article.getCoverImage());
        dto.setCategoryId(article.getCategoryId());
        dto.setIsPublic(article.getStatus() != null && article.getStatus() == 1);
        List<ArticleTag> tags = articleTagMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId));
        if (tags != null && !tags.isEmpty()) {
            List<Integer> tagIds = new ArrayList<>();
            for (ArticleTag at : tags) tagIds.add(at.getTagId());
            dto.setTagIds(tagIds);
        }
        return dto;
    }
    @Override
    public StatsVO getStats() {
        StatsVO stats = new StatsVO();
        Long articleCountLong = articlesMapper.selectCount(new LambdaQueryWrapper<Articles>()
                .eq(Articles::getDeleted, 0)
                .eq(Articles::getStatus, 1));
        stats.setArticleCount(articleCountLong != null ? articleCountLong.intValue() : 0);
        Long userCountLong = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getDeleted, 0));
        stats.setUserCount(userCountLong != null ? userCountLong.intValue() : 0);
        Long commentCountLong = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getStatus, 1)
                .eq(Comment::getDeleted, 0));
        stats.setCommentCount(commentCountLong != null ? commentCountLong.intValue() : 0);
        Long pendingReviewsLong = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getStatus, 0)
                .eq(Comment::getDeleted, 0));
        stats.setPendingReviews(pendingReviewsLong != null ? pendingReviewsLong.intValue() : 0);
        LocalDate today = LocalDate.now();
        Long todayArticlesLong = articlesMapper.selectCount(new LambdaQueryWrapper<Articles>()
                .eq(Articles::getDeleted, 0)
                .eq(Articles::getStatus, 1)
                .ge(Articles::getCreatedAt, today.atStartOfDay())
                .lt(Articles::getCreatedAt, today.plusDays(1).atStartOfDay()));
        stats.setTodayArticles(todayArticlesLong != null ? todayArticlesLong.intValue() : 0);
        Long todayCommentsLong = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getDeleted, 0)
                .ge(Comment::getCreatedAt, today.atStartOfDay())
                .lt(Comment::getCreatedAt, today.plusDays(1).atStartOfDay()));
        stats.setTodayComments(todayCommentsLong != null ? todayCommentsLong.intValue() : 0);
        return stats;
    }
}

