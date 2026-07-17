package com.gui.backend_enem.ingest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ItensProvaStore {

  private static final Logger log = LoggerFactory.getLogger(ItensProvaStore.class);

  private static final Charset CSV_CHARSET = Charset.forName("windows-1252");
  private static final Pattern FILE_YEAR = Pattern.compile("itens_prova_(\\d{4})\\.csv");

  public List<ItemRow> read(Path file) {
    List<String> lines;
    try {
      lines = Files.readAllLines(file, CSV_CHARSET);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed reading " + file, e);
    }
    if (lines.isEmpty()) {
      return List.of();
    }

    String[] header = lines.get(0).split(";", -1);
    Map<String, Integer> col = new LinkedHashMap<>();
    for (int i = 0; i < header.length; i++) {
      col.put(header[i].trim(), i);
    }

    int posicao = requiredCol(col, "CO_POSICAO", file);
    int area = requiredCol(col, "SG_AREA", file);
    int item = requiredCol(col, "CO_ITEM", file);
    int gabarito = requiredCol(col, "TX_GABARITO", file);
    int habilidade = requiredCol(col, "CO_HABILIDADE", file);
    int itemAban = requiredCol(col, "IN_ITEM_ABAN", file);
    int motivoAban = requiredCol(col, "TX_MOTIVO_ABAN", file);
    int cor = requiredCol(col, "TX_COR", file);
    int prova = requiredCol(col, "CO_PROVA", file);
    int lingua = requiredCol(col, "TP_LINGUA", file);
    Integer itemAdaptado = col.get("IN_ITEM_ADAPTADO");

    List<ItemRow> rows = new ArrayList<>();
    for (String line : lines.subList(1, lines.size())) {
      if (line.isBlank()) {
        continue;
      }
      String[] f = line.split(";", -1);
      rows.add(new ItemRow(
          Integer.parseInt(f[posicao].trim()),
          f[area].trim(),
          Long.parseLong(f[item].trim()),
          f[gabarito].trim(),
          parseIntOrZero(f[habilidade]),
          "1".equals(f[itemAban].trim()),
          f[motivoAban].trim(),
          itemAdaptado != null && "1".equals(f[itemAdaptado].trim()),
          f[cor].trim(),
          f[prova].trim(),
          f[lingua].trim()));
    }
    return rows;
  }

  public Map<Integer, List<ItemRow>> readAll(Path dir) {
    if (!Files.isDirectory(dir)) {
      log.warn("Itens prova directory {} does not exist; treating as no years available", dir);
      return Map.of();
    }
    Map<Integer, List<ItemRow>> byYear = new LinkedHashMap<>();
    try (Stream<Path> files = Files.list(dir)) {
      files.sorted().forEach(p -> {
        Matcher m = FILE_YEAR.matcher(p.getFileName().toString());
        if (m.matches()) {
          int year = Integer.parseInt(m.group(1));
          try {
            byYear.put(year, read(p));
          } catch (RuntimeException e) {
            log.warn("Skipping {}: {}", p.getFileName(), e.getMessage(), e);
          }
        }
      });
    } catch (IOException e) {
      throw new UncheckedIOException("Failed listing " + dir, e);
    }
    return byYear;
  }

  private int requiredCol(Map<String, Integer> col, String name, Path file) {
    Integer idx = col.get(name);
    if (idx == null) {
      throw new IllegalStateException("Missing required column " + name + " in " + file);
    }
    return idx;
  }

  private int parseIntOrZero(String raw) {
    String v = raw.trim();
    return v.isEmpty() ? 0 : Integer.parseInt(v);
  }
}
