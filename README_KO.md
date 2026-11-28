# Somn 한국어판

Somn 공식 안정판을 기반으로 만든 Android Standalone 빌드입니다. Android의 시스템 언어를 한국어로 설정하면 한국어 리소스가 적용됩니다. 남아 있는 영어 문구와 검증 상태는 [WORK_STATE.md](WORK_STATE.md)에 기록합니다.

## 설치 및 업데이트

1. 이 배포 저장소의 **Releases**에서 최신 `ko-v…` 릴리스의 `Somn-KO-v….apk`와 `checksums.txt`를 받습니다.
2. 필요하면 같은 폴더에서 `sha256sum -c checksums.txt`를 실행해 APK SHA-256을 확인합니다. 첫 설치의 출처를 확인하려면 운영자가 공개한 인증서 지문을 `apksigner verify --print-certs <APK>` 결과와 비교합니다.
3. Android 8.0 이상에서 APK를 엽니다. Android가 요청하면 사용한 설치 앱에 외부 앱 설치를 허용합니다.
4. 같은 배포판의 새 버전은 설정의 **업데이트**에서 확인하거나 Releases의 새 APK를 설치합니다. 기존 앱이 설치된 상태에서 업데이트해야 앱 저장 영역이 유지됩니다.

패키지명은 공식 Standalone과 같은 `dev.vic41148.somn`입니다. Android는 설치된 앱과 새 APK의 서명 인증서가 다르면 덮어쓰기를 거부합니다. 공식판이나 F-Droid판과 개인 서명판을 오갈 때는 아래 백업 및 복원 절차가 필요합니다.

## 백업 및 복원

1. 현재 앱의 **설정 → 데이터 내보내기 및 백업**에서 복구 키를 생성하고 오프라인에 보관합니다. 백업 폴더를 선택하고 **지금 백업**을 실행합니다.
2. `sleep_tracker.db.enc`가 생성됐는지 확인하고 앱 전용 저장 영역 밖의 폴더나 오프라인 저장 장치에 복사합니다. 복구 키 없이 만든 `sleep_tracker.db`는 원래 설치의 Android Keystore 키에 묶일 수 있습니다. 앱을 삭제하거나 서명이 다른 APK로 옮기기 전에 복구 키로 만든 백업을 확보하세요.
3. 서명이 다른 앱으로 교체할 경우 백업 파일과 복구 키를 확인한 뒤 기존 앱을 삭제하고 대상 APK를 설치합니다.
4. **백업 파일에서 복원**에서 `.enc` 파일을 선택하고 당시 복구 키를 입력합니다. 복원은 현재 수면 데이터베이스를 교체합니다. 앱을 완전히 종료했다가 다시 열고 수면 기록과 알람을 확인합니다. 이 화면으로는 DataStore 설정을 복원할 수 없으므로 서명을 바꿔 새로 설치했다면 앱 설정도 확인하고 다시 지정합니다.

## GitHub 배포 설정

1. 공식 저장소에서 만든 본인 소유 GitHub 포크에 작업 브랜치 `korean`을 올리고 기본 브랜치로 지정합니다. 로컬 `upstream`은 공식 저장소로 유지합니다. 앱 내 업데이트는 비인증 GitHub API를 사용하므로 이 기능을 사용하려면 배포 저장소와 릴리스가 공개되어 있어야 합니다.
2. 같은 서명 키를 계속 사용할 수 있도록 오프라인으로 보관합니다. Actions Secrets에 `SIGNING_KEY`(키스토어 파일의 Base64), `KEY_ALIAS`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`를 등록합니다. GitHub Actions 변수 `ANDROID_SIGNING_CERT_SHA256`에 인증서 SHA-256을 콜론 없이 64자리 16진수로 넣습니다. 지문은 `keytool -list -v -keystore <키스토어> -alias <별칭>`에서 확인할 수 있습니다.
3. 포크의 **Actions**를 활성화하고 **Korean stable release**를 수동으로 한 번 실행합니다. 서명 설정 전에 CI만 확인하려면 실행 옵션에서 `build_only`를 선택합니다. 이후 매일 UTC 03:23에 공식 안정 릴리스를 확인합니다. 빌드는 Gradle Wrapper, JDK 17, Android SDK 35·36을 사용합니다.
4. 워크플로 파일까지 바뀐 upstream 커밋을 GitHub의 기본 토큰으로 푸시할 수 없는 경우, 본인 포크에만 접근하는 토큰을 `SOMN_SYNC_TOKEN` Secret으로 등록합니다. 필요한 범위는 Contents와 Workflows 쓰기입니다. 조직 정책 또는 브랜치 보호가 직접 푸시를 차단하면 허용된 절차로 해당 변경을 병합한 뒤 다시 실행합니다.

배포판은 빌드할 때 `somnUpdateRepository`에 현재 GitHub 저장소를 주입합니다. 앱의 기존 GitHub 업데이트 경로가 해당 저장소를 조회하며, APK에는 사용자 수면 데이터를 전송하는 코드가 추가되지 않습니다. 테스트, 린트, 빌드, 서명 검사 또는 병합이 실패하면 릴리스가 공개되지 않습니다. GitHub Actions 알림과 실행 요약에서 실패 단계를 확인할 수 있습니다.

## 번역 관리

Actions 실행의 `korean-resource-report` 아티팩트에는 추가·수정·삭제 항목과 한국어 누락, 원문 변경으로 재검토가 필요한 항목, Kotlin에 직접 작성된 표시 문구 후보가 포함됩니다. 병합 충돌은 포크에서 해결한 후 워크플로를 다시 실행합니다. 게시 중간에 중단되면 같은 커밋에서 다시 실행해 초안의 APK와 체크섬 업로드를 재시도합니다.

번역 초안은 선택적으로 로컬 AI를 사용할 수 있습니다. 예를 들어 로컬에 설치한 Ollama 모델에 소스 리소스 보고서만 전달한 뒤 형식 지정자와 번역을 검토합니다. 모델 이름은 설치한 모델로 바꿉니다.

```bash
base_ref=v0.2.1
local_model=your-local-model
python3 scripts/audit-korean-resources.py "$base_ref" HEAD --include-source > korean-resource-report.md
ollama run "$local_model" "다음 Android XML의 누락 및 재검토 항목만 한국어 XML 번역 초안으로 작성해 줘. 리소스 이름, 형식 지정자, XML 태그는 유지해 줘. $(cat korean-resource-report.md)"
```

일일 작업은 GitHub-hosted runner의 이용 한도를 사용합니다. 외부 번역 API, 별도 서버 또는 사용자의 수면 데이터는 필요하지 않습니다.
