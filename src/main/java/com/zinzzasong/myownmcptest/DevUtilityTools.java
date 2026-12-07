package com.zinzzasong.myownmcptest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

@Service
public class DevUtilityTools {
  private static final int DEFAULT_MAX_LINES = 50;
  private static final int HARD_MAX_LINES = 200;

  @Tool(description = "지정한 로그 파일에서 최근 ERROR, Exception 및 관련 스택트레이스만 추출하여 반환")
  public String readRecentErrors(
      @ToolParam(description = "읽을 로그 파일의 절대 경로 (예: C:\\logs\\app.log)") String logFilePath,
      @ToolParam(description = "반환할 최대 줄 수 (기본값 50, 최대 200)", required = false) Integer maxLines) {
    Path path = Path.of(logFilePath);
    if (!Files.exists(path) || !Files.isRegularFile(path))
      return "오류: 해당 경로에 파일이 존재하지 않습니다 ->" + logFilePath;

    int limit = (maxLines == null || maxLines <= 0)
        ? DEFAULT_MAX_LINES
        : Math.min(maxLines, HARD_MAX_LINES);

    List<String> errorLines = new ArrayList<>();
    boolean inStackTrace = false;

    try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
      String line;
      while ((line = reader.readLine()) != null) {
        boolean isErrorStart = line.contains("ERROR")
            || line.contains("Exception")
            || line.contains("Caused by:");

        boolean isTraceLine = inStackTrace
            && (line.startsWith("\t") || line.startsWith(" at ") || line.startsWith("... "));

        if (isErrorStart) {
          errorLines.add(line);
          inStackTrace = true;
        } else if (isTraceLine)
          errorLines.add(line);
        else
          inStackTrace = false;
      }
    } catch (IOException e) {
      return "오류: 로그 파일을 읽는 중 문제가 발생 -> " + e.getMessage();
    }

    if (errorLines.isEmpty())
      return "로그 파일에서 ERROR 또는 Exception 내역을 찾지 못했습니다.";

    int start = Math.max(0, errorLines.size() - limit);

    List<String> recent = errorLines.subList(start, errorLines.size());

    return String.format("[총 %d줄 중 최근 %d줄 반환]%n%s",
        errorLines.size(), recent.size(), String.join(System.lineSeparator(), recent));
  }

  @Tool(description = "Windows 로컬 환경에서 특정 포트를 점유 중인 프로세스(PID 및 프로세스명)를 조회")
  public String checkPortUsage(
      @ToolParam(description = "확인할 포트 번호 (예: 8080, 3306, 6379)") int port) {
    if (port < 1 || port > 65535)
      return "오류: 포트 번호는 1 ~ 65535 사이여야 합니다.";

    List<String> matchedConnections = new ArrayList<>();
    Set<String> pids = new LinkedHashSet<>();
    Pattern portPattern = Pattern.compile(":" + port + "\\s+");

    try {
      Process netstat = new ProcessBuilder("cmd.exe", "/c", "chcp 65001 > nul && netstat -ano")
          .redirectErrorStream(true)
          .start();

      try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(netstat.getInputStream(), StandardCharsets.UTF_8))) {
        String line;
        while ((line = reader.readLine()) != null) {
          Matcher matcher = portPattern.matcher(line);
          if (matcher.find()) {
            String trimmed = line.trim();
            matchedConnections.add(trimmed);

            String[] tokens = trimmed.split("\\s+");
            if (tokens.length > 0)
              pids.add(tokens[tokens.length - 1]);
          }
        }
      }
      netstat.waitFor();
    } catch (Exception e) {
      return "오류: 포트 조회 실행 실패 -> " + e.getMessage();
    }

    if (matchedConnections.isEmpty())
      return "포트 " + port + "은(는) 현재 사용 중이지 않습니다.";

    StringBuilder result = new StringBuilder();
    result.append("[포트 ").append(port).append(" 연결 정보]\n");
    matchedConnections.forEach(conn -> result.append(conn).append("\n"));

    result.append("\n[점유 프로세스 상세]\n");
    for (String pid : pids)
      result.append("PID ").append(pid).append(" -> ").append(getProcessName(pid)).append("\n");

    return result.toString().trim();
  }

  private String getProcessName(String pid) {
    try {
      Process tasklist = new ProcessBuilder(
          "cmd.exe", "/c", "chcp 65001 > nul && tasklist /FI \"PID eq " + pid + "\" /FO CSV /NH")
          .redirectErrorStream(true)
          .start();

      try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(tasklist.getInputStream(), StandardCharsets.UTF_8))) {
        String line = reader.readLine();
        if (line != null && !line.isBlank())
          return line.split(",")[0].replace("\"", "");
      }
      tasklist.waitFor();
    } catch (Exception ignored) {
    }

    return "알 수 없음";
  }
}
