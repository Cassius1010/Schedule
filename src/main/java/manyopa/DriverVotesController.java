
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
public class DriverVotesController {

    @GetMapping("/api/driver/votes")
    public ResponseEntity<?> getDriverVotes(
            @RequestParam(required = false) String date,
            HttpSession session) {

        if (session.getAttribute("driverId") == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Driver login required");
        }

        List<AdminVotesController.Vote> votes = new ArrayList<>();

        String sql;

        if (date != null && !date.isBlank()) {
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

            if (date != null && !date.isBlank()) {
                statement.setString(1, date);
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    votes.add(new AdminVotesController.Vote(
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
                    "DRIVER VOTES ERROR: " + e.getMessage());

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not load the transport schedule");
        }
    }
}