package ch.bbzw.m324.grade_compass;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdminConfig {

    private final String password;

    public AdminConfig(@Value("${admin.password}") String password) {
        this.password = password;
    }

    public boolean isAdmin(String user, String password) {
        return !this.password.isEmpty() && "admin".equals(user) && this.password.equals(password);
    }
}
