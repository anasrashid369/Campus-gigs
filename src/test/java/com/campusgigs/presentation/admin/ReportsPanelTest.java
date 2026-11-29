package com.campusgigs.presentation.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import com.campusgigs.dto.ReportDto;
import com.campusgigs.dto.ReportType;
import com.campusgigs.dto.UserDto;
import com.campusgigs.model.AccountStatus;
import com.campusgigs.model.Role;
import com.campusgigs.presentation.FxTestSupport;
import com.campusgigs.service.ReportService;
import com.campusgigs.util.SessionManager;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportsPanelTest {

    @Mock ReportService reportService;

    @AfterEach
    void logOut() {
        SessionManager.getInstance().clear();
    }

    @Test
    void suggestsAFileNameWithTheReportAndTheDay() {
        assertEquals("token-movements-2026-11-28.csv",
                ReportsPanel.fileName(ReportType.TOKEN_MOVEMENTS, LocalDate.of(2026, 11, 28)));
    }

    @Test
    void addsTheCsvExtensionOnlyWhenTheNameHasNone() {
        assertEquals(Path.of("out", "report.csv"), ReportsPanel.withCsvExtension(new File("out", "report")));
        assertEquals(Path.of("out", "report.txt"), ReportsPanel.withCsvExtension(new File("out", "report.txt")));
    }

    @Test
    void aReportTableShowsTheRowsOfTheReport() throws Exception {
        FxTestSupport.startToolkit();
        ReportDto report = new ReportDto(ReportType.TOKEN_MOVEMENTS, "Token movements, all time",
                List.of("Type", "Entries", "Tokens"), List.of(List.of("Top-up", "3", "7500")));

        List<List<String>> rows = FxTestSupport.onFxThread(() -> new ReportsPanel.ReportTable(report).shownRows());

        assertEquals(report.rows(), rows);
    }

    @Test
    void runsThePlatformActivityReportWhenOpened() throws Exception {
        FxTestSupport.startToolkit();
        SessionManager.getInstance().setCurrentUser(
                new UserDto(9, Role.ADMIN, "Admin", "a@example.com", AccountStatus.ACTIVE));
        lenient().when(reportService.generate(9, ReportType.PLATFORM_ACTIVITY, null, null)).thenReturn(
                new ReportDto(ReportType.PLATFORM_ACTIVITY, "Platform activity, all time", List.of("Area"),
                        List.of()));

        FxTestSupport.onFxThread(() -> new ReportsPanel(reportService));

        verify(reportService, timeout(3000)).generate(9, ReportType.PLATFORM_ACTIVITY, null, null);
    }
}
