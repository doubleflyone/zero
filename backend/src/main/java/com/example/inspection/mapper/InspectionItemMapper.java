    package com.example.inspection.mapper;

    import com.example.inspection.model.InspectionItem;
    import org.apache.ibatis.annotations.*;

    import java.util.List;
    import java.util.Optional;

    @Mapper
    public interface InspectionItemMapper {
        @Select("SELECT MAX(category_sort_order) FROM inspection_items WHERE satellite = #{satellite} AND category = #{category}")
        Integer getMaxCategorySortOrderBySatelliteAndCategory(@Param("satellite") String satellite, @Param("category") String category);

        @Select("SELECT MAX(category_sort_order) FROM inspection_items WHERE satellite = #{satellite}")
        Integer getMaxCategorySortOrderBySatellite(@Param("satellite") String satellite);

        @Select("SELECT MAX(sort_order) FROM inspection_items WHERE satellite = #{satellite} AND category = #{category}")
        Integer getMaxSortOrderBySatelliteAndCategory(@Param("satellite") String satellite, @Param("category") String category);

        @Select("SELECT id, satellite, category, name, sort_order, input_type, category_sort_order " +
                "FROM inspection_items " +
                "ORDER BY satellite ASC, category_sort_order ASC, sort_order ASC")
        List<InspectionItem> findAllOrderBySatelliteAndCategoryAndSortOrder();

        @Select("SELECT * FROM inspection_items WHERE satellite = #{satellite} ORDER BY category_sort_order ASC, sort_order ASC")
        List<InspectionItem> findBySatelliteOrderBySortOrderAsc(String satellite);

        @Select("SELECT * FROM inspection_items WHERE id = #{id}")
        Optional<InspectionItem> findById(Long id);

        @Insert("INSERT INTO inspection_items(satellite, category, name, sort_order, input_type, category_sort_order) " +
                "VALUES(#{satellite}, #{category}, #{name}, #{sortOrder}, #{inputType}, #{categorySortOrder})")
        @Options(useGeneratedKeys = true, keyProperty = "id")
        void insert(InspectionItem item);

        @Update("UPDATE inspection_items SET satellite=#{satellite}, category=#{category}, name=#{name}, " +
                "sort_order=#{sortOrder}, input_type=#{inputType}, category_sort_order=#{categorySortOrder} WHERE id=#{id}")
        void update(InspectionItem item);

        @Update({
                "<script>",
                "UPDATE inspection_items",
                "SET sort_order = CASE id",
                "<foreach collection='items' item='item'> WHEN #{item.id} THEN #{item.sortOrder} </foreach>",
                "ELSE sort_order END,",
                "category_sort_order = CASE id",
                "<foreach collection='items' item='item'> WHEN #{item.id} THEN #{item.categorySortOrder} </foreach>",
                "ELSE category_sort_order END",
                "WHERE satellite = #{satellite} AND id IN",
                "<foreach collection='items' item='item' open='(' separator=',' close=')'>#{item.id}</foreach>",
                "</script>"
        })
        void updateOrder(@Param("satellite") String satellite, @Param("items") List<InspectionItem> items);

        @Update("UPDATE inspection_items SET category = #{newCategory} WHERE satellite = #{satellite} AND category = #{oldCategory}")
        void updateCategoryBySatelliteAndCategory(@Param("satellite") String satellite,
                                                  @Param("oldCategory") String oldCategory,
                                                  @Param("newCategory") String newCategory);

        @Delete("DELETE FROM inspection_items WHERE id = #{id}")
        void deleteById(Long id);

        @Select("SELECT COUNT(*) FROM inspection_items")
        long count();
    }
