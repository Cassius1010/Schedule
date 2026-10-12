
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LogoutController {

    @PostMapping("/api/logout")
    public String logout(HttpSession session) {

        session.invalidate();

        return "Logged out successfully";
    }
}

