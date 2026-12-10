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

## 게시글 좋아요

Board는 현재 좋아요가 101개 이상인 게시글의 등록·취소 요청을 `community.post.like.v1` 토픽으로 보냅니다. 기존 Kafka 클러스터에는 배포 전에 다음 명령으로 토픽을 준비합니다.

```bash
kafka-topics.sh --bootstrap-server "$KAFKA_BOOTSTRAP_SERVERS" --create --if-not-exists \
  --topic community.post.like.v1 --partitions 3 --replication-factor 1 --config cleanup.policy=delete
```

## 배포 확인

Actions 에서 개발 PC 배포 또는 운영 EC2 배포가 성공했는지 확인합니다. 실패 로그에는 비어 있는 키 이름만 나오고 값은 나오지 않습니다.
