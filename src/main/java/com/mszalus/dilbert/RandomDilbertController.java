package com.mszalus.dilbert;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
public class RandomDilbertController {

    private static final LocalDate DILBERT_START = LocalDate.of(1989, 4, 16);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @GetMapping("/random-dilbert")
    public ResponseEntity<Map<String, String>> getRandomDilbert() {
        long totalDays = ChronoUnit.DAYS.between(DILBERT_START, LocalDate.now());
        LocalDate randomDate = DILBERT_START.plusDays(ThreadLocalRandom.current().nextLong(totalDays));
        String dilbertUrl = "https://dilbert.com/strip/" + randomDate.format(DATE_FORMAT);
        try {
            Element imageElement = Jsoup.connect(dilbertUrl).get().selectFirst("img.img-comic");
            if (imageElement == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(Map.of("url", imageElement.attr("src")));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
