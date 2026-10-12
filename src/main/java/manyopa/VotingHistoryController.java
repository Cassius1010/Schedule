
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class VotingHistoryController {

    @GetMapping("/api/voting-history")
    public List<Map<String, Object>> getVotingHistory(
            HttpSession session) {

        Object sessionStudentId = session.getAttribute("studentId");

        if (sessionStudentId == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Please log in first");
        }

        String studentId = sessionStudentId.toString();

        String sql = """
                SELECT vote_date, weekday, period, time, pickup_location
                FROM votes
                WHERE student_id = ?
                ORDER BY vote_date DESC, time DESC
                """;

        List<Map<String, Object>> history = new ArrayList<>();

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, studentId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Map<String, Object> vote = new LinkedHashMap<>();

                    vote.put("voteDate", result.getString("vote_date"));
                    vote.put("weekday", result.getString("weekday"));
                    vote.put("period", result.getString("period"));
                    vote.put("time", result.getString("time"));
                    vote.put(
                            "pickupLocation",
                            result.getString("pickup_location"));

                    history.add(vote);
                }
            }

        } catch (Exception e) {
            System.err.println(
                    "VOTING HISTORY ERROR: " + e.getMessage());

            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not load voting history");
        }

        return history;
    }
}
