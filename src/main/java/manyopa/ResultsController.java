
package manyopa;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class ResultsController {

    @GetMapping("/api/results")
    public Map<String, Integer> results() {

        Map<String, Integer> results = new LinkedHashMap<>();

        results.put("Morning - 07:30", countVotes("Morning", "07:30"));
        results.put("Morning - 08:30", countVotes("Morning", "08:30"));
        results.put("Morning - 09:30", countVotes("Morning", "09:30"));

        results.put("Afternoon - 13:30", countVotes("Afternoon", "13:30"));
        results.put("Afternoon - 14:30", countVotes("Afternoon", "14:30"));
        results.put("Afternoon - 15:30", countVotes("Afternoon", "15:30"));

        results.put("Evening - 17:30", countVotes("Evening", "17:30"));
        results.put("Evening - 18:30", countVotes("Evening", "18:30"));
        results.put("Evening - 19:30", countVotes("Evening", "19:30"));

        return results;
    }

    private int countVotes(String period, String time) {

    	String sql = "SELECT COUNT(*) FROM votes WHERE period = ? AND time = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, period);
            statement.setString(2, time);

            ResultSet resultSet =
                    statement.executeQuery();

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }

        } catch (Exception e) {

            System.out.println(
                    "RESULT ERROR: " + e.getMessage()
            );
        }

        return 0;
    }
}

