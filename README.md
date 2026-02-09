# 카카오페이증권 실시간 순위 서비스

실시간 주식 순위 정보를 제공하는 RESTful API 서비스

## 목차
- [프로젝트 개요](#프로젝트-개요)
- [기술 스택](#기술-스택)
- [아키텍처 설계](#아키텍처-설계)
- [핵심 문제 해결 전략](#핵심-문제-해결-전략)
- [실행 방법](#실행-방법)
- [API 명세](#api-명세)
- [테스트 실행](#테스트-실행)

## 프로젝트 개요

### 주요 기능
- **4가지 태그별 순위 조회**
  - 인기 (조회수 기준)
  - 상승 (가격 상승률 기준)
  - 하락 (가격 하락률 기준)
  - 거래량 (거래량 기준)
- **페이징 지원** (기본 20개 항목)
- **종목 상세 조회** (조회 시 자동으로 조회수 증가)
- **테스트용 랜덤 데이터 변경 API**
- **애플리케이션 시작 시 자동 데이터 로딩** (`sample-data.csv`)

## 기술 스택

### Backend
- **Java 21**
- **Spring Boot 3.4.2**
  - Spring Web
  - Spring Data JPA
  - Spring Data Redis
  - Spring AMQP
  - Spring Boot Docker Compose Support

### Infrastructure
- **PostgreSQL 16** - 주식 기본 정보 저장
- **Valkey 8** - 순위 캐시 및 조회수 관리 (Redis 호환)
- **RabbitMQ 3** - 비동기 이벤트 처리

### Database Migration
- **Flyway** - 스키마 버전 관리

### Build Tool
- **Gradle 8.x** (Kotlin DSL)

## 아키텍처 설계

### 1. 도메인 중심 패키지 구조

```
src/main/java/com/kakaopaysec/ranking/
├── domain/
│   ├── stock/         # 주식 도메인
│   │   ├── entity/
│   │   ├── repository/
│   │   ├── service/
│   │   └── dto/
│   └── ranking/       # 순위 도메인
│       ├── service/
│       └── dto/
├── api/               # API 레이어
│   ├── controller/
│   ├── dto/
│   └── exception/
└── infra/             # 인프라 레이어
    ├── loader/        # 데이터 로더
    ├── cache/         # 캐시 설정
    ├── messaging/     # 메시징
    └── persistence/
```

### 2. 데이터 모델

#### Stock (PostgreSQL)
```sql
CREATE TABLE stock (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    price BIGINT NOT NULL,
    price_yesterday BIGINT NOT NULL,
    volume BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
```

#### StockView (PostgreSQL)
```sql
CREATE TABLE stock_view (
    id BIGSERIAL PRIMARY KEY,
    stock_id BIGINT NOT NULL,
    viewed_at TIMESTAMP NOT NULL,
    FOREIGN KEY (stock_id) REFERENCES stock(id)
);

CREATE INDEX idx_stock_view_stock_id_viewed_at ON stock_view(stock_id, viewed_at DESC);
```

### 3. 캐싱 전략 (Valkey)

#### 조회수 카운터
- **Key**: `stock:views:{stockCode}`
- **Type**: String (Counter)
- **용도**: 실시간 조회수 증가

#### 순위 데이터 (Sorted Set)
- **Key**: `ranking:{tag}` (예: `ranking:popular`, `ranking:rising`)
- **Type**: Sorted Set
- **Score**: 정렬 기준값 (조회수, 상승률, 하락률, 거래량)
- **Member**: 종목 코드

**장점**:
- O(log N) 복잡도로 실시간 순위 조회
- ZREVRANGE 명령으로 효율적인 페이징
- 원자적 업데이트로 순위 일관성 보장

### 4. 비동기 처리 (RabbitMQ)

#### Queue 1: stock.view.queue
- **용도**: 조회 이벤트 처리
- **처리 로직**:
  1. Valkey 조회수 증가 (INCR)
  2. StockView 테이블에 이력 기록
  3. 인기 순위 갱신

#### Queue 2: ranking.update.queue
- **용도**: 가격/거래량 변경 시 순위 갱신
- **처리 로직**:
  1. Stock 정보 조회
  2. 변동률 계산
  3. Valkey Sorted Set 갱신 (ZADD)

### 5. 데이터 플로우

```
[종목 조회 요청]
    ↓
[StockController]
    ↓
[RabbitMQ: stock.view.queue] ← 비동기 이벤트 발행
    ↓
[StockViewEventListener]
    ↓
[Valkey 조회수 증가 + 인기 순위 갱신]
    ↓
[StockView 이력 저장]
```

```
[순위 조회 요청]
    ↓
[RankingController]
    ↓
[RankingService]
    ↓
[Valkey: ZREVRANGE ranking:{tag}] ← O(log N) 복잡도
    ↓
[PostgreSQL: Stock 상세 정보 조회]
    ↓
[응답 반환]
```

## 핵심 문제 해결 전략

### 1. 대량 트래픽 대응

#### 문제
- 실시간 순위 서비스는 높은 읽기 트래픽 발생
- 매 조회마다 DB에서 순위 계산 시 성능 저하

#### 해결 방안
- **Valkey Sorted Set 활용**
  - 순위 데이터를 Valkey에 캐싱
  - ZREVRANGE 명령으로 O(log N) 복잡도 조회
  - DB 부하 최소화

- **비동기 처리 (RabbitMQ)**
  - 조회 이벤트를 큐에 적재 후 비동기 처리
  - API 응답 속도 향상 (조회 이력 저장이 응답을 블로킹하지 않음)
  - 초당 1000+ 이벤트 처리 가능

- **DB 인덱스 최적화**
  - `stock(code)`: 종목 코드 조회 최적화
  - `stock_view(stock_id, viewed_at)`: 조회 이력 집계 최적화

### 2. 실시간 순위 갱신

#### 문제
- 가격/거래량 변경 시 즉시 순위 반영 필요
- 배치 방식은 지연 발생

#### 해결 방안
- **이벤트 기반 실시간 갱신**
  - 가격/거래량 변경 시 RabbitMQ 이벤트 발행
  - `RankingUpdateEventListener`에서 즉시 순위 재계산
  - Valkey Sorted Set ZADD로 원자적 업데이트
  - **이벤트 발생 후 100ms 이내 반영**

- **조회수 기반 인기 순위**
  - Valkey Counter로 실시간 조회수 증가
  - 조회 이벤트 발생 시 인기 순위 자동 갱신

### 3. 순위 일관성

#### 문제
- 동시 다발적인 가격/조회수 변경 시 순위 불일치 가능

#### 해결 방안
- **Valkey 원자적 연산**
  - INCR, ZADD 명령은 원자적으로 실행
  - 동시성 제어 불필요

- **이벤트 소싱 패턴**
  - 모든 변경을 이벤트로 처리
  - 순서 보장 (RabbitMQ Queue)

### 4. 성능 최적화

#### 측정 지표
- **API 응답 시간**: < 100ms (목표)
- **Valkey 캐시 히트율**: > 95%
- **RabbitMQ 처리량**: 초당 1000+ 이벤트

#### 최적화 기법
- **Pagination**: 대량 데이터 조회 시 페이징으로 응답 크기 제한
- **Connection Pool**: PostgreSQL, Valkey, RabbitMQ 커넥션 풀 설정
- **JPA Batch Fetch**: N+1 문제 방지 (`default_batch_fetch_size: 100`)

## 실행 방법

### 사전 요구사항
- Java 21
- Docker & Docker Compose

### 1. 애플리케이션 실행

```bash
# Gradle 빌드 및 실행 (Docker Compose 자동 시작)
./gradlew bootRun
```

**Spring Boot Docker Compose Support**가 자동으로 다음을 실행합니다:
- PostgreSQL 16
- Valkey 8
- RabbitMQ 3

### 2. 데이터 로딩 확인

애플리케이션 시작 시 자동으로:
1. `sample-data.csv` 파일 로드 (120개 종목)
2. PostgreSQL에 데이터 저장 (이미 존재하는 종목은 skip)
3. Valkey에 초기 순위 생성

로그 확인:
```
CSV data loading completed. New: 120, Skipped: 0, Total: 120
Rankings initialization completed
```

### 3. 인프라 확인

- **PostgreSQL**: `localhost:5432` (ranking/ranking)
- **Valkey**: `localhost:6379`
- **RabbitMQ Management**: `http://localhost:15672` (ranking/ranking)

## API 명세

### 1. 태그별 순위 조회

```http
GET /api/v1/rankings/{tag}?page=0&size=20
```

**Path Parameters**:
- `tag`: 순위 태그 (`popular`, `rising`, `falling`, `volume`)

**Query Parameters**:
- `page`: 페이지 번호 (0부터 시작, 기본값: 0)
- `size`: 페이지 크기 (1-100, 기본값: 20)

**Response**:
```json
{
  "content": [
    {
      "rank": 1,
      "code": "5930",
      "name": "삼성전자",
      "price": 61500,
      "priceYesterday": 62115,
      "changeRate": -0.99,
      "changeAmount": -615,
      "volume": 9757604,
      "score": 12345.0
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "numberOfElements": 20,
    "first": true,
    "last": false
  },
  "totalElements": 120,
  "totalPages": 6
}
```

**예시**:
```bash
# 인기 순위 1페이지 (1-20위)
curl "http://localhost:8080/api/v1/rankings/popular?page=0&size=20"

# 상승 순위 2페이지 (21-40위)
curl "http://localhost:8080/api/v1/rankings/rising?page=1&size=20"

# 거래량 순위 (상위 10개)
curl "http://localhost:8080/api/v1/rankings/volume?page=0&size=10"
```

### 2. 종목 상세 조회

```http
GET /api/v1/stocks/{code}
```

**Path Parameters**:
- `code`: 종목 코드 (예: `5930`)

**Response**:
```json
{
  "code": "5930",
  "name": "삼성전자",
  "price": 61500,
  "priceYesterday": 62115,
  "changeRate": -0.99,
  "changeAmount": -615,
  "volume": 9757604,
  "viewCount": 12345
}
```

**부가 효과**:
- 조회 시 자동으로 조회수 증가 (비동기)
- 인기 순위 자동 갱신

**예시**:
```bash
curl "http://localhost:8080/api/v1/stocks/5930"
```

### 3. 테스트용 랜덤 데이터 변경

```http
POST /api/v1/test/randomize
Content-Type: application/json
```

**Request**:
```json
{
  "targetTag": "all",
  "count": 10
}
```

**Parameters**:
- `targetTag`: 변경 대상 (`all`, `popular`, `rising`, `falling`, `volume`)
- `count`: 변경할 종목 수 (최소 1)

**Response**:
```json
{
  "message": "Successfully randomized 10 stocks",
  "affectedStocks": ["5930", "373220", "660", ...]
}
```

**변경 내용**:
- `all`: 가격(±10%), 거래량(±30%), 조회수(0-100000) 모두 랜덤 변경
- `popular`: 조회수만 랜덤 변경 (0-100000)
- `rising` / `falling`: 가격만 랜덤 변경 (±10%)
- `volume`: 거래량만 랜덤 변경 (±30%)

**예시**:
```bash
# 전체 데이터 10개 종목 랜덤 변경
curl -X POST "http://localhost:8080/api/v1/test/randomize" \
  -H "Content-Type: application/json" \
  -d '{"targetTag":"all","count":10}'

# 인기 순위만 5개 종목 랜덤 변경
curl -X POST "http://localhost:8080/api/v1/test/randomize" \
  -H "Content-Type: application/json" \
  -d '{"targetTag":"popular","count":5}'
```

### 4. 에러 응답

**공통 에러 형식**:
```json
{
  "error": "NOT_FOUND",
  "message": "Stock not found: INVALID",
  "status": 404,
  "timestamp": "2026-02-05T14:30:00"
}
```

**HTTP 상태 코드**:
- `400 Bad Request`: 잘못된 요청 (유효하지 않은 태그, 파라미터)
- `404 Not Found`: 종목 미존재
- `500 Internal Server Error`: 서버 오류

## 테스트 실행

### 1. 단위 테스트

```bash
./gradlew test
```

### 2. 전체 빌드

```bash
./gradlew build
```

### 3. IntelliJ IDEA HTTP Client 테스트

프로젝트의 `http/` 디렉토리에 API 테스트 파일이 준비되어 있습니다:

- **`api.http`**: 개별 API 엔드포인트 테스트
- **`scenario.http`**: 실제 사용 시나리오 테스트 (8가지 시나리오)

**사용 방법**:
1. IntelliJ IDEA에서 `.http` 파일 열기
2. 요청 옆의 ▶ 버튼 클릭 또는 `Ctrl+Enter` (Mac: `Cmd+Enter`)
3. 응답 확인

자세한 내용은 [`http/README.md`](http/README.md)를 참고하세요.

### 4. 수동 테스트 시나리오 (curl)

#### 시나리오 1: 순위 조회 및 페이징
```bash
# 1. 인기 순위 조회
curl "http://localhost:8080/api/v1/rankings/popular?page=0&size=5"

# 2. 다음 페이지 조회
curl "http://localhost:8080/api/v1/rankings/popular?page=1&size=5"
```

#### 시나리오 2: 조회수 증가 및 순위 변동
```bash
# 1. 삼성전자 조회 (조회수 증가)
curl "http://localhost:8080/api/v1/stocks/5930"

# 2. 다시 조회 (viewCount 증가 확인)
curl "http://localhost:8080/api/v1/stocks/5930"

# 3. 인기 순위 확인 (순위 변동 확인)
curl "http://localhost:8080/api/v1/rankings/popular?page=0&size=5"
```

#### 시나리오 3: 랜덤 데이터 변경 및 순위 갱신
```bash
# 1. 현재 상승 순위 조회
curl "http://localhost:8080/api/v1/rankings/rising?page=0&size=5"

# 2. 가격 랜덤 변경
curl -X POST "http://localhost:8080/api/v1/test/randomize" \
  -H "Content-Type: application/json" \
  -d '{"targetTag":"rising","count":10}'

# 3. 변경된 상승 순위 확인
curl "http://localhost:8080/api/v1/rankings/rising?page=0&size=5"
```

## 프로젝트 구조

```
hello-ranking/
├── build.gradle.kts                    # Gradle 빌드 스크립트
├── compose.yaml                        # Docker Compose 설정
├── src/
│   ├── main/
│   │   ├── java/com/kakaopaysec/ranking/
│   │   │   ├── RankingApplication.java
│   │   │   ├── domain/
│   │   │   │   ├── stock/
│   │   │   │   │   ├── entity/
│   │   │   │   │   │   ├── Stock.java
│   │   │   │   │   │   └── StockView.java
│   │   │   │   │   ├── repository/
│   │   │   │   │   │   ├── StockRepository.java
│   │   │   │   │   │   └── StockViewRepository.java
│   │   │   │   │   ├── service/
│   │   │   │   │   │   └── StockService.java
│   │   │   │   │   └── dto/
│   │   │   │   │       ├── StockResponse.java
│   │   │   │   │       └── StockDetailResponse.java
│   │   │   │   └── ranking/
│   │   │   │       ├── service/
│   │   │   │       │   ├── RankingService.java
│   │   │   │       │   └── RankingCacheService.java
│   │   │   │       └── dto/
│   │   │   │           ├── RankingResponse.java
│   │   │   │           └── RankedStockDto.java
│   │   │   ├── api/
│   │   │   │   ├── controller/
│   │   │   │   │   ├── RankingController.java
│   │   │   │   │   ├── StockController.java
│   │   │   │   │   └── TestController.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── RandomizeRequest.java
│   │   │   │   │   └── RandomizeResponse.java
│   │   │   │   └── exception/
│   │   │   │       ├── GlobalExceptionHandler.java
│   │   │   │       ├── ErrorResponse.java
│   │   │   │       ├── StockNotFoundException.java
│   │   │   │       └── InvalidTagException.java
│   │   │   └── infra/
│   │   │       ├── loader/
│   │   │       │   ├── CsvDataLoader.java
│   │   │       │   └── RankingInitializer.java
│   │   │       ├── cache/
│   │   │       │   └── ValkeyConfig.java
│   │   │       └── messaging/
│   │   │           ├── RabbitMQConfig.java
│   │   │           ├── StockViewEvent.java
│   │   │           ├── RankingUpdateEvent.java
│   │   │           ├── StockViewEventProducer.java
│   │   │           ├── StockViewEventListener.java
│   │   │           └── RankingUpdateEventListener.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── sample-data.csv
│   │       └── db/migration/
│   │           ├── V1__init_schema.sql
│   │           └── V2__create_indexes.sql
│   └── test/
│       └── java/com/kakaopaysec/ranking/
│           ├── domain/ranking/service/
│           │   └── RankingServiceTest.java
│           └── api/controller/
│               └── RankingControllerTest.java
└── README.md
```

## 개선 가능 사항

### 단기 개선
1. **Spring Cache Abstraction** 적용 (`@Cacheable` 어노테이션)
2. **API 문서 자동화** (Swagger/SpringDoc)
3. **메트릭 수집** (Micrometer + Prometheus)

### 장기 개선
1. **Kafka 도입**: 이벤트 스트리밍 기반 실시간 분석
2. **Elasticsearch**: 전문 검색 및 복합 쿼리 지원
3. **Grafana 대시보드**: 실시간 모니터링
4. **Rate Limiting**: API 호출 제한 (Redis 기반)
5. **Read Replica**: PostgreSQL 읽기 전용 복제본

## 라이선스

본 프로젝트는 카카오페이증권 서버개발자 과제로 작성되었습니다.
