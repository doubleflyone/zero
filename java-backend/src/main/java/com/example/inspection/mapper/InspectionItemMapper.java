package com.example.inspection.mapper;

import com.example.inspection.model.InspectionItem;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Optional;

@Mapper
public interface InspectionItemMapper {
    @Select("SELECT * FROM inspection_items ORDER BY satellite ASC, category ASC, sort_order ASC")
    List<InspectionItem> findAllOrderBySatelliteAndCategoryAndSortOrder();

    @Select("SELECT * FROM inspection_items WHERE satellite = #{satellite} ORDER BY sort_order ASC")
    List<InspectionItem> findBySatelliteOrderBySortOrderAsc(String satellite);

    @Select("SELECT * FROM inspection_items WHERE id = #{id}")
    Optional<InspectionItem> findById(Long id);

    @Insert("INSERT INTO inspection_items(satellite, category, name, sort_order) VALUES(#{satellite}, #{category}, #{name}, #{sortOrder})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(InspectionItem item);

    @Update("UPDATE inspection_items SET satellite=#{satellite}, category=#{category}, name=#{name}, sort_order=#{sortOrder} WHERE id=#{id}")
    void update(InspectionItem item);

    @Update("UPDATE inspection_items SET category = #{newCategory} WHERE satellite = #{satellite} AND category = #{oldCategory}")
    void updateCategoryBySatelliteAndCategory(@Param("satellite") String satellite, @Param("oldCategory") String oldCategory, @Param("newCategory") String newCategory);

    @Delete("DELETE FROM inspection_items WHERE id = #{id}")
    void deleteById(Long id);

    @Select("SELECT COUNT(*) FROM inspection_items")
    long count();
}
