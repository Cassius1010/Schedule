
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<?> getAllVotes(
            @RequestParam(required = false) String date,
            HttpSession session) {

        if (session.getAttribute("adminUsername") == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Admin login required");
        }

        List<Vote> votes = new ArrayList<>();

        String sql;

        if (date != null && !date.isEmpty()) {
            sql = """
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
            sql = """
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

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    votes.add(new Vote(
                            result.getString("student_id"),
                            result.getString("vote_date"),
                            result.getString("weekday"),
                            result.getString("period"),
                            result.getString("time"),
                            result.getString("pickup_location")
                    ));
                }
            }

            return ResponseEntity.ok(votes);

        } catch (Exception e) {
            System.err.println(
                    "ADMIN VOTES ERROR: " + e.getMessage());

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not load the transport schedule");
        }
    }

    public record Vote(
            String studentId,
            String voteDate,
            String weekday,
            String period,
            String time,
            String pickupLocation) {
    }
}

