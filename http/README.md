# HTTP Client 테스트 가이드

IntelliJ IDEA의 HTTP Client를 사용하여 API를 테스트할 수 있습니다.

## 파일 설명

### 1. `api.http`
개별 API 엔드포인트 테스트용 파일입니다.

**포함 내용**:
- 태그별 순위 조회 (인기/상승/하락/거래량)
- 종목 상세 조회
- 랜덤 데이터 변경
- 에러 케이스 테스트

**사용 방법**:
1. IntelliJ IDEA에서 `api.http` 파일 열기
2. 테스트하고 싶은 요청 옆의 ▶ 버튼 클릭
3. 또는 요청 라인에 커서를 두고 `Ctrl+Enter` (Mac: `Cmd+Enter`)

### 2. `scenario.http`
실제 사용 시나리오를 순차적으로 테스트하는 파일입니다.

**포함 시나리오**:
1. **순위 조회 및 페이징** - 페이지네이션 동작 확인
2. **조회수 증가 및 인기 순위 변동** - 종목 조회 시 인기도 상승 확인
3. **가격 변동 및 상승/하락 순위 변동** - 가격 변경에 따른 순위 변화
4. **거래량 순위 변동** - 거래량 변경에 따른 순위 변화
5. **전체 순위 종합 확인** - 모든 태그 순위 동시 확인
6. **특정 종목 집중 조회** - 인기도 상승 시뮬레이션
7. **페이징 경계 테스트** - 페이지 경계값 테스트
8. **에러 처리 테스트** - 다양한 에러 상황 검증

**사용 방법**:
1. 시나리오 단위로 순차적으로 실행
2. 각 Step을 순서대로 실행하여 결과 확인
3. 비동기 처리를 고려하여 일부 요청 간 짧은 대기 시간 필요

## 실행 전 준비사항

### 1. 애플리케이션 실행
```bash
./gradlew bootRun
```

### 2. 서버 확인
```bash
curl http://localhost:8080/actuator/health
```

## 주요 변수

두 파일 모두 공통 변수를 사용합니다:

```
@baseUrl = http://localhost:8080/api/v1
```

필요시 환경별로 변수를 변경할 수 있습니다:
```
# 로컬
@baseUrl = http://localhost:8080/api/v1

# 개발 서버
@baseUrl = http://dev.example.com/api/v1

# 운영 서버
@baseUrl = https://api.example.com/api/v1
```

## 응답 확인

IntelliJ IDEA의 HTTP Client는 다음 정보를 제공합니다:
- HTTP 상태 코드
- 응답 헤더
- 응답 본문 (JSON 포맷팅)
- 응답 시간

## 팁

### 1. 여러 요청 연속 실행
시나리오 파일에서 `###`로 구분된 여러 요청을 한 번에 실행:
- 요청 블록 선택 후 `Ctrl+Enter` (Mac: `Cmd+Enter`)

### 2. 응답 저장
실행 후 응답 창에서 우클릭 → `Save Response`로 응답 저장 가능

### 3. 환경 변수 파일
`http-client.env.json` 파일을 생성하여 환경별 변수 관리 가능:

```json
{
  "dev": {
    "baseUrl": "http://localhost:8080/api/v1"
  },
  "prod": {
    "baseUrl": "https://api.example.com/api/v1"
  }
}
```

### 4. 응답 검증
IntelliJ IDEA는 JavaScript로 응답 검증 가능:

```http
GET {{baseUrl}}/rankings/popular?page=0&size=5

> {%
    client.test("Status is 200", function() {
        client.assert(response.status === 200, "Response status is not 200");
    });

    client.test("Has content", function() {
        client.assert(response.body.content.length > 0, "Content is empty");
    });
%}
```

## 예시: 전체 테스트 플로우

```http
### 1. 초기 인기 순위 확인
GET {{baseUrl}}/rankings/popular?page=0&size=5

### 2. 삼성전자 10회 조회 (인기도 상승)
GET {{baseUrl}}/stocks/5930
### (위 요청을 10번 반복 실행)

### 3. 인기 순위 재확인 (삼성전자 순위 변동 확인)
GET {{baseUrl}}/rankings/popular?page=0&size=5

### 4. 가격 랜덤 변경
POST {{baseUrl}}/test/randomize
Content-Type: application/json

{
  "targetTag": "rising",
  "count": 10
}

### 5. 상승 순위 확인
GET {{baseUrl}}/rankings/rising?page=0&size=10
```

## 문제 해결

### 서버 연결 실패
- 애플리케이션이 실행 중인지 확인
- 포트 8080이 사용 가능한지 확인

### 비동기 처리 지연
- RabbitMQ를 통한 비동기 처리로 인해 즉시 반영되지 않을 수 있음
- 1-2초 대기 후 재조회

### JSON 파싱 오류
- Content-Type 헤더가 `application/json`인지 확인
- JSON 문법 오류 확인

## 참고 자료

- [IntelliJ IDEA HTTP Client 공식 문서](https://www.jetbrains.com/help/idea/http-client-in-product-code-editor.html)
- [프로젝트 README.md](../README.md)
