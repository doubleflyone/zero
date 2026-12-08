package com.example.inspection.service;

import com.example.inspection.mapper.DailyRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Periodically moves daily_records older than the configured retention
 * period into archived_daily_records, then removes them from the active
 * table so query performance stays stable as data accumulates.
 */
@Service
public class RecordRetentionService {
    private static final Logger log = LoggerFactory.getLogger(RecordRetentionService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final DailyRecordMapper recordMapper;
    private final int retentionDays;

    @Autowired
    public RecordRetentionService(DailyRecordMapper recordMapper,
                                  @Value("${app.record-retention-days:365}") int retentionDays) {
        this.recordMapper = recordMapper;
        this.retentionDays = retentionDays;
    }

    public boolean isArchivedDate(LocalDate date) {
        if (date == null || retentionDays <= 0) {
            return false;
        }
        LocalDate cutoffDate = LocalDate.now().minusDays(retentionDays);
        return date.isBefore(cutoffDate);
    }

    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void archiveOldRecords() {
        if (retentionDays <= 0) {
            return;
        }

        String cutoffDate = LocalDate.now().minusDays(retentionDays).format(DATE_FMT);
        log.info("开始归档 {} 之前的巡检记录", cutoffDate);

        int archived = recordMapper.archiveOldRecords(cutoffDate);
        int deleted = recordMapper.deleteArchivedRecords(cutoffDate);

        if (archived > 0 || deleted > 0) {
            log.info("归档完成：已将 {} 条旧记录移入归档表，从活动表清理 {} 条", archived, deleted);
        }
    }
}
