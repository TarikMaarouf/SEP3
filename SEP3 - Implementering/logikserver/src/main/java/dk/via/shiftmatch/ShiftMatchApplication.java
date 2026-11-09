package dk.via.shiftmatch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

@SpringBootApplication
public class ShiftMatchApplication {
    public static void main(String[] args) {
        SpringApplication.run(ShiftMatchApplication.class, args);
    }

    // The services get the current time from a Clock, so the tests can choose the time themselves
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
