package br.edu.unifal.readingtracker.config;

import br.edu.unifal.readingtracker.service.SeedService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** FR-07: on the first run (empty database) loads seed.json; later runs keep the user's data. */
@Component
public class SeedRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);
    private final SeedService seedService;

    public SeedRunner(SeedService seedService) {
        this.seedService = seedService;
    }

    @Override
    public void run(String... args) {
        if (seedService.isDatabaseEmpty()) {
            seedService.loadSeed();
            log.info("Empty database: seed.json loaded");
        } else {
            log.info("Database already has data: seed not loaded");
        }
    }
}
