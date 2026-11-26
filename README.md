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
| `post` | 게시글 작성·조회·수정·삭제와 작성자 조회. `adapter.out.client`는 인증·미디어 HTTP 호출을, `adapter.out.persistence`는 게시글 저장과 목록·상세 조회를 담당한다. |
| `comment` | 댓글·답글 조회와 변경. `application`에서 내용과 소유권을 검사하고, `CommentStorePort`를 구현한 `CommentPersistenceAdapter`가 댓글과 알림 아웃박스를 저장한다. |
| `reaction` | 좋아요 접수와 배치 반영. `adapter.out.messaging`이 Kafka로 발행하고, `adapter.in.messaging`의 소비자가 배치 처리 유스케이스를 호출한다. `adapter.messaging`에는 메시지 형식과 Kafka 설정이 있다. |
| 각 기능의 `adapter.in.web` | 컨트롤러가 HTTP 경로와 파라미터를 바인딩하고 웹 어댑터가 유스케이스 호출과 응답 변환을 맡는다. 요청·응답 전용 타입은 해당 기능의 DTO 패키지에 둔다. |
| 각 기능의 `application` | `createpost`, `getcomments`처럼 작업별로 입력 포트와 구현 서비스를 묶는다. `model`은 작업 결과와 처리 데이터를, `port.out`은 저장·외부 조회·발행에 필요한 인터페이스를 담는다. |
| `global.web` · `shared.exception` | 웹 인증 인터셉터, 공통 응답 및 예외 처리와 기능 간에 공유하는 비즈니스 예외·오류 코드를 담는다. |

좋아요에서는 Kafka 소비자도 **입력 어댑터**다. HTTP 요청을 받은 서비스는 발행 포트를 호출하고, 별도로 실행되는 `ReactionBatchConsumer`가 `ApplyReactionBatchUseCase`를 호출한다. 소비자는 기본 토픽 `kgb-board.reactions.v1`에서 최대 200건씩 읽고 요청 기록과 최종 상태를 저장한 뒤 오프셋을 커밋한다. 네트워크 오류나 503 후에는 같은 키로 재시도하고 새로운 동작에는 새 키를 쓴다. 좋아요 키를 생략하면 서버가 생성한다. 재처리 기간에는 요청 기록을 유지하고 같은 키의 순서를 보장하려면 기존 토픽의 파티션 수를 유지한다.

### JPA·Querydsl과 직접 SQL의 사용 기준

게시글과 댓글의 단건 변경은 JPA 엔티티에서 처리한다. 게시글 수정·삭제와 댓글 변경은 같은 게시글 행에 쓰기 잠금을 걸어 동시 삭제와 충돌하지 않도록 한다. 댓글 생성 시 작성 시점의 본문 해시와 작성자 프로필을 저장하고, 알림이 필요하면 같은 트랜잭션에서 아웃박스에 기록한다.

게시글 목록·상세 및 생성 재시도 확인은 Querydsl을 사용한다. 목록은 게시판·카테고리를 조인하고 좋아요 수, 삭제되지 않은 댓글 수, 요청 회원의 좋아요 여부를 함께 조회한다. 같은 시각에 작성된 글은 내부 ID로 정렬 순서를 결정한다. 조회 수는 작성 시 1이고 상세 GET마다 1 증가한다. 목록 조회와 수정 응답은 현재 값을 반환한다.

해석할 수 없는 좋아요 메시지와 키가 일치하지 않는 메시지는 원본 토픽 이름에 `.DLT`를 붙인 토픽으로 보낸다. 격리 발행이 확인되면 정상 메시지를 계속 처리한다. DB 또는 격리 토픽 장애로 배치를 재시도하면 격리 메시지가 중복될 수 있으며 원본 토픽·파티션·오프셋 헤더로 식별할 수 있다.

기존 DB는 구버전 인스턴스를 중지한 뒤 `005_post_creation_and_views.sql`, `006_post_view_counter.sql` 순서로 실행한다. 구버전의 상세 GET도 조회 수를 변경하므로 전환 중에는 함께 중지한다. MySQL 클라이언트의 기본 오류 중단 모드로 두 스크립트가 모두 성공한 뒤 새 버전을 시작한다.

005는 누락된 스냅샷 컬럼을 만들고 아직 스냅샷이 없는 행만 채운다. 006은 스냅샷 누락 건수가 0인지 확인하고 독립된 조회 수 테이블을 만든다. 이전 버전의 `post.view_count`가 있으면 누적값을 복사한다. 어느 단계에서 중단돼도 005부터 다시 실행할 수 있다. 재실행은 이미 저장한 스냅샷과 새 테이블의 집계값을 보존한다. 이전 컬럼은 구버전 데이터 확인용으로 남긴다.

기존 글의 최초 요청 비교 기준은 전환 시점의 제목·본문·카테고리명이다. 조회 이력이 없는 글의 조회 수는 1이고 첫 상세 GET에서 카운터 행을 생성한다. HEAD는 글의 공개 여부와 HTTP 상태를 확인하며 조회 수를 변경하지 않는다.

| 직접 SQL을 유지한 작업 | 보존하는 동작 |
| --- | --- |
| 게시글 생성 | 작성자와 요청 키로 결정한 UUID를 고유 키로 사용한다. MySQL의 `INSERT … SELECT … ON DUPLICATE KEY UPDATE`가 게시판·카테고리 확인과 삽입을 한 문장으로 처리한다. 동시에 같은 키가 들어오면 기존 행을 덮어쓰지 않고 저장된 본문과 요청을 비교한다. |
| 댓글·답글 트리 조회 | 재귀 CTE가 살아 있는 댓글에서 부모 방향으로 올라가 표시할 조상을 구한다. 같은 집합을 단건 조회, 개수 계산, 페이지 조회에 사용하므로 삭제된 부모 아래에 답글이 있어도 목록과 전체 건수가 일치한다. Querydsl JPA의 JPQL에는 재귀 CTE가 없다. |
| 좋아요 요청 기록·배치 반영 | MySQL 고유 키로 재전송을 판별하고, 대상 잠금을 유지하면서 등록·취소를 JDBC 배치로 적용한다. 요청 기록과 최종 상태가 함께 커밋되어야 Kafka 재처리 시 중복 반영을 피할 수 있다. |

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
