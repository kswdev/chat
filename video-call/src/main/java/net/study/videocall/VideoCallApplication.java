package net.study.videocall;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class VideoCallApplication {

    public static void main(String[] args) {
        SpringApplication.run(VideoCallApplication.class, args);
    }

}
