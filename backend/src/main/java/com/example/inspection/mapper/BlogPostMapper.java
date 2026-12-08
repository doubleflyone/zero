package com.example.inspection.mapper;

import com.example.inspection.model.BlogPost;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Optional;

@Mapper
public interface BlogPostMapper {
    @Select("SELECT id, title, summary, content, cover_image, author, published_at " +
            "FROM blog_posts ORDER BY published_at DESC, id DESC")
    List<BlogPost> findAll();

    @Select("SELECT id, title, " +
            "CASE WHEN summary IS NOT NULL AND TRIM(summary) <> '' THEN summary ELSE LEFT(content, 300) END AS summary, " +
            "cover_image, author, published_at " +
            "FROM blog_posts ORDER BY published_at DESC, id DESC LIMIT #{limit} OFFSET #{offset}")
    List<BlogPost> findPageSummaries(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM blog_posts")
    long count();

    @Select("SELECT cover_image, content FROM blog_posts")
    List<BlogPost> findAllImageReferences();

    @Select("SELECT id, title, summary, content, cover_image, author, published_at " +
            "FROM blog_posts WHERE id = #{id}")
    Optional<BlogPost> findById(Long id);

    @Insert("INSERT INTO blog_posts(title, summary, content, cover_image, author, published_at) " +
            "VALUES(#{title}, #{summary}, #{content}, #{coverImage}, #{author}, #{publishedAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(BlogPost post);

    @Update("UPDATE blog_posts SET title=#{title}, summary=#{summary}, content=#{content}, " +
            "cover_image=#{coverImage}, author=#{author}, published_at=#{publishedAt} WHERE id=#{id}")
    void update(BlogPost post);

    @Delete("DELETE FROM blog_posts WHERE id = #{id}")
    void deleteById(Long id);
}
