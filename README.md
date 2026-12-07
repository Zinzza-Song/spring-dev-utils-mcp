# Spring Boot Dev Utility MCP Server

로컬 백엔드 개발 및 디버깅 생산성을 높이기 위해 **Spring Boot**와 **Spring AI**로 구현한 커스텀 **MCP(Model Context Protocol) 서버**입니다.  
AI 에이전트(Antigravity, VS Code 등)와 **STDIO(JSON-RPC)** 방식으로 통신하여, 터미널이나 로그 파일을 직접 오가지 않고 채팅창에서 로컬 개발 환경을 즉시 진단할 수 있도록 설계했습니다.

---

## Demo

### 1. 에러 로그 자동 분석 (`readRecentErrors`)
![에러 로그 분석](./docs/images/error-analysis.png)

### 2. 로컬 포트 점유 확인 (`checkPortUsage`)
![포트 점유 확인](./docs/images/port-check.png)

---

## Architecture

```text
[AI Client (Antigravity / VS Code)]
        │
        │  STDIO (JSON-RPC 2.0)
        ▼
[Spring Boot MCP Server (Local JAR)]
        ├── readRecentErrors ──▶ Local Log File Filtering
        └── checkPortUsage   ──▶ Windows netstat / tasklist
```

---

## Tech Stack

- **Language:** Java
- **Framework:** Spring Boot, Spring AI (`spring-ai-starter-mcp-server`)
- **Build Tool:** Gradle
- **Protocol:** Model Context Protocol (STDIO Transport)
- **Target OS:** Windows

---

## Implemented Tools

| Tool Name | 설명 | 주요 설계 포인트 |
| :--- | :--- | :--- |
| `readRecentErrors` | 지정한 로그 파일에서 최근 `ERROR`, `Exception` 및 관련 스택트레이스만 추출 | AI 컨텍스트 토큰 낭비를 막기 위해 `INFO` 로그를 제외하고 최대 줄 수(기본 50줄, 최대 200줄) 제한 적용 |
| `checkPortUsage` | 로컬 환경에서 특정 포트(8080, 3306 등)를 점유 중인 프로세스의 PID와 이름 조회 | Windows 환경 한글 깨짐 방지를 위해 `chcp 65001`(UTF-8) 적용 및 `netstat` + `tasklist` 연계 조회 |

---

## Key Implementation Notes

- **STDIO 통신 보호:** `application.yml`에서 `web-application-type: none`, `banner-mode: off`, 콘솔 로그 출력을 비활성화하여 표준 출력(`stdout`)에 JSON-RPC 외의 문자열이 섞이는 문제를 방지했습니다.
- **Tool 등록 구조:** `@Tool` 및 `@ToolParam` 어노테이션으로 도구를 선언하고 `MethodToolCallbackProvider` 빈을 통해 MCP 클라이언트에 노출했습니다.

---

## Getting Started

### 1. Build JAR
```bash
./gradlew clean bootJar
```

### 2. MCP Client Configuration (`mcp_config.json`)
사용 중인 AI 클라이언트(예: Antigravity 전역 설정 `mcp_config.json`)에 빌드된 JAR 경로를 등록합니다.

```json
{
  "mcpServers": {
    "my-spring-mcp": {
      "command": "java",
      "args": [
        "-jar",
        "C:\\path\\to\\myownmcptest\\build\\libs\\myownmcptest-0.0.1-SNAPSHOT.jar"
      ]
    }
  }
}
```

### 3. Usage Examples
- *"my-spring-mcp 서버를 사용해서 8080, 3306 포트 점유 상태 확인해 줘."*
- *"my-spring-mcp 서버의 readRecentErrors 도구로 `C:\logs\app.log` 최근 에러 읽고 원인 분석해 줘."*

---

## Roadmap

- [x] 로컬 로그 파일 에러/스택트레이스 필터링 (`readRecentErrors`)
- [x] Windows 로컬 포트 점유 프로세스 조회 (`checkPortUsage`)
- [ ] 읽기 전용 DB 조회 도구 (`SELECT` / `SHOW` 전용, 쓰기 쿼리 차단)
- [ ] 프로젝트별 환경변수 기반 설정 확장