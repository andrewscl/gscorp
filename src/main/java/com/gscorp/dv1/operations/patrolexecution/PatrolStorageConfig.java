package com.gscorp.dv1.operations.patrolexecution;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

import com.gscorp.dv1.shared.PrivateImageStorage;

@Configuration
public class PatrolStorageConfig {

    @Bean
    PrivateImageStorage patrolImageStorage(
            @Value("${file.patrol_files-dir}") String dir,
            @Value("${app.photos.max-bytes}") long maxBytes) {
        return new PrivateImageStorage(dir, maxBytes);
    }
    
}
