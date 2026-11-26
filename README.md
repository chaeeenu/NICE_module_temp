# NICE 통합인증서비스 연동 연습 프로젝트

NICE 통합인증서비스(본인인증)를 Java + Spring Boot로 연동하는 연습 프로젝트입니다.
NiceIntcClient JAR(모듈 방식)을 사용하여 토큰 발급, URL 요청, 결과 조회, 복호화를 JAR 내부에서 처리합니다.

## 기술 스택

- Java 21
- Spring Boot 3.2.5
- Thymeleaf
- Maven
- Lombok 1.18.36
- NiceIntcClient-1.0.jar (NICE 제공 통합인증 모듈)

## 사전 준비

### 1. NICE API 계정 발급

[NICE 개발자센터](https://www.niceapi.co.kr)에서 계정을 발급받아야 합니다.
(사업자등록번호 필요)

발급받아야 할 항목:
- **Client ID**: API 클라이언트 식별자
- **Client Secret**: API 클라이언트 시크릿

### 2. 설정

`src/main/resources/application.yml`에서 발급받은 값을 설정합니다:

```yaml
nice:
  client-id: "발급받은_CLIENT_ID"
  client-secret: "발급받은_CLIENT_SECRET"
  result-url: http://localhost:8080/auth/nice/callback
  api-url: https://auth.niceid.co.kr
  mock-enabled: false
```

또는 환경변수로 설정:

```bash
export NICE_CLIENT_ID=발급받은_CLIENT_ID
export NICE_CLIENT_SECRET=발급받은_CLIENT_SECRET
```

> API 키가 없는 경우 `mock-enabled: true`로 설정하면 더미 데이터로 전체 흐름을 테스트할 수 있습니다.

## 실행 방법

```bash
mvn spring-boot:run
```

브라우저에서 접속: http://localhost:8080/auth/nice/request

## 인증 흐름

### 전체 흐름도

```
┌─────────┐      ┌──────────────┐      ┌────────────────┐      ┌───────────┐
│  사용자   │      │   우리 서버    │      │ NiceIntcClient  │      │ NICE API  │
│ (브라우저) │      │ (Spring Boot) │      │     (JAR)       │      │   서버     │
└────┬────┘      └──────┬───────┘      └───────┬────────┘      └─────┬─────┘
     │                   │                      │                     │
     │  1. 페이지 요청     │                      │                     │
     │──GET /request────→│                      │                     │
     │                   │  2. 인증 URL 요청      │                     │
     │                   │─getAuthUrl()────────→│                     │
     │                   │                      │  토큰 발급 요청        │
     │                   │                      │────────────────────→│
     │                   │                      │  토큰 반환            │
     │                   │                      │←────────────────────│
     │                   │                      │  인증 URL 요청        │
     │                   │                      │────────────────────→│
     │                   │                      │  authUrl 반환        │
     │                   │                      │←────────────────────│
     │                   │  3. authUrl 반환       │                     │
     │                   │←─────────────────────│                     │
     │  4. 인증 버튼 페이지 │                      │                     │
     │←─request.html─────│                      │                     │
     │                   │                      │                     │
     │  5. 인증 버튼 클릭 (팝업으로 authUrl 접속)   │                     │
     │──window.open(authUrl)───────────────────────────────────────→│
     │                   │                      │                     │
     │  6. NICE 표준 인증창에서 본인인증 수행        │                     │
     │                   │                      │    ┌───────────────┐│
     │                   │                      │    │ 인증수단 선택   ││
     │                   │                      │    │ - 휴대폰(M)    ││
     │                   │                      │    │ - 공동인증서(U) ││
     │                   │                      │    │ - 금융인증서(F) ││
     │                   │                      │    │ - 아이핀(I)    ││
     │                   │                      │    └───────────────┘│
     │                   │                      │                     │
     │  7. 인증 완료, 콜백으로 리다이렉트            │                     │
     │←─redirect: /callback?web_transaction_id=xxx────────────────────│
     │                   │                      │                     │
     │  8. 콜백 도착       │                      │                     │
     │──GET /callback────→│                      │                     │
     │                   │  9. 인증 결과 조회      │                     │
     │                   │─getAuthResult()─────→│                     │
     │                   │                      │  토큰 발급            │
     │                   │                      │────────────────────→│
     │                   │                      │←────────────────────│
     │                   │                      │  결과 조회 요청        │
     │                   │                      │────────────────────→│
     │                   │                      │  암호화된 결과 반환     │
     │                   │                      │←────────────────────│
     │                   │                      │  [JAR 내부 복호화]    │
     │                   │ 10. 복호화된 결과 반환   │                     │
     │                   │←─────────────────────│                     │
     │ 11. 결과 페이지     │                      │                     │
     │←─success.html─────│                      │                     │
     │  (이름, 생년월일,    │                      │                     │
     │   휴대폰번호 등)     │                      │                     │
```

### 단계별 설명

| 단계 | 엔드포인트/행위 | 설명 |
|:---:|----------------|------|
| 1 | `GET /auth/nice/request` | 사용자가 인증 요청 페이지에 접속 |
| 2-3 | `intcClient.getAuthUrl()` | JAR이 내부적으로 AccessToken 발급 + 인증 URL 요청 처리 |
| 4 | `request.html` 렌더링 | authUrl을 포함한 인증 버튼 페이지를 사용자에게 반환 |
| 5 | `window.open(authUrl)` | 사용자가 버튼을 클릭하면 NICE 표준 인증창이 팝업으로 열림 |
| 6 | NICE 표준창 | 사용자가 인증수단(휴대폰/공동인증서/금융인증서/아이핀)을 선택하여 본인인증 수행 |
| 7 | 리다이렉트 | 인증 완료 후 NICE가 `result-url`로 `web_transaction_id` 파라미터와 함께 리다이렉트 |
| 8 | `GET /auth/nice/callback` | 콜백 컨트롤러가 `web_transaction_id`를 수신 |
| 9-10 | `intcClient.getAuthResult()` | JAR이 내부적으로 토큰 발급 + 결과 조회 + 응답 복호화 처리 |
| 11 | `success.html` 렌더링 | 복호화된 인증 결과(이름, 생년월일, CI, DI 등)를 사용자에게 표시 |

### 세션에 저장되는 값

| 키 | 생성 시점 | 사용 시점 | 용도 |
|----|----------|----------|------|
| `niceRequestNo` | 1단계 (UUID 생성) | 8단계 (결과 조회) | 인증 요청 건 식별 |
| `niceTransactionId` | 3단계 (NICE 응답) | 8단계 (결과 조회) | NICE 거래 ID |

두 값 모두 콜백에서 사용 후 세션에서 삭제됩니다.

### JAR(NiceIntcClient)이 처리하는 것

- AccessToken 발급 및 관리
- API 경로 구성 (`/ido/intc/v1.0/auth/...`)
- 인증 결과 응답 복호화

### 개발자가 제공해야 하는 것

- `clientId`, `clientSecret` (NICE에서 발급)
- `apiDomain` (`https://auth.niceid.co.kr`)
- `requestNo` (요청 건 고유 번호)
- `resultUrl` (인증 완료 후 콜백 URL)
- `svcTypes` (인증수단 목록: M, F, U, I)

## Mock 모드

`nice.mock-enabled: true` 설정 시 실제 NICE API를 호출하지 않고 더미 데이터로 전체 흐름을 테스트할 수 있습니다.
API 키 발급이 불가능한 환경(사업자등록번호 없음 등)에서 개발/학습 용도로 사용합니다.

Mock 모드에서의 더미 사용자:
- 이름: 홍길동
- 생년월일: 19900101
- 휴대폰: 01012345678

## 프로젝트 구조

```
NICE_module/
├── lib/
│   └── NiceIntcClient-1.0.jar          # NICE 제공 통합인증 모듈 JAR
├── pom.xml
└── src/main/
    ├── java/com/practice/nice/
    │   ├── NiceModuleApplication.java      # 메인 클래스
    │   ├── config/
    │   │   └── NiceProperties.java         # NICE 설정값 바인딩 (@ConfigurationProperties)
    │   ├── controller/
    │   │   └── NiceAuthController.java     # 인증 요청/콜백/실패 엔드포인트
    │   ├── dto/
    │   │   └── NiceAuthResult.java         # 인증 결과 DTO
    │   └── service/
    │       └── NiceAuthService.java        # IntcClient 호출, Mock 처리
    └── resources/
        ├── application.yml                 # 서버/NICE 설정
        ├── templates/auth/
        │   ├── request.html                # 본인인증 버튼 페이지
        │   ├── success.html                # 인증 성공 결과 표시
        │   └── fail.html                   # 인증 실패 안내
        └── static/
            ├── css/style.css               # 스타일
            └── js/nice-auth.js             # 팝업 호출 스크립트
```
