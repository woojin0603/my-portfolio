# 개인 포트폴리오

이름과 한 줄 소개를 중심으로 경력, 대표 프로젝트, 자격증, 학력을 보여주는 개인 웹사이트입니다. 웹과 PDF는 같은 설정을 읽습니다.

## 실행

JDK 21과 Maven 3.9 이상이 필요합니다. 이 파일이 있는 디렉터리에서 실행하세요.

```powershell
mvn spring-boot:run
```

브라우저에서 http://localhost:8080 으로 접속합니다. 상단의 **PDF 다운로드**를 누르면 서버가 만든 A4 PDF가 저장됩니다.

## 관리자 화면에서 내용 바꾸기

`Start-PortfolioAdmin.ps1`을 처음 실행할 때 관리에 사용할 아이디와 12자 이상의 비밀번호를 입력합니다. 비밀번호는 입력 화면에 표시되지 않습니다.

```powershell
powershell -ExecutionPolicy RemoteSigned -File .\Start-PortfolioAdmin.ps1
```

http://127.0.0.1:8081/admin 에서 로그인합니다. 프로필과 각 항목을 편집하고 **변경사항 저장**을 누르면 같은 서버의 공개 화면과 PDF에 반영됩니다. 실행 창을 닫으면 관리자 서버도 종료됩니다.

다음 실행부터는 스크립트가 `data/admin.properties`에 저장된 아이디와 비밀번호 해시를 사용합니다. 관리 화면에는 처음 설정한 계정으로 로그인하세요. 포트폴리오 내용은 `data/portfolio.json`에 별도로 저장됩니다. 초기 설정 파일은 첫 저장 전까지 사용됩니다.

기존 폴더에서 업데이트할 때는 JAR와 스크립트를 교체하고 `data` 폴더를 보관하세요. 이전 버전은 관리자 계정을 저장하지 않았으므로, 업데이트 직후 처음 한 번 설정해야 합니다.

호스팅에서는 `PORTFOLIO_ADMIN_USERNAME`, `PORTFOLIO_ADMIN_PASSWORD`를 호스팅 서비스의 비밀 환경 변수로 설정할 수 있습니다. 두 변수가 함께 설정되면 계정 파일보다 우선합니다. 파일을 사용하는 경우 `PORTFOLIO_ADMIN_FILE`로 계정 파일의 경로를, `PORTFOLIO_DATA_FILE`로 포트폴리오 JSON의 경로를 지정할 수 있습니다. 두 파일은 영속 볼륨에 보관하세요. 배포 환경의 관리자 로그인에는 HTTPS를 사용하세요.

## 초기 데이터 바꾸기

`src/main/resources/application.yml`의 `portfolio` 항목에는 첫 실행에 표시되는 예시 데이터가 들어 있습니다.

- `name`, `introduction`에 이름과 소개 문장을 입력합니다.
- `github-username`에는 GitHub 사용자명, 각 프로젝트의 `repository`에는 `소유자/저장소`를 입력합니다. 프로젝트 카드 전체가 해당 저장소로 연결되며, 저장소 첫 화면의 README에서 상세 설명을 확인할 수 있습니다.
- 프로필 사진을 사용하려면 `src/main/resources/static/images/`에 파일을 넣고 `photo`에 `/images/profile.jpg` 같은 경로를 입력합니다.
- 공개 가능한 이메일을 `email`에 입력합니다. 사진, 이메일, GitHub 정보는 비워 둘 수 있습니다.
- 자격증은 이름, 발급 기관, 취득 연월을 사용합니다. 소속이나 학교명도 비워 둘 수 있습니다.

## 구조

- Spring Boot / Thymeleaf가 HTML을 렌더링합니다.
- `Portfolio.java`의 Java record가 설정에서 데이터를 읽습니다.
- `PortfolioController.java`가 웹 화면과 PDF 다운로드를 제공합니다.
- `PortfolioPdf.java`가 PDFBox와 한글 글꼴을 사용해 PDF를 만듭니다.
- `portfolio.css`가 화면 너비에 맞춰 프로필과 프로젝트 카드를 배치합니다.

## 패키징

```powershell
mvn clean package
java -jar target/portfolio-0.1.0.jar
```

외부에 공유하려면 JAR를 Java 21을 실행할 수 있는 호스팅 환경에 배포하고 공개 URL을 사용하세요.

