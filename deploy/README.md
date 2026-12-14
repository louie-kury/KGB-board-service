# board-service 배포 가이드

게시판을 다룹니다.

공통 절차는 [서비스별 배포 가이드](https://github.com/louie-kury/louie-kury-document/blob/dev/docs/deploy/서비스별-배포-가이드.md)에 있습니다.

## 이 서비스

| 항목 | 값 |
| --- | --- |
| 저장소 | `KGB-board-service` |
| Compose 서비스 이름 | `board-service` |
| 컨테이너 이름 | `board-service` |
| 이미지 | `DOCKER_USERNAME/board` 또는 변수 `IMAGE_REPOSITORY` |
| 포트 | 호스트 포트 없음 |
| 개발 배포 | `dev` 브랜치 push, Environment `dev` |
| 운영 배포 | `main` 브랜치 push, Environment `prod` |

## 설정을 바꾸는 방법

`deploy/service.yml` 에 컨테이너로 넣을 키를 적습니다. 값 자리는 `${변수이름}` 입니다. 배포할 때 GitHub Actions Environment `dev` 또는 `prod` 의 같은 이름 변수나 secret 이 그 자리에 들어갑니다. 비밀번호는 secret 으로 둡니다.

로컬에서 Compose로 실행할 때는 저장소 루트에 `.env`를 만들고 `DEPLOY_IMAGE`, `DATA_SERVER_HOST`, `REMOTE_DB_USER`, `REMOTE_DB_PASSWORD`를 설정합니다.

```bash
docker compose --env-file .env -f deploy/service.yml up
```

`.env` 는 커밋하지 않습니다. yml 에 `:-기본값` 이 있는 키는 `.env` 와 Actions 변수가 모두 없으면 그 기본값을 씁니다. `:?` 인 키는 값이 없으면 배포가 멈춥니다.

Board 컨테이너는 `deploy/service.yml`에 지정된 `docker` Spring 프로필로 실행합니다. DB 접속에는 GitHub Environment의 `DATA_SERVER_HOST`, `MYSQL_PORT`, `REMOTE_DB_USER`, `REMOTE_DB_PASSWORD`를 사용합니다.

배포는 이 저장소의 `deploy/service.yml` 만 사용하고, 네트워크 `louiekury-network` 에 붙습니다. 프로젝트 이름은 `deploy-service` 입니다. 바꾸려면 변수 `COMPOSE_PROJECT_NAME`, `DOCKER_NETWORK` 를 둡니다.

## 작성자 프로필

1. 게시글 서비스와 댓글 서비스 업데이트 전에 MySQL에서 [회원 프로필 열 추가](member-profile.sql)를 실행합니다. `svc_community.member_nickname`에 사진 ID, 발생 시각과 탈퇴 표시를 추가합니다. 기존 닉네임은 유지되며 다시 실행할 수 있습니다.
2. 게시글 서비스를 먼저 업데이트합니다. `board-member-profile-v1` 그룹이 `member.profile.v1`에 남아 있는 이벤트를 처음부터 읽습니다. 이전 그룹이 닉네임만 반영한 이벤트의 처리 기록은 한 번만 갱신합니다.
3. 이벤트 반영 후 게시글 목록과 상세의 `author.nickname`, `author.profileMedia.mediaId`, `author.profileImageUrl`을 확인하고 댓글 서비스를 업데이트합니다. `profileImageUrl`은 웹에서 사용하는 `/api/media/{mediaId}` 경로입니다. 사진이 없으면 두 사진 필드가 null입니다.

회원 서비스는 `member.profile.v1`을 `cleanup.policy=compact`로 설정하므로 회원별 최신 이벤트가 남아 있으면 기존 글과 댓글에도 사진이 반영됩니다. 사진을 등록했는데도 동기화 후 사진이 보이지 않으면 해당 회원의 최신 이벤트에 `payload.profileMediaId`가 있는지 확인합니다. 이벤트가 누락됐다면 회원 서비스에서 최신 공개 프로필을 다시 발행해 보충합니다. 탈퇴 이벤트는 프로필을 지우며 이후 같은 UUID의 이벤트로 복원하지 않습니다.

## 게시글 좋아요

Board는 현재 좋아요가 101개 이상인 게시글의 등록·취소 요청을 `community.post.like.v1` 토픽으로 보냅니다. 기존 Kafka 클러스터에는 배포 전에 다음 명령으로 토픽을 준비합니다.

```bash
kafka-topics.sh --bootstrap-server "$KAFKA_BOOTSTRAP_SERVERS" --create --if-not-exists \
  --topic community.post.like.v1 --partitions 3 --replication-factor 1 --config cleanup.policy=delete
```

## 게시글 좋아요 확정 이벤트 (#49)

기존 요청 토픽 `community.post.like.v1`은 그대로 사용합니다. 좋아요가 새로 저장될 때 Board는 같은 트랜잭션에서 `outbox`에 `board.post-like.confirmed`를 기록합니다. Kafka 키와 `aggregateUuid`는 게시글 UUID입니다. `payload.actorUuid`는 좋아요를 누른 계정이고 `payload.authorUuid`는 게시글 작성자입니다.

1. 게시글 좋아요는 `board.post-like.v1`으로 발행합니다. 원본 토픽과 DLT의 파티션 수, 보관 기간, 생성 권한을 확인합니다. 아래 명령에는 대상 클러스터에 맞게 변수와 인증 설정을 준비합니다.

```bash
for topic in board.post-like.v1 board.post-like.v1.dlt; do
  kafka-topics.sh --bootstrap-server "${KAFKA_BOOTSTRAP_SERVERS:?}" --create --if-not-exists \
    --topic "$topic" --partitions "${PARTITIONS:?}" --replication-factor "${REPLICAS:?}" \
    --config cleanup.policy=delete --config retention.ms="${RETENTION_MS:?}"
  kafka-topics.sh --bootstrap-server "$KAFKA_BOOTSTRAP_SERVERS" --describe --topic "$topic"
done
```

2. 두 토픽의 실제 파티션 수가 같은지 확인합니다. Board 계정으로 원본 쓰기, 알림 계정으로 원본과 소비자 그룹 읽기 및 DLT 쓰기를 확인합니다. DLT 전송과 재처리는 알림팀이 담당합니다.
3. 개발·운영 배포와 직접 실행 모두 기본으로 매초(`* * * * * *`) 미발행 이벤트를 조회합니다. **첫 실행 시 기존 누적분도 모두 발행합니다.** 배포 전에 아래 쿼리로 누적분을 확인합니다. 알림 서비스가 수신하려면 `NOTIFICATION_KAFKA_ENABLED`와 `NOTIFICATION_KAFKA_POST_LIKE_ENABLED`가 모두 `true`여야 합니다.
   GitHub Environment 또는 Compose의 `BOARD_POST_LIKE_CONFIRMED_CRON`을 `-`로 지정하고 재배포하면 발행만 중지됩니다. 중지 중에도 outbox 기록은 계속됩니다. 값을 비우거나 삭제하고 재배포하면 매초 발행을 재개합니다.
4. 실패한 행은 다음 실행에서 같은 키와 본문으로 재시도합니다. 전송 후 DB 반영 전에 중단되면 중복 수신할 수 있습니다. 가장 오래된 미발행 행이 계속 실패하면 후속 발행도 지연되므로 발행 오류와 미발행 건수를 확인합니다.

### 2026-12-13 격리 검증

- Board 전체 테스트 28건 통과. 별도로 MySQL 8.4와 Embedded Kafka에서 `PostLikeIntegrationTest` 8건 통과.
- 외부 네트워크를 차단한 Kafka 3.9.1에서 원본과 DLT를 각각 3파티션으로 생성했습니다. 임시 Board 계정으로 원본에 쓴 `qa-event`를 임시 알림 계정으로 읽고 DLT에 쓴 뒤 동일한 본문을 확인했습니다. 실제 알림 애플리케이션과 운영 ACL은 별도 검증이 필요합니다.
- MockMvc 요청부터 Kafka 수신까지 99·100개 즉시 경로와 101개 배치 경로의 키와 본문을 확인했습니다. 중복·취소·롤백, 재등록 시 새 ID, 전송 실패 후 재시도, 100개 경계 동시 요청도 검증했습니다.

### 발행 전 누적분 확인

공유 DB에서 게시글 좋아요만 집계합니다. 가장 오래된 발생 시각은 UTC 기준입니다.

```sql
SELECT COUNT(*) AS pending_count, MIN(occurred_at) AS oldest_utc
FROM outbox
WHERE event_type = 'board.post-like.confirmed' AND published_at IS NULL;
```

현재 발행기는 시각 제한 없이 미발행 건을 모두 보냅니다. 일부만 알리기로 했다면 소비자가 합의한 시각 이전 이벤트를 제외할 수 있는지 먼저 확인합니다.

## 게시글 사진 수정과 삭제

기본값은 사진 교체 비활성입니다. 기존 사진 순서를 유지한 추가는 단건 POST로 처리합니다. 일부만 연결되면 새로고침 후 누락된 사진을 다시 추가하세요. 교체·삭제·순서 변경 요청은 저장 전에 502로 거절하고 기존 글 삭제는 해제 작업을 생성하지 않습니다. 비활성 기간에 삭제된 글은 자동 소급 처리되지 않습니다. 아래 준비를 마친 환경에서 GitHub Environment 변수 `MEDIA_REPLACEMENT_ENABLED`를 `true`로 바꾸고 재배포합니다.

활성화 전에 Board DB에 [첨부 해제 작업 테이블](post-attachment-cleanup.sql)을 생성합니다. Media는 내부 토큰으로 `PUT /api/internal/posts/{postUuid}/attachments`를 받아야 합니다. 본문은 `uploaderId`와 순서가 있는 `mediaIds`입니다. Media와 기존 `post-attachments:link` 권한 사용을 확인한 후 배포합니다. Media는 전체 목록을 검증한 뒤 연결을 교체하고, 삭제된 글에는 빈 목록의 반복 요청을 허용하며 뒤늦은 사진 추가를 막아야 합니다.

게시글 PATCH에서 `mediaIds`를 생략하면 사진을 유지하고, 빈 배열은 전체 연결 해제입니다. 사진만 바꿀 수 있으며 중복 없이 최대 5개를 전달합니다. 글 저장 후 Media 호출이 실패하면 Board는 502를 반환합니다. 화면은 사진 목록을 다시 조회해 반영 여부를 확인할 수 있습니다.

게시글 DELETE는 소프트 삭제와 해제 작업을 함께 커밋합니다. 작업자는 빈 목록을 보내고 성공한 작업을 지웁니다. 실패하면 1분 후부터 다시 시도합니다.

## 배포 확인

Actions 에서 개발 PC 배포 또는 운영 EC2 배포가 성공했는지 확인합니다. 실패 로그에는 비어 있는 키 이름만 나오고 값은 나오지 않습니다.
