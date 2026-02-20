package com.asteroid.scheduler;

import com.asteroid.service.NasaApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NasaFetchScheduler {

    private final NasaApiService nasaApiService;

    /**
     * Fetch asteroids every 6 hours for all active organizations.
     * The NasaApiService internally iterates through all orgs.
     */
    @Scheduled(fixedRate = 21600000) // 6 hours
    public void fetchAsteroids() {
        log.info("Scheduled NASA data sync triggered – fetching for all active organizations");
        nasaApiService.fetchAndProcessAsteroids();
    }
}
