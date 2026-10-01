
package manyopa;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

@RestController
public class AdminVotesController {

    @GetMapping("/api/admin/votes")
    public List<Vote> getAllVotes(
            @RequestParam(required = false) String date) {

        List<Vote> votes = new ArrayList<>();

        String sql;

        if (date != null && !date.isEmpty()) {

            sql =
                """
                SELECT
                    student_id,
                    vote_date,
                    weekday,
                    period,
                    time,
                    pickup_location
                FROM votes
                WHERE vote_date = ?
                ORDER BY time ASC
                """;

        } else {

            sql =
                """
                SELECT
                    student_id,
                    vote_date,
                    weekday,
                    period,
                    time,
                    pickup_location
                FROM votes
                ORDER BY vote_date ASC, time ASC
                """;
        }

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            if (date != null && !date.isEmpty()) {
                statement.setString(1, date);
            }

            ResultSet result =
                    statement.executeQuery();

            while (result.next()) {

                votes.add(
                    new Vote(
                        result.getString("student_id"),
                        result.getString("vote_date"),
                        result.getString("weekday"),
                        result.getString("period"),
                        result.getString("time"),
                        result.getString("pickup_location")
                    )
                );
            }

        } catch (Exception e) {

            System.out.println(
                "ADMIN VOTES ERROR: "
                + e.getMessage()
            );
        }

        return votes;
    }

    public record Vote(
            String studentId,
            String voteDate,
            String weekday,
            String period,
            String time,
            String pickupLocation
    ) {
    }
}

