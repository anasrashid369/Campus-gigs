package com.campusgigs.presentation.admin;

import com.campusgigs.dto.ReportDto;
import com.campusgigs.dto.ReportType;
import com.campusgigs.exception.ValidationException;
import com.campusgigs.presentation.common.BasePanel;
import com.campusgigs.presentation.common.FormLayout;
import com.campusgigs.presentation.common.TablePanel;
import com.campusgigs.presentation.common.UiConstants;
import com.campusgigs.service.ReportService;
import com.campusgigs.util.SessionManager;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/** Administrator reports on platform activity, token movements and disputes, exported as CSV (F13). */
public class ReportsPanel extends BasePanel {

    private final ReportService reportService;
    private final ComboBox<ReportType> typeBox = new ComboBox<>();
    private final DatePicker fromPicker = FormLayout.isoDatePicker();
    private final DatePicker toPicker = FormLayout.isoDatePicker();
    private final Button exportButton = new Button("Export CSV...");
    private final Label messageLabel = FormLayout.messageLabel();
    private ReportDto shown;

    public ReportsPanel(ReportService reportService) {
        this.reportService = reportService;
        typeBox.getItems().setAll(ReportType.values());
        FormLayout.showItemsAs(typeBox, ReportType::label);
        typeBox.getSelectionModel().selectFirst();
        typeBox.valueProperty().addListener((observable, before, now) -> updateDates());
        fromPicker.setPrefWidth(140);
        toPicker.setPrefWidth(140);

        Button run = new Button("Run report");
        run.getStyleClass().add("primary");
        run.setOnAction(event -> load());
        exportButton.setDisable(true);
        exportButton.setOnAction(event -> export());

        Label heading = new Label("Reports");
        heading.getStyleClass().add("screen-title");
        FlowPane bar = new FlowPane(UiConstants.SPACING_MEDIUM, UiConstants.SPACING_MEDIUM, new Label("Report:"),
                typeBox, new Label("From:"), fromPicker, new Label("To:"), toPicker, run, exportButton);
        bar.setAlignment(Pos.CENTER_LEFT);
        VBox top = new VBox(UiConstants.SPACING_SMALL, heading, bar, messageLabel);
        setMargin(top, new Insets(0, 0, UiConstants.SPACING_MEDIUM, 0));
        setTop(top);
        load();
    }

    /** The suggested file name, for example "token-movements-2026-11-28.csv". */
    static String fileName(ReportType type, LocalDate today) {
        return type.name().toLowerCase(Locale.ROOT).replace('_', '-') + "-" + today + ".csv";
    }

    /** Adds ".csv" when the chosen name has no extension. */
    static Path withCsvExtension(File file) {
        String name = file.getName();
        return name.contains(".") ? file.toPath() : file.toPath().resolveSibling(name + ".csv");
    }

    private void updateDates() {
        boolean usesDates = typeBox.getValue() != null && typeBox.getValue().usesDates();
        fromPicker.setDisable(!usesDates);
        toPicker.setDisable(!usesDates);
    }

    private void load() {
        LocalDate from;
        LocalDate to;
        try {
            from = LedgerMonitorTab.parseDay(fromPicker.getEditor().getText());
            to = LedgerMonitorTab.parseDay(toPicker.getEditor().getText());
        } catch (ValidationException e) {
            FormLayout.showFailure(this, messageLabel, e);
            return;
        }
        FormLayout.clear(messageLabel);
        long adminId = SessionManager.getInstance().getCurrentUser().userId();
        ReportType type = typeBox.getValue();
        runInBackground(() -> reportService.generate(adminId, type, from, to), this::show,
                error -> FormLayout.showFailure(this, messageLabel, error));
    }

    private void show(ReportDto report) {
        shown = report;
        ReportTable table = new ReportTable(report);
        setCenter(table);
        exportButton.setDisable(false);
    }

    private void export() {
        if (shown == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report");
        chooser.setInitialFileName(fileName(shown.type(), LocalDate.now()));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File chosen = chooser.showSaveDialog(getScene() == null ? null : getScene().getWindow());
        if (chosen == null) {
            return;
        }
        Path file = withCsvExtension(chosen);
        ReportDto report = shown;
        long adminId = SessionManager.getInstance().getCurrentUser().userId();
        runInBackground(() -> {
            reportService.exportCsv(adminId, report, file);
            return file;
        }, saved -> FormLayout.showSuccess(messageLabel, "Saved " + saved.getFileName() + "."),
                error -> FormLayout.showFailure(this, messageLabel, error));
    }

    /** The rows of one report; built again for each report because the columns differ. */
    static final class ReportTable extends TablePanel<List<String>> {

        ReportTable(ReportDto report) {
            super(report.title(), report.headers(), row -> row.toArray());
            setRows(report.rows());
        }

        List<List<String>> shownRows() {
            return rows();
        }
    }
}
