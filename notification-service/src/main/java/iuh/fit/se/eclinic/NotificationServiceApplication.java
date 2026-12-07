package iuh.fit.se.eclinic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import iuh.fit.se.eclinic.common.config.AppTimeZone;
import org.springframework.core.env.Environment;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;

/** notification-service (cổng 8086): thông báo trong ứng dụng, email và SMS qua eSMS. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class NotificationServiceApplication {

    public static void main(String[] args) {
        AppTimeZone.apply();
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
    @Bean
    ApplicationRunner checkSmsEnvironment(Environment env) {
        return args -> {
            System.out.println("===== ZUNOY SMS CONFIG CHECK =====");

            System.out.println("SMS PROVIDER: "
                    + env.getProperty("SMS_PROVIDER"));

            System.out.println("ZUNOY API KEY exists: "
                    + (env.getProperty("ZUNOY_API_KEY") != null
                    && !env.getProperty("ZUNOY_API_KEY").isBlank()));

            System.out.println("ZUNOY ENDPOINT: "
                    + env.getProperty("ZUNOY_ENDPOINT"));

            System.out.println("ZUNOY SENDER: "
                    + env.getProperty("ZUNOY_SENDER"));

            System.out.println("==================================");
        };
    }

}
