package com.example.inspection.mapper;

import com.example.inspection.model.DailyRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Optional;

@Mapper
public interface DailyRecordMapper {

    @Select("SELECT * FROM daily_records WHERE record_date = #{date}")
    @Results(id = "dailyRecordMap", value = {
            @Result(property = "id", column = "id"),
            @Result(property = "date", column = "record_date"),
            @Result(property = "itemId", column = "item_id"),
            @Result(property = "itemName", column = "item_name"),
            @Result(property = "satellite", column = "satellite"),
            @Result(property = "category", column = "category"),
            @Result(property = "status_00", column = "status_00"),
            @Result(property = "status_08", column = "status_08"),
            @Result(property = "status_16", column = "status_16"),
            @Result(property = "inspector_00", column = "inspector_00"),
            @Result(property = "inspector_08", column = "inspector_08"),
            @Result(property = "inspector_16", column = "inspector_16"),
            @Result(property = "remarks", column = "remarks"),
            @Result(property = "inputType", column = "input_type")
    })
    List<DailyRecord> findByDate(String date);

    @Select("SELECT * FROM daily_records WHERE id = #{id}")
    @ResultMap("dailyRecordMap")
    Optional<DailyRecord> findById(String id);

    @Select("SELECT * FROM archived_daily_records WHERE record_date = #{date}")
    @ResultMap("dailyRecordMap")
    List<DailyRecord> findArchivedByDate(String date);

    @Select("SELECT * FROM archived_daily_records WHERE id = #{id}")
    @ResultMap("dailyRecordMap")
    Optional<DailyRecord> findArchivedById(String id);

    @Insert("INSERT INTO daily_records(" +
            "id, record_date, satellite, category, item_id, item_name, " +
            "status_00, status_08, status_16, inspector_00, inspector_08, inspector_16, remarks, input_type) " +
            "VALUES(" +
            "#{id}, #{date}, #{satellite}, #{category}, #{itemId}, #{itemName}, " +
            "#{status_00}, #{status_08}, #{status_16}, #{inspector_00}, #{inspector_08}, #{inspector_16}, #{remarks}, #{inputType}) " +
            "ON DUPLICATE KEY UPDATE id = id")
    void insert(DailyRecord record);

    @Update("UPDATE daily_records SET " +
            "status_00 = #{status_00}, " +
            "status_08 = #{status_08}, " +
            "status_16 = #{status_16}, " +
            "inspector_00 = #{inspector_00}, " +
            "inspector_08 = #{inspector_08}, " +
            "inspector_16 = #{inspector_16}, " +
            "remarks = #{remarks}, " +
            "input_type = #{inputType}, " +
            "item_name = #{itemName}, " +
            "satellite = #{satellite}, " +
            "category = #{category} " +
            "WHERE id = #{id}")
    void update(DailyRecord record);

    @Delete("DELETE FROM daily_records WHERE id = #{id}")
    void deleteById(String id);

    @Insert("INSERT INTO archived_daily_records (" +
            "id, record_date, satellite, category, item_id, item_name, " +
            "status_00, status_08, status_16, inspector_00, inspector_08, inspector_16, remarks, input_type) " +
            "SELECT id, record_date, satellite, category, item_id, item_name, " +
            "status_00, status_08, status_16, inspector_00, inspector_08, inspector_16, " +
            "remarks, input_type FROM daily_records WHERE record_date < #{cutoffDate} " +
            "ON DUPLICATE KEY UPDATE id = archived_daily_records.id")
    int archiveOldRecords(String cutoffDate);

    @Delete("DELETE FROM daily_records WHERE record_date < #{cutoffDate}")
    int deleteArchivedRecords(String cutoffDate);
}
