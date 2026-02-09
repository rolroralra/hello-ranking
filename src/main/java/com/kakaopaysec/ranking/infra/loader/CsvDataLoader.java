package com.kakaopaysec.ranking.infra.loader;

import com.kakaopaysec.ranking.domain.stock.entity.Stock;
import com.kakaopaysec.ranking.domain.stock.repository.StockRepository;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CsvDataLoader implements ApplicationRunner {

    private final StockRepository stockRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        log.info("Starting CSV data loading...");

        List<Stock> stocks = loadStocksFromCsv();

        int newCount = 0;
        int skipCount = 0;

        for (Stock stock : stocks) {
            if (stockRepository.existsByCode(stock.getCode())) {
                skipCount++;
                continue;
            }
            stockRepository.save(stock);
            newCount++;
        }

        log.info("CSV data loading completed. New: {}, Skipped: {}, Total: {}",
                newCount, skipCount, stockRepository.count());
    }

    private List<Stock> loadStocksFromCsv() throws IOException, CsvException {
        List<Stock> stocks = new ArrayList<>();

        ClassPathResource resource = new ClassPathResource("sample-data.csv");

        try (CSVReader csvReader = new CSVReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {

            List<String[]> records = csvReader.readAll();

            // 첫 2줄은 빈 줄, 3번째 줄은 헤더이므로 건너뜀
            for (int i = 3; i < records.size(); i++) {
                String[] record = records.get(i);

                if (record.length < 6) {
                    continue;
                }

                try {
                    Stock stock = Stock.builder()
                            .code(record[1].trim())
                            .name(record[2].trim())
                            .price(Long.parseLong(record[3].trim()))
                            .priceYesterday(Long.parseLong(record[4].trim()))
                            .volume(Long.parseLong(record[5].trim()))
                            .build();

                    stocks.add(stock);
                } catch (NumberFormatException e) {
                    log.warn("Failed to parse record at line {}: {}", i + 1, e.getMessage());
                }
            }
        }

        log.info("Loaded {} stocks from CSV", stocks.size());
        return stocks;
    }
}
