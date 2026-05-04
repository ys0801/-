package com.heima.article.controller.v1;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.heima.article.mapper.ApArticleContentMapper;
import com.heima.article.service.ApArticleService;
import com.heima.article.service.ArticleFreemarkerService;
import com.heima.model.article.pojos.ApArticle;
import com.heima.model.article.pojos.ApArticleContent;
import com.heima.model.common.dtos.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/article/static")
public class ArticleStaticController {

    @Resource
    private ApArticleService apArticleService;

    @Resource
    private ApArticleContentMapper apArticleContentMapper;

    @Resource
    private ArticleFreemarkerService articleFreemarkerService;

    /**
     * 批量生成静态页面
     * 访问地址：http://localhost:51802/api/v1/article/static/regenerate
     */
    @GetMapping("/regenerate")
    public ResponseResult regenerateStaticPages() {
        log.info("开始批量生成静态页面...");

        // 1. 查询所有static_url为空的文章
        List<ApArticle> articles = apArticleService.list(
            Wrappers.<ApArticle>lambdaQuery()
                .isNull(ApArticle::getStaticUrl)
        );

        log.info("找到{}篇需要生成静态页面的文章", articles.size());

        int successCount = 0;
        int failCount = 0;

        // 2. 为每篇文章生成静态页面
        for (ApArticle article : articles) {
            try {
                // 获取文章内容
                ApArticleContent content = apArticleContentMapper.selectOne(
                    Wrappers.<ApArticleContent>lambdaQuery()
                        .eq(ApArticleContent::getArticleId, article.getId())
                );

                if (content != null && content.getContent() != null) {
                    // 生成静态页面
                    articleFreemarkerService.buildArticleToMinIO(article, content.getContent());
                    successCount++;
                    log.info("文章[{}]静态页面生成成功", article.getTitle());
                } else {
                    failCount++;
                    log.warn("文章[{}]内容为空，跳过", article.getTitle());
                }
            } catch (Exception e) {
                failCount++;
                log.error("文章[{}]静态页面生成失败: {}", article.getTitle(), e.getMessage());
            }
        }

        log.info("静态页面生成完成！成功:{}篇，失败:{}篇", successCount, failCount);

        return ResponseResult.okResult("静态页面生成完成！成功:" + successCount + "篇，失败:" + failCount + "篇");
    }
}
