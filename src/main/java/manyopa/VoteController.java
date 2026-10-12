
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;

@RestController
public class VoteController {

    @GetMapping("/api/vote")
    public String testVote(HttpSession session) {
        if (session.getAttribute("studentId") == null) {
            return "Please log in first";
        }

        return "VoteController is working";
    }

    @PostMapping("/api/vote")
    public String vote(
            @RequestBody VoteRequest request,
            HttpSession session) {

        Object loggedInStudent = session.getAttribute("studentId");

        if (loggedInStudent == null) {
            return "Please log in first";
        }

        String studentId = loggedInStudent.toString();
       
        try {
            if (request == null
                    || request.voteDate() == null
                    || request.weekday() == null
                    || request.period() == null
                    || request.time() == null
                    || request.pickupLocation() == null) {
                return "Missing voting information";
            }

            LocalDate selectedDate =
                    LocalDate.parse(request.voteDate());

            DayOfWeek selectedDay = selectedDate.getDayOfWeek();

            String actualWeekday = selectedDay.getDisplayName(
                    TextStyle.FULL, Locale.ENGLISH);

            if (!actualWeekday.equalsIgnoreCase(request.weekday())) {
                return "Invalid weekday and date";
            }

            if (!validPeriod(request.period())) {
                return "Invalid period";
            }

            if (!validTime(request.period(), request.time())) {
                return "Invalid time";
            }

            if (request.pickupLocation().trim().isEmpty()) {
                return "Please enter a pickup location";
            }

            String sql = """
                    INSERT INTO votes
                    (student_id, vote_date, weekday, period, time, pickup_location)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;

            try (Connection connection = Database.connect();
                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, studentId);
                statement.setString(2, request.voteDate());
                statement.setString(3, actualWeekday);
                statement.setString(4, request.period());
                statement.setString(5, request.time());
                statement.setString(
                        6, request.pickupLocation().trim());

                statement.executeUpdate();

                return "Vote submitted successfully";

            } catch (java.sql.SQLException e) {
                if (e.getMessage() != null
                        && e.getMessage().toLowerCase(Locale.ROOT)
                                .contains("unique")) {
                    return "You have already voted for this date and time";
                }

                System.err.println("Vote database error: " + e.getMessage());
                return "Vote failed";
            }

        } catch (Exception e) {
            System.err.println("Vote error: " + e.getMessage());
            return "Invalid voting information";
        }
    }

    private boolean validPeriod(String period) {
        return "Morning".equals(period)
                || "Afternoon".equals(period)
                || "Evening".equals(period);
    }

    private boolean validTime(String period, String time) {
        if ("Morning".equals(period)) {
            return "07:30".equals(time)
                    || "08:30".equals(time)
                    || "09:30".equals(time);
        }

        if ("Afternoon".equals(period)) {
            return "13:30".equals(time)
                    || "14:30".equals(time)
                    || "15:30".equals(time);
        }

        if ("Evening".equals(period)) {
            return "17:30".equals(time)
                    || "18:30".equals(time)
                    || "19:30".equals(time);
        }

        return false;
    }

    public record VoteRequest(
            String studentId,
            String voteDate,
            String weekday,
            String period,
            String time,
            String pickupLocation) {
    }
}

