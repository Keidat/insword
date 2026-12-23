# GitHub 배포

1. 압축을 풀고 README.md, build.gradle, src, pack, **.github** 등이 저장소 최상위에 오도록 Git으로 커밋합니다. 숨김 폴더가 누락되면 자동 빌드가 실행되지 않습니다. 서버 폴더, 비밀 키, 생성된 build와 dist는 올리지 않습니다.
2. 일반 push와 PR에서 Actions가 Java 21로 빌드하고 전투 테스트 및 리소스팩 검사를 실행합니다. Actions의 Saint 아티팩트를 내려받아 압축을 풀면 네 파일이 있습니다.
3. 배포 시 src/main/resources/plugin.yml의 version을 확인하고 해당 커밋에 아래처럼 태그를 붙입니다. 다음 배포부터는 새 버전을 사용합니다.

~~~sh
git tag v1.2.1
git push origin v1.2.1
~~~

4. 태그와 버전이 일치하면 GitHub Releases에 초안이 생성됩니다. 저장소의 Actions에 릴리스 작성 권한이 필요합니다. 초안에서 파일과 설명을 확인하고 직접 게시합니다. 공개 전 코드와 아트의 이용 허락 범위도 정하세요.
5. 공개 저장소에서 릴리스를 게시한 뒤 server-pack.txt의 두 줄을 서버의 server.properties에 반영하고 재시작합니다. 기존 팩 설정을 덮어쓰므로 다른 팩이 있으면 먼저 병합하고 병합본을 별도 배포해 해시를 다시 구하세요. 비공개 저장소와 초안은 일반 클라이언트에서 다운로드할 수 없습니다. 토큰을 URL에 넣지 마세요.

## 로컬 빌드

JDK 21, Gradle 8.14.3, Python 3.10 이상에서 실행합니다.

~~~sh
gradle clean build
python3 release.py
cd dist
sha256sum -c SHA256SUMS.txt
~~~

로컬로 생성된 server-pack.txt의 OWNER/REPO를 실제 저장소로 바꿉니다. 팩은 압축을 다시 하지 말고 배포하세요. ZIP 바이트가 달라지면 SHA-1도 달라집니다. SHA-1은 마인크래프트 설정에만 사용합니다.

## GitHub Pages

Keidat/insword의 main 브랜치 최상위에 docs 폴더를 포함해 커밋합니다. Settings → Pages → Build and deployment → Deploy from a branch → main → /docs → Save를 선택합니다. 배포가 완료되면 https://keidat.github.io/insword/ 에서 확인합니다. 공개 페이지에 docs/downloads의 파일도 함께 공개됩니다.

페이지는 별도 배포본입니다. 릴리스가 바뀌면 해당 릴리스의 JAR, ZIP, SHA256SUMS.txt를 함께 docs/downloads에 교체하고 docs/index.html의 두 파일 이름과 하단 버전을 갱신하세요. 릴리스와 로컬 빌드가 다르면 체크섬도 달라질 수 있습니다.
