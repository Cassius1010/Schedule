package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class ComplaintController {

    public ComplaintController() {
        String sql = """
                CREATE TABLE IF NOT EXISTS complaints (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id TEXT NOT NULL,
                    category TEXT NOT NULL,
                    subject TEXT NOT NULL,
                    description TEXT NOT NULL,
                    status TEXT NOT NULL DEFAULT 'Submitted',
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.execute();
        } catch (Exception e) {
            System.err.println("Could not create complaints table: "
                    + e.getMessage());
        }
    }

    @PostMapping("/api/complaints")
    public Map<String, Object> submitComplaint(
            @RequestParam String category,
            @RequestParam String subject,
            @RequestParam String description,
            HttpSession session) {

        Object loggedInStudent = session.getAttribute("studentId");

        if (loggedInStudent == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Please log in first");
        }

        category = category.trim();
        subject = subject.trim();
        description = description.trim();

        if (!List.of("Maintenance", "Cleaning", "Transport",
                "Safety", "Noise", "Other").contains(category)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Choose a valid category");
        }

        if (subject.isEmpty() || description.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subject and description are required");
        }

        if (subject.length() > 150 || description.length() > 3000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subject or description is too long");
        }

        String sql = """
                INSERT INTO complaints
                    (student_id, category, subject, description)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, loggedInStudent.toString());
            statement.setString(2, category);
            statement.setString(3, subject);
            statement.setString(4, description);
            statement.executeUpdate();

            int complaintId = 0;
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    complaintId = keys.getInt(1);
                }
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("complaintId", complaintId);
            result.put("message", "Your complaint has been submitted.");
            result.put("status", "Submitted");
            return result;

        } catch (Exception e) {
            System.err.println("Complaint submission error: "
                    + e.getMessage());
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not submit your complaint");
        }
    }

    @GetMapping("/api/admin/complaints")
    public List<Map<String, Object>> getComplaints(HttpSession session) {

        if (session.getAttribute("adminUsername") == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Admin access required");
        }

        String sql = """
                SELECT id, student_id, category, subject,
                       description, status, created_at
                FROM complaints
                ORDER BY id DESC
                """;

        List<Map<String, Object>> complaints = new ArrayList<>();

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                Map<String, Object> complaint = new LinkedHashMap<>();
                complaint.put("id", result.getInt("id"));
                complaint.put("studentId", result.getString("student_id"));
                complaint.put("category", result.getString("category"));
                complaint.put("subject", result.getString("subject"));
                complaint.put("description", result.getString("description"));
                complaint.put("status", result.getString("status"));
                complaint.put("createdAt", result.getString("created_at"));
                complaints.add(complaint);
            }

            return complaints;

        } catch (Exception e) {
            System.err.println("Loading complaints error: "
                    + e.getMessage());
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not load complaints");
        }
    }
}