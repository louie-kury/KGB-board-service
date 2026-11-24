# KGB-board

## 로컬 게시글 작성 실행

Java 17과 MySQL 8을 사용한다. 새 DB에는 인프라 저장소의 `db/init/01_write.sql`로 커뮤니티 테이블을 생성하고 `db/init/03_seed.sql`의 게시판과 카테고리 시드를 적용한다. 기존 DB에는 원본 초기화 SQL이나 시드를 다시 실행하지 않는다.

Compose의 기존 post 테이블과 uuid 고유 키를 사용한다. 작성자와 Idempotency-Key에서 같은 게시글 UUID를 계산하여 동시 재시도가 새 글을 만들지 않도록 한다.

프로젝트 루트의 `.env`에 DB 접속값을 적으면 기본 프로필이 자동으로 읽는다. EC2에서는 같은 키를 환경변수로 주입할 수 있다.

| 변수 | 값 |
| --- | --- |
| `DB_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE` | DB 호스트, 포트, 스키마 이름 |
| `MYSQL_USER`, `MYSQL_PASSWORD` | 커뮤니티 테이블에 읽기·쓰기 권한을 가진 서비스 계정 |
| `BOARD_IDENTITY_BASE_URL` | Bearer 토큰으로 `GET /api/members/me`를 호출할 인증 서비스의 신뢰된 기본 주소 |
| `BOARD_MEDIA_BASE_URL` | 첨부 정책과 상태 조회에 사용할 미디어 서비스의 신뢰된 기본 주소 |

프로젝트 디렉터리에서 `.\gradlew.bat bootRun`을 실행한다. `POST /api/posts`에는 Bearer 인증과 `Idempotency-Key`가 필요하다. 같은 회원이 같은 키·본문으로 재시도하면 같은 게시글 ID와 저장 시각을 반환한다. 닉네임·프로필·카테고리 이름은 재시도 시점의 값이다. 생성 응답의 `viewCount` 초기값은 API 예시의 1이며 이후 조회 집계는 별도 기능이다.

첨부 없는 글은 작성할 수 있다. 첨부가 있는 요청에서는 정책 상한과 파일 상태를 검사한다. 미디어 서비스에 소유권 확인과 원자적 연결을 위한 계약이 확정될 때까지 준비된 파일도 503으로 응답하며 글을 저장하지 않는다.

## 좋아요 요청과 Kafka 소비

게시글과 댓글의 좋아요 PUT/DELETE는 인증과 대상 검사를 거쳐 Kafka 저장 확인 후 202와 requestId, requestedLiked를 반환한다. 요청마다 Idempotency-Key(공백 없는 출력 가능 ASCII 최대 128자)를 지정하고 네트워크 오류나 503 뒤에는 같은 키로 재시도한다. 새로운 동작은 새 키를 사용한다. 키가 없으면 서버가 생성한다. 합계와 likedByMe는 배치 커밋 후 조회 API에서 확인한다.

기존 DB에는 배포 전에 db/migrations/004_reaction_request.sql을 적용한다. 소비자는 kgb-board.reactions.v1 토픽에서 한 번에 최대 200건을 읽는다. 요청 기록과 최종 상태를 함께 커밋한 뒤 그룹 오프셋을 커밋한다. 재처리 가능한 기간에는 요청 기록을 유지해야 한다. 동일 키의 순서를 유지하려면 기존 토픽의 파티션 수를 변경하지 않는다. 처리 실패가 지속되면 해당 소비자의 지연이 늘어나므로 소비자 그룹 지연과 오류 로그를 확인한다.

통합 테스트에는 별도 MySQL 스키마(BOARD_TEST_MYSQL_URL, BOARD_TEST_MYSQL_USER, BOARD_TEST_MYSQL_PASSWORD)와 테스트 브로커(KAFKA_BOOTSTRAP_SERVERS)를 사용한다. Kafka 테스트는 실행별 토픽과 그룹을 생성한다.
