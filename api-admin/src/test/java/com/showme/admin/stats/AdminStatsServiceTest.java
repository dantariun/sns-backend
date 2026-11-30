package com.showme.admin.stats;

import com.showme.admin.member.repository.AdminMemberQueryRepository;
import com.showme.admin.report.service.AdminReportService;
import com.showme.admin.stats.dto.DailyCount;
import com.showme.admin.stats.dto.TrendRequest;
import com.showme.admin.stats.repository.AdminStatsQueryRepository;
import com.showme.admin.stats.service.AdminStatsService;
import com.showme.core.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.showme.admin.support.Fixtures.assertError;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class AdminStatsServiceTest {

    @Mock AdminStatsQueryRepository statsRepository;
    @Mock AdminMemberQueryRepository memberQueryRepository;
    @Mock AdminReportService reportService;
    @InjectMocks AdminStatsService service;

    @Test
    void 집계가_없는_날은_0으로_채워_빠짐없이_돌려준다() {
        LocalDate start = LocalDate.of(2026, 11, 1), end = LocalDate.of(2026, 11, 5);
        given(statsRepository.countSignupsByDay(start, end)).willReturn(Map.of(
                LocalDate.of(2026, 11, 2), 3L,
                LocalDate.of(2026, 11, 5), 1L));

        List<DailyCount> trend = service.getSignupTrend(new TrendRequest(start, end));

        assertThat(trend).extracting(DailyCount::count).containsExactly(0L, 3L, 0L, 0L, 1L);
        assertThat(trend.get(0).date()).isEqualTo(start);
    }

    @Test
    void 기간을_생략하면_오늘을_포함한_최근_14일이다() {
        LocalDate today = LocalDate.now();
        given(statsRepository.countPostsByDay(today.minusDays(13), today)).willReturn(Map.of());

        List<DailyCount> trend = service.getPostTrend(new TrendRequest(null, null));

        assertThat(trend).hasSize(14);
        assertThat(trend.get(13).date()).isEqualTo(today);
    }

    @Test
    void 역순_기간과_90일_초과는_거부한다() {
        assertError(() -> service.getSignupTrend(new TrendRequest(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 1))),
                ErrorCode.INVALID_DATE_RANGE);
        assertError(() -> service.getSignupTrend(new TrendRequest(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 10, 30))),
                ErrorCode.INVALID_DATE_RANGE);
    }
}
