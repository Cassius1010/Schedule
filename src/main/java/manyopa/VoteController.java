
package manyopa;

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
    public String testVote() {
        return "VoteController is working";
    }

    @PostMapping("/api/vote")
    public String vote(@RequestBody VoteRequest request) {

        try {

            LocalDate selectedDate =
                    LocalDate.parse(request.voteDate());

            DayOfWeek selectedDay =
                    selectedDate.getDayOfWeek();

            String actualWeekday =
                    selectedDay.getDisplayName(
                            TextStyle.FULL,
                            Locale.ENGLISH
                    );

            if (!actualWeekday.equalsIgnoreCase(
                    request.weekday())) {

                return "Invalid weekday and date";
            }

            if (!validPeriod(request.period())) {
                return "Invalid period";
            }

            if (!validTime(
                    request.period(),
                    request.time())) {

                return "Invalid time";
            }

            if (request.pickupLocation() == null ||
                request.pickupLocation().trim().isEmpty()) {

                return "Please enter a pickup location";
            }

            String duplicateSql =
                    """
                    SELECT COUNT(*)
                    FROM votes
                    WHERE student_id = ?
                    AND vote_date = ?
                    AND period = ?
                    AND time = ?
                    """;

            try (Connection connection = Database.connect();
                 PreparedStatement duplicateStatement =
                         connection.prepareStatement(duplicateSql)) {

                duplicateStatement.setString(
                        1,
                        request.studentId()
                );

                duplicateStatement.setString(
                        2,
                        request.voteDate()
                );

                duplicateStatement.setString(
                        3,
                        request.period()
                );

                duplicateStatement.setString(
                        4,
                        request.time()
                );

                ResultSet result =
                        duplicateStatement.executeQuery();

                if (result.next() &&
                    result.getInt(1) > 0) {

                    return "You have already voted for this date and time";
                }
            }

            String sql =
                    """
                    INSERT INTO votes
                    (student_id, vote_date, weekday, period, time, pickup_location)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;

            try (Connection connection = Database.connect();
                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(
                        1,
                        request.studentId()
                );

                statement.setString(
                        2,
                        request.voteDate()
                );

                statement.setString(
                        3,
                        request.weekday()
                );

                statement.setString(
                        4,
                        request.period()
                );

                statement.setString(
                        5,
                        request.time()
                );

                statement.setString(
                        6,
                        request.pickupLocation().trim()
                );

                statement.executeUpdate();

                System.out.println(
                        "VOTE SAVED: "
                        + request.studentId()
                        + " | "
                        + request.voteDate()
                        + " | "
                        + request.weekday()
                        + " | "
                        + request.period()
                        + " | "
                        + request.time()
                        + " | "
                        + request.pickupLocation()
                );

                return "Vote submitted successfully";
            }

        } catch (Exception e) {

            System.out.println(
                    "VOTE ERROR: "
                    + e.getMessage()
            );

            return "Vote failed: "
                    + e.getMessage();
        }
    }

    private boolean validPeriod(String period) {

        return period.equals("Morning")
                || period.equals("Afternoon")
                || period.equals("Evening");
    }

    private boolean validTime(
            String period,
            String time) {

        if (period.equals("Morning")) {

            return time.equals("07:30")
                    || time.equals("08:30")
                    || time.equals("09:30");
        }

        if (period.equals("Afternoon")) {

            return time.equals("13:30")
                    || time.equals("14:30")
                    || time.equals("15:30");
        }

        if (period.equals("Evening")) {

            return time.equals("17:30")
                    || time.equals("18:30")
                    || time.equals("19:30");
        }

        return false;
    }

    public record VoteRequest(
            String studentId,
            String voteDate,
            String weekday,
            String period,
            String time,
            String pickupLocation
    ) {
    }
}

