# 개인 포트폴리오

`application.yml`에 작성한 프로필과 프로젝트 정보를 보여주는 Spring Boot 포트폴리오 웹사이트입니다.
웹 화면과 PDF 다운로드가 동일한 설정을 사용합니다.

## 실행

JDK 17 이상과 Maven이 필요합니다.

처음 실행할 때 `src/main/resources/application.example.yml`을 같은 폴더에
`application.yml`로 복사하고 실제 포트폴리오 정보를 채우세요.
`application.yml`은 Git에서 제외되므로 새 체크아웃과 배포 환경마다 설정을 준비해야 합니다.

```powershell
mvn spring-boot:run
```

기본 주소는 http://localhost:8080 입니다. 다른 포트를 사용하려면 다음과 같이 실행합니다.

```powershell
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8082"
```

## 포트폴리오 내용 수정

두 가지 방법으로 수정할 수 있습니다.

1. 화면 왼쪽의 **수정하기**를 누르고 비밀번호를 입력하면 별도 편집 페이지가 열립니다.
2. [application.yml](src/main/resources/application.yml)의 `portfolio` 항목을 직접 수정합니다.

화면에서 저장한 내용은 `data/portfolio.json`에 보관되며 `application.yml`보다 우선합니다.
프로젝트나 자격증을 추가·삭제하면 메인 화면의 개수가 자동으로 갱신됩니다.
프로필 이미지와 프로젝트 개요 파일은 저장할 때 `data/uploads/`에 업로드됩니다.
파일당 최대 크기는 10MB이며, 업로드한 파일은 공개 포트폴리오에 표시할 용도로 사용됩니다.
README는 `.md` 또는 `.txt` 파일로 업로드하면 상세 페이지에서 텍스트로 표시됩니다.

편집 비밀번호는 `application.yml`의 다음 값을 반드시 변경하세요.

```yaml
portfolio-edit:
  password: ${PORTFOLIO_EDIT_PASSWORD:충분히-긴-개인-비밀번호}
```

공개 서버에서는 소스에 비밀번호를 커밋하지 말고 환경별 설정이나 비밀 환경 변수를 사용하는 것이 안전합니다.

- `name`: 이름
- `introduction`: 자기소개
- `photo`: 프로필 사진 경로
- `email`: 공개 이메일
- `github-username`: GitHub 사용자명
- `skills-summary`: 기술 스택
- `projects`: 프로젝트명, 설명, GitHub 저장소와 사용 기술
- `certificates`: 자격증
- `careers`: 경력
- `education`: 학력
- `activities`: 대외활동 목록. 각 항목은 `title`, `organization`, `period`, `description`을 사용합니다. 화면에서 저장한 JSON이 있다면 그 파일의 `activities`를 수정합니다.

프로필 사진은 `src/main/resources/static/images/`에 넣고 `photo`에
`/images/profile.jpg` 형식으로 작성합니다.

프로젝트의 `repository`에는 `https://github.com/owner/repository` 형식의 저장소 URL을 입력합니다.
공개 서비스 주소가 있으면 편집 화면의 **배포 URL** 또는 YAML의 `deployment-url`에 입력합니다.

기술 아이콘은 [Devicon](https://github.com/devicons/devicon)과 [Spring 공식 프로젝트 목록](https://spring.io/projects)에서 가져왔습니다. Spring Data JPA는 공식 페이지에 표시되는 Spring Data 아이콘을 사용합니다. 개별 로고가 연결되지 않은 기술에는 공통 아이콘을 표시합니다.
팀 프로젝트는 편집 화면의 체크박스를 선택하거나 YAML에 `team-project: true`를 설정합니다.

## 주요 구조

- `Portfolio.java`: 포트폴리오 설정 모델
- `PortfolioController.java`: 웹 화면과 PDF 다운로드
- `PortfolioPdf.java`: PDF 생성
- `portfolio.html`: 공개 화면
- `portfolio.css`: 화면 디자인
- `application.yml`: 포트폴리오 데이터

## 패키징

```powershell
mvn clean package
java -jar target/portfolio-0.1.0.jar
```
