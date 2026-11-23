package com.showme.core.repository.report;

import com.showme.core.entity.report.Report;
import com.showme.core.entity.report.ReportStatus;
import com.showme.core.entity.report.ReportTargetType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findByTargetTypeAndTargetIdOrderByCreatedAtDesc(ReportTargetType targetType, Long targetId);

    boolean existsByReporterIdAndTargetTypeAndTargetIdAndStatus(Long reporterId, ReportTargetType targetType,
                                                                Long targetId, ReportStatus status);

    long countByTargetTypeAndTargetId(ReportTargetType targetType, Long targetId);
}
