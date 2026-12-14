package gui;

import domain.User;
import exceptions.SocialNetworkException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import service.FriendSuggestion;
import service.HistoryEntry;
import service.MonthlyFriendships;
import service.RaportService;
import service.StatusCount;
import service.UserFriendCount;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Controller of the reports window: one tab per report (R1-R4), computed on demand
 * for the user selected in the main window.
 */
public class ReportsController {
    @FXML
    private DatePicker fromDatePicker;
    @FXML
    private DatePicker toDatePicker;
    @FXML
    private ListView<String> historyListView;
    @FXML
    private Spinner<Integer> topNSpinner;
    @FXML
    private ListView<String> topUsersListView;
    @FXML
    private ListView<String> suggestionsListView;
    @FXML
    private PieChart statusPieChart;
    @FXML
    private BarChart<String, Number> monthlyBarChart;

    private RaportService raportService;
    private Long currentUserId;

    /**
     * @param raportService the service used to compute the reports
     */
    public void setRaportService(RaportService raportService) {
        this.raportService = raportService;
    }

    /**
     * @param user the user the reports are shown for (R1 and R3 are personal to him)
     */
    public void setCurrentUser(User user) {
        this.currentUserId = user.getId();
    }

    @FXML
    private void initialize() {
        topNSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 5));
    }

    @FXML
    private void onGenerateHistory() {
        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();
        if (from == null || to == null) {
            MessageAlert.show("Choose both the start and the end date.");
            return;
        }
        try {
            List<HistoryEntry> history = raportService.history(currentUserId,
                    from.atStartOfDay(), LocalDateTime.of(to, LocalTime.MAX));
            if (history.isEmpty()) {
                MessageAlert.show("No history in this period.");
                return;
            }
            historyListView.setItems(FXCollections.observableArrayList(
                    history.stream().map(h -> h.date() + " - " + h.description()).toList()));
        } catch (SocialNetworkException e) {
            MessageAlert.show(e.getMessage());
        }
    }

    @FXML
    private void onGenerateTopUsers() {
        List<UserFriendCount> top = raportService.topUsersByFriendCount(topNSpinner.getValue());
        if (top.isEmpty()) {
            MessageAlert.show("There are no users.");
            return;
        }
        topUsersListView.setItems(FXCollections.observableArrayList(
                top.stream().map(s -> s.user().getUsername() + " - " + s.friendCount() + " friends").toList()));
    }

    @FXML
    private void onGenerateSuggestions() {
        try {
            List<FriendSuggestion> suggestions = raportService.friendSuggestions(currentUserId);
            if (suggestions.isEmpty()) {
                MessageAlert.show("No friend suggestions for this user.");
                return;
            }
            suggestionsListView.setItems(FXCollections.observableArrayList(suggestions.stream()
                    .map(s -> s.user().getUsername() + " - " + s.mutualFriends() + " mutual friends").toList()));
        } catch (SocialNetworkException e) {
            MessageAlert.show(e.getMessage());
        }
    }

    @FXML
    private void onGenerateStatistics() {
        List<StatusCount> statusCounts = raportService.requestCountsByStatus();
        List<MonthlyFriendships> monthly = raportService.friendshipsByMonth();
        if (statusCounts.isEmpty() && monthly.isEmpty()) {
            MessageAlert.show("There is no data yet for the statistics.");
            return;
        }

        statusPieChart.setData(FXCollections.observableArrayList(statusCounts.stream()
                .map(s -> new PieChart.Data(s.status() + " (" + s.count() + ")", s.count())).toList()));

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        monthly.forEach(m -> series.getData().add(new XYChart.Data<>(m.month().toString(), m.count())));
        monthlyBarChart.setData(FXCollections.observableArrayList(series));
    }
}
