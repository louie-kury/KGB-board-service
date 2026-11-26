# KGB Board Service

반려동물 커뮤니티의 게시판, 게시글, 댓글, 좋아요를 제공하는 Java 17 / Spring Boot 서비스다. 게시글과 댓글은 MySQL에 저장한다. 좋아요는 Kafka가 요청을 접수한 시점과 소비자가 DB에 반영하는 시점이 다르다.

## 기능과 API

| 기능 | 요청 | 동작 |
| --- | --- | --- |
| 게시판 | `GET /api/boards`, `POST /api/boards` | 게시판 목록 조회, 이름으로 생성 |
| 게시판 관리 | `PATCH`, `DELETE /api/boards/{boardId}` | 이름 변경, 삭제. 사용 중인 게시판은 삭제가 제한된다. |
| 게시글 | `GET`, `POST /api/posts` | 목록 조회, 글 작성. 목록은 `boardId`, `categoryId`로 필터링하고 `page`(0부터), `size`(기본 20)로 나눈다. |
| 게시글 상세 | `GET`, `PATCH`, `DELETE /api/posts/{id}` | 상세 조회, 작성자 권한을 확인한 뒤 수정·삭제 |
| 댓글·답글 | `GET`, `POST /api/posts/{postId}/comments` · `GET /api/comments/{id}/replies` | 게시글에 댓글·답글 작성, 댓글 목록 또는 특정 댓글의 답글 조회 |
| 댓글 관리 | `PATCH`, `DELETE /api/comments/{id}` | 작성자 권한을 확인한 뒤 수정·삭제 |
| 좋아요 | `PUT`, `DELETE /api/posts/{id}/like` · `PUT`, `DELETE /api/comments/{id}/like` | 등록·취소 요청에 `202 Accepted`와 `requestId`, `requestedLiked`를 반환한다. 합계와 `likedByMe`는 배치 반영 후 조회할 수 있다. |

게시글·댓글·좋아요 쓰기와 답글 목록 조회에는 Bearer 토큰이 필요하다. 글 작성 시 같은 회원이 같은 `Idempotency-Key`와 본문으로 재시도하면 같은 게시글 ID와 저장 시각을 받는다. 첨부 없는 글은 작성할 수 있다. 첨부 요청은 미디어 정책과 상태를 검사하지만, 파일 소유권 확인과 연결 계약이 구현될 때까지 준비된 파일도 503을 반환한다.

## 헥사고날 아키텍처를 코드에서 읽는 순서

[소스 루트](src/main/java/com/louiekury/board)는 먼저 기능별로 나뉜다. 각 기능 안에서 애플리케이션이 제공하는 작업을 입력 포트(`*UseCase`), 작업에 필요한 외부 기능을 출력 포트(`application.port.out`)로 정의한다. 아래는 **게시판 생성** 한 건의 호출 순서다.

```text
POST /api/boards
  → BoardController → BoardWebAdapter
  → CreateBoardUseCase → CreateBoardService
  → CreateBoardPort → BoardPersistenceAdapter → BoardJpaRepository → MySQL
```

`BoardWebAdapter`는 요청 DTO에서 이름을 꺼내 입력 포트를 호출한다. `CreateBoardService`는 트랜잭션 안에서 UUID를 발급해 도메인 객체 `Board`를 만들고 `CreateBoardPort.save(board)`를 호출한다. 이 포트를 구현한 `BoardPersistenceAdapter`가 도메인 객체를 JPA 엔티티로 바꿔 저장한다. 서비스가 참조하는 타입은 애플리케이션이 정의한 포트이고, Spring이 그 자리에 저장 어댑터를 주입한다. 결과는 `BoardResult → BoardResponseDto`를 거쳐 HTTP 201로 돌아간다.

| 패키지 (소스 루트 기준) | 역할과 읽어 볼 구현 |
| --- | --- |
| `board` | 게시판의 생성·조회·수정·삭제. `domain.Board`는 게시판을 표현하고, `adapter.out.persistence`는 JPA 엔티티와 저장소를 관리한다. |
| `post` | 게시글 작성·조회·수정·삭제와 작성자 조회. `adapter.out.client`는 인증·미디어 HTTP 호출을, `adapter.out.persistence`는 게시글 저장·조회 SQL을 담당한다. |
| `comment` | 댓글·답글 조회와 변경. `application`에서 내용과 소유권을 검사하고, `CommentStorePort`를 구현한 `CommentJdbcAdapter`가 DB에 접근한다. |
| `reaction` | 좋아요 접수와 배치 반영. `adapter.out.messaging`이 Kafka로 발행하고, `adapter.in.messaging`의 소비자가 배치 처리 유스케이스를 호출한다. `adapter.messaging`에는 메시지 형식과 Kafka 설정이 있다. |
| 각 기능의 `adapter.in.web` | 컨트롤러가 HTTP 경로와 파라미터를 바인딩하고 웹 어댑터가 유스케이스 호출과 응답 변환을 맡는다. 요청·응답 전용 타입은 해당 기능의 DTO 패키지에 둔다. |
| 각 기능의 `application` | `createpost`, `getcomments`처럼 작업별로 입력 포트와 구현 서비스를 묶는다. `model`은 작업 결과와 처리 데이터를, `port.out`은 저장·외부 조회·발행에 필요한 인터페이스를 담는다. |
| `global.web` · `shared.exception` | 웹 인증 인터셉터, 공통 응답 및 예외 처리와 기능 간에 공유하는 비즈니스 예외·오류 코드를 담는다. |

좋아요에서는 Kafka 소비자도 **입력 어댑터**다. HTTP 요청을 받은 서비스는 발행 포트를 호출하고, 별도로 실행되는 `ReactionBatchConsumer`가 `ApplyReactionBatchUseCase`를 호출한다. 소비자는 기본 토픽 `kgb-board.reactions.v1`에서 최대 200건씩 읽고 요청 기록과 최종 상태를 저장한 뒤 오프셋을 커밋한다. 네트워크 오류나 503 후에는 같은 키로 재시도하고 새로운 동작에는 새 키를 쓴다. 좋아요 키를 생략하면 서버가 생성한다. 재처리 기간에는 요청 기록을 유지하고 같은 키의 순서를 보장하려면 기존 토픽의 파티션 수를 유지한다.

## 로컬 실행

**1. 인프라를 준비한다.** JDK 17과 MySQL 8, Kafka, Redis를 준비한다. 이 워크스페이스에서는 `t3small/deploy`에서 아래 명령으로 공용 개발 인프라를 시작할 수 있다. Compose의 환경 파일을 먼저 준비하고 Kafka가 호스트에 알릴 주소를 지정한다.

```powershell
$env:KAFKA_EXTERNAL_HOST = 'localhost'
docker compose up -d mysql kafka kafka-init redis
```

새 MySQL 볼륨에서는 인프라의 `mysql/init/01_write.sql`이 테이블을, `03_seed.sql`이 예제 게시판과 카테고리를 만든다. 기존 DB는 [마이그레이션 SQL](db/migrations)과 현재 스키마를 비교해 미적용 변경만 번호 순으로 적용한다. 애플리케이션은 시작 시 스키마를 검증한다. 공용 Compose에는 MongoDB가 없으므로 전체 Actuator 상태까지 확인하려면 별도 MongoDB 주소를 준비한다.

**2. 서비스 루트에 `.env`를 만든다.** 다음은 호스트에서 실행하는 예다. 두 비밀번호는 사용 중인 인프라의 값으로 바꾼다.

```properties
DB_HOST=localhost
MYSQL_PORT=3306
MYSQL_DATABASE=svc_community
MYSQL_USER=vet_command
MYSQL_PASSWORD=<MySQL 서비스 계정 비밀번호>
KAFKA_BOOTSTRAP_SERVERS=localhost:9092
REDIS_PORT=6379
REDIS_PASSWORD=<Redis 비밀번호>
MONGODB_URI=mongodb://localhost:27017/board
eureka.client.enabled=false
```

Eureka와 함께 실행할 때는 비활성화 줄을 지우고 `EUREKA_URL`에 레지스트리 주소를 지정한다. 인증 요청을 테스트하려면 `BOARD_IDENTITY_BASE_URL`에 `GET /api/members/me`를 제공하는 인증 서비스의 기본 주소를, 첨부 검사를 사용하려면 `BOARD_MEDIA_BASE_URL`에 미디어 서비스 기본 주소를 지정한다.

**3. 서비스를 시작하고 조회한다.** 서비스 루트에서 Windows는 `.\gradlew.bat bootRun`, macOS/Linux는 `./gradlew bootRun`을 실행한다. 기본 HTTP 포트는 8080이다. 다른 터미널에서 아래 명령으로 웹 요청부터 MySQL 조회까지 확인한다.

```powershell
Invoke-RestMethod http://localhost:8080/api/boards | ConvertTo-Json -Depth 5
```

기본 시드가 있다면 응답의 `data` 배열에 다음 게시판이 포함된다.

```json
{"data":[{"boardId":"bd000000-0000-4000-8000-000000000001","name":"자유"}]}
```

## 예시로 게시글 작성하기

기본 시드가 적용된 DB와 유효한 회원 토큰을 사용한다. PowerShell에서 `$env:BOARD_TOKEN`을 회원 토큰으로 설정한 뒤 실행한다.

```powershell
$headers = @{
    Authorization = "Bearer $env:BOARD_TOKEN"
    'Idempotency-Key' = [guid]::NewGuid().ToString()
}
$body = @{
    boardId = 'bd000000-0000-4000-8000-000000000001'
    categoryId = 'ct000000-0000-4000-8000-000000000001'
    title = '첫 산책'
    content = '오늘 강아지와 산책했어요.'
    mediaIds = @()
} | ConvertTo-Json

Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/posts -Headers $headers -ContentType 'application/json; charset=utf-8' -Body $body
```

재시도할 때는 마지막 줄만 다시 실행해 같은 키를 보낸다. 생성 응답의 조회 수 초깃값은 1이다. 테스트는 `.\gradlew.bat test`로 실행한다. MySQL 통합 테스트에는 별도 테스트 스키마 접속값(`BOARD_TEST_MYSQL_URL`, `BOARD_TEST_MYSQL_USER`, `BOARD_TEST_MYSQL_PASSWORD`)을, Kafka 테스트에는 `KAFKA_BOOTSTRAP_SERVERS`로 테스트 브로커를 지정한다.
