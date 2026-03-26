package com.lazydev.util.xlsx;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class SimpleXlsxWorkbook {
  private final List<SheetData> sheets = new ArrayList<>();

  public SimpleXlsxWorkbook addSheet(String name, List<List<Object>> rows) {
    List<List<Object>> copiedRows = new ArrayList<>();
    for (List<Object> row : rows) {
      copiedRows.add(row == null ? List.of() : new ArrayList<>(row));
    }
    sheets.add(new SheetData(name, copiedRows));
    return this;
  }

  public byte[] toByteArray() {
    List<SheetData> workbookSheets = sheets.isEmpty()
        ? List.of(new SheetData("Sheet1", List.of()))
        : List.copyOf(sheets);
    List<String> sheetNames = resolveSheetNames(workbookSheets);

    try (ByteArrayOutputStream output = new ByteArrayOutputStream();
         ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
      writeEntry(zip, "[Content_Types].xml", buildContentTypesXml(workbookSheets.size()));
      writeEntry(zip, "_rels/.rels", buildRootRelsXml());
      writeEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheetNames));
      writeEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(workbookSheets.size()));
      writeEntry(zip, "xl/styles.xml", buildStylesXml());

      for (int i = 0; i < workbookSheets.size(); i++) {
        writeEntry(
            zip,
            "xl/worksheets/sheet" + (i + 1) + ".xml",
            buildWorksheetXml(workbookSheets.get(i).rows()));
      }

      zip.finish();
      return output.toByteArray();
    } catch (IOException e) {
      throw new IllegalStateException("Failed to build xlsx workbook", e);
    }
  }

  private void writeEntry(ZipOutputStream zip, String name, String content) throws IOException {
    zip.putNextEntry(new ZipEntry(name));
    zip.write(content.getBytes(StandardCharsets.UTF_8));
    zip.closeEntry();
  }

  private List<String> resolveSheetNames(List<SheetData> workbookSheets) {
    List<String> names = new ArrayList<>();
    Set<String> used = new HashSet<>();
    for (int i = 0; i < workbookSheets.size(); i++) {
      String baseName = sanitizeSheetName(workbookSheets.get(i).name(), i + 1);
      String candidate = baseName;
      int suffix = 2;
      while (!used.add(candidate)) {
        String suffixText = " (" + suffix + ")";
        int maxBaseLength = Math.max(1, 31 - suffixText.length());
        candidate = truncate(baseName, maxBaseLength) + suffixText;
        suffix++;
      }
      names.add(candidate);
    }
    return names;
  }

  private String sanitizeSheetName(String name, int index) {
    String sanitized = name == null ? "" : name
        .replace('\\', ' ')
        .replace('/', ' ')
        .replace('*', ' ')
        .replace('[', ' ')
        .replace(']', ' ')
        .replace(':', ' ')
        .replace('?', ' ');
    sanitized = sanitized.trim();
    if (sanitized.isEmpty()) {
      sanitized = "Sheet " + index;
    }
    return truncate(sanitized, 31);
  }

  private String truncate(String value, int maxLength) {
    return value.length() <= maxLength ? value : value.substring(0, maxLength);
  }

  private String buildContentTypesXml(int sheetCount) {
    StringBuilder xml = new StringBuilder();
    xml.append("""
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        """);
    for (int i = 0; i < sheetCount; i++) {
      xml.append("""
            <Override PartName="/xl/worksheets/sheet""")
          .append(i + 1)
          .append("""
            .xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          """);
    }
    xml.append("</Types>");
    return xml.toString();
  }

  private String buildRootRelsXml() {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
        """;
  }

  private String buildWorkbookXml(List<String> sheetNames) {
    StringBuilder xml = new StringBuilder("""
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                  xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
        """);
    for (int i = 0; i < sheetNames.size(); i++) {
      xml.append("    <sheet name=\"")
          .append(escapeXml(sheetNames.get(i)))
          .append("\" sheetId=\"")
          .append(i + 1)
          .append("\" r:id=\"rId")
          .append(i + 1)
          .append("\"/>");
    }
    xml.append("""
          </sheets>
        </workbook>
        """);
    return xml.toString();
  }

  private String buildWorkbookRelsXml(int sheetCount) {
    StringBuilder xml = new StringBuilder("""
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
        """);
    for (int i = 0; i < sheetCount; i++) {
      xml.append("  <Relationship Id=\"rId")
          .append(i + 1)
          .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
          .append(i + 1)
          .append(".xml\"/>");
    }
    xml.append("  <Relationship Id=\"rId")
        .append(sheetCount + 1)
        .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
        .append("""
        </Relationships>
        """);
    return xml.toString();
  }

  private String buildStylesXml() {
    return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <fonts count="1">
            <font>
              <sz val="11"/>
              <name val="Calibri"/>
              <family val="2"/>
            </font>
          </fonts>
          <fills count="2">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
          </fills>
          <borders count="1">
            <border><left/><right/><top/><bottom/><diagonal/></border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
          </cellXfs>
          <cellStyles count="1">
            <cellStyle name="Normal" xfId="0" builtinId="0"/>
          </cellStyles>
        </styleSheet>
        """;
  }

  private String buildWorksheetXml(List<List<Object>> rows) {
    StringBuilder xml = new StringBuilder("""
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <sheetData>
        """);
    for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
      int excelRow = rowIndex + 1;
      List<Object> row = rows.get(rowIndex);
      xml.append("    <row r=\"").append(excelRow).append("\">");
      for (int columnIndex = 0; columnIndex < row.size(); columnIndex++) {
        Object value = row.get(columnIndex);
        if (value == null) {
          continue;
        }
        xml.append(buildCell(columnIndex + 1, excelRow, value));
      }
      xml.append("</row>");
    }
    xml.append("""
          </sheetData>
        </worksheet>
        """);
    return xml.toString();
  }

  private String buildCell(int columnIndex, int rowIndex, Object value) {
    String cellRef = toColumnName(columnIndex) + rowIndex;
    if (value instanceof Number number) {
      return "<c r=\"" + cellRef + "\"><v>" + numericValue(number) + "</v></c>";
    }
    if (value instanceof Boolean bool) {
      return "<c r=\"" + cellRef + "\" t=\"b\"><v>" + (bool ? "1" : "0") + "</v></c>";
    }

    String text = sanitizeText(String.valueOf(value));
    return "<c r=\"" + cellRef + "\" t=\"inlineStr\"><is><t xml:space=\"preserve\">"
        + escapeXml(text)
        + "</t></is></c>";
  }

  private String numericValue(Number number) {
    if (number instanceof Float || number instanceof Double || number instanceof BigDecimal) {
      return BigDecimal.valueOf(number.doubleValue()).stripTrailingZeros().toPlainString();
    }
    return String.valueOf(number);
  }

  private String toColumnName(int index) {
    int value = index;
    StringBuilder name = new StringBuilder();
    while (value > 0) {
      int remainder = (value - 1) % 26;
      name.insert(0, (char) ('A' + remainder));
      value = (value - 1) / 26;
    }
    return name.toString();
  }

  private String sanitizeText(String text) {
    StringBuilder sanitized = new StringBuilder();
    text.codePoints().forEach(codePoint -> {
      if (codePoint == 0x9 || codePoint == 0xA || codePoint == 0xD
          || (codePoint >= 0x20 && codePoint <= 0xD7FF)
          || (codePoint >= 0xE000 && codePoint <= 0xFFFD)
          || (codePoint >= 0x10000 && codePoint <= 0x10FFFF)) {
        sanitized.appendCodePoint(codePoint);
      }
    });
    return sanitized.toString();
  }

  private String escapeXml(String value) {
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;");
  }

  private record SheetData(String name, List<List<Object>> rows) {
  }
}
