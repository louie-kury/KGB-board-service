# KGB-board

## 로컬 게시글 작성 실행

Java 17과 MySQL 8을 사용한다. 새 DB에는 인프라 저장소의 `db/init/01_write.sql`로 커뮤니티 테이블을 생성하고 `db/init/03_seed.sql`의 게시판과 카테고리 시드를 적용한다. 기존 DB에는 원본 초기화 SQL이나 시드를 다시 실행하지 않는다.

새 DB와 기존 DB 모두에서 DB 마이그레이션 권한이 있는 계정으로 `svc_community`를 선택하고, 이 저장소의 `src/main/resources/db/post-create-request.sql`을 한 번 적용한다. 이 테이블의 고유 키와 게시글 삽입은 같은 트랜잭션에서 처리한다.

프로젝트 루트의 `.env`에 DB 접속값을 적으면 기본 프로필이 자동으로 읽는다. EC2에서는 같은 키를 환경변수로 주입할 수 있다.

| 변수 | 값 |
| --- | --- |
| `DB_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE` | DB 호스트, 포트, 스키마 이름 |
| `MYSQL_USER`, `MYSQL_PASSWORD` | 커뮤니티 테이블에 읽기·쓰기 권한을 가진 서비스 계정 |
| `BOARD_IDENTITY_BASE_URL` | Bearer 토큰으로 `GET /api/members/me`를 호출할 인증 서비스의 신뢰된 기본 주소 |
| `BOARD_MEDIA_BASE_URL` | 첨부 정책과 상태 조회에 사용할 미디어 서비스의 신뢰된 기본 주소 |

프로젝트 디렉터리에서 `.\gradlew.bat bootRun`을 실행한다. `POST /api/posts`에는 Bearer 인증과 `Idempotency-Key`가 필요하다. 같은 회원이 같은 키·본문으로 재시도하면 최초 작성 응답을 반환한다. 생성 응답의 `viewCount` 초기값은 API 예시의 1이며 이후 조회 집계는 별도 기능이다.

첨부 없는 글은 작성할 수 있다. 첨부가 있는 요청에서는 정책 상한과 파일 상태를 검사한다. 미디어 서비스에 소유권 확인과 원자적 연결을 위한 계약이 확정될 때까지 준비된 파일도 503으로 응답하며 글을 저장하지 않는다.
