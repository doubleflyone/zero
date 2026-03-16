package com.example.inspection.mapper;

import com.example.inspection.model.DailyRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Optional;

@Mapper
public interface DailyRecordMapper {
    @Select("SELECT * FROM daily_records WHERE record_date = #{date}")
    @Results({
        @Result(property = "id", column = "id"),
        @Result(property = "date", column = "record_date"),
        @Result(property = "itemId", column = "item_id"),
        @Result(property = "itemName", column = "item_name"),
        @Result(property = "status00", column = "status_00"),
        @Result(property = "status08", column = "status_08"),
        @Result(property = "status16", column = "status_16"),
        @Result(property = "inspector00", column = "inspector_00"),
        @Result(property = "inspector08", column = "inspector_08"),
        @Result(property = "inspector16", column = "inspector_16")
    })
    List<DailyRecord> findByDate(String date);

    @Select("SELECT * FROM daily_records WHERE id = #{id}")
    @Results({
        @Result(property = "id", column = "id"),
        @Result(property = "date", column = "record_date"),
        @Result(property = "itemId", column = "item_id"),
        @Result(property = "itemName", column = "item_name"),
        @Result(property = "status00", column = "status_00"),
        @Result(property = "status08", column = "status_08"),
        @Result(property = "status16", column = "status_16"),
        @Result(property = "inspector00", column = "inspector_00"),
        @Result(property = "inspector08", column = "inspector_08"),
        @Result(property = "inspector16", column = "inspector_16")
    })
    Optional<DailyRecord> findById(String id);

    @Insert("INSERT INTO daily_records(id, record_date, satellite, category, item_id, item_name, status_00, status_08, status_16, inspector_00, inspector_08, inspector_16, remarks) " +
            "VALUES(#{id}, #{date}, #{satellite}, #{category}, #{itemId}, #{itemName}, #{status00}, #{status08}, #{status16}, #{inspector00}, #{inspector08}, #{inspector16}, #{remarks})")
    void insert(DailyRecord record);

    @Update("UPDATE daily_records SET status_00=#{status00}, status_08=#{status08}, status_16=#{status16}, " +
            "inspector_00=#{inspector00}, inspector_08=#{inspector08}, inspector_16=#{inspector16}, remarks=#{remarks}, " +
            "item_name=#{itemName}, category=#{category} WHERE id=#{id}")
    void update(DailyRecord record);

    @Delete("DELETE FROM daily_records WHERE id = #{id}")
    void deleteById(String id);
    
    @Delete("DELETE FROM daily_records WHERE record_date = #{date}")
    void deleteByDate(String date);
}
