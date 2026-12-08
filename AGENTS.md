# Board 서비스 Java 작성 기준

- 게시판 코드는 `com.louiekury.board.board`, 게시글 코드는 `com.louiekury.board.post`에 둔다. 각 모듈에서 웹 요청·응답은 VO로 표현하고, VO 매퍼에서 유스케이스 DTO로 변환한다.
- VO, DTO, 도메인, 엔티티, 포트의 필드·파라미터·지역 변수·람다 변수는 클래스명의 첫 글자만 소문자로 바꾼 전체 이름을 사용한다. 예를 들어 `PostDomain postDomain`, `CreatePostRequestDto createPostRequestDto`, `CreatePostRequestVo createPostRequestVo`로 작성한다.
- 같은 타입의 값을 구분할 때는 역할을 앞에 붙인다. 컬렉션과 페이지는 `postResponseDtoList`, `postResponseDtoPage`처럼 요소 타입과 컨테이너를 함께 표시한다.
- Java 소스와 테스트에서 `var`를 금지한다. 타입을 선언할 때는 제네릭 인자까지 명시한다. VO와 DTO를 포함한 데이터 타입은 일반 `class`로 선언하고 `record`를 사용하지 않는다.
- 게시판·게시글 코드와 통합 테스트의 DB 접근은 Spring Data JPA, `EntityManager`, JPQL을 사용한다. 직접 JDBC, `JdbcClient`, `JdbcTemplate` 사용을 금지한다.
