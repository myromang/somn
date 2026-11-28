# Somn 한국어화 작업 현황

## 조사 결과

- 공식 최신 안정 릴리스는 `v0.2.1`, 커밋은 `54f4c795`입니다. `main`은 안정판, `dev`는 기여 PR 대상입니다.
- 이 태그는 `app`, `core` 6개, `feature` 7개를 포함합니다. 기존 한국어 리소스는 없었습니다. 기본 문자열은 앱 이름과 위젯 문구 중심이었으며, Compose 화면, 서비스, 도메인에서 생성하는 안내에 영어가 들어 있었습니다.
- 공식 `ci.yml`은 두 Gradle 단위 테스트 작업과 Standalone 린트/빌드를 사용합니다. 공식 `release.yml`은 `v*` 태그에서 Standalone APK에 서명해 게시합니다. 공식 태그의 Gradle Wrapper는 9.9.0이며 JDK 17을 사용하고 모듈의 compileSdk는 35 또는 36입니다.
- Standalone 업데이트는 GitHub 릴리스의 APK와 체크섬을 확인합니다. Store 채널은 이 업데이트 기능을 포함하지 않습니다.

## 구현 범위

- `korean` 브랜치는 Android 기본 리소스와 `values-ko` 쌍을 포함합니다. 내비게이션, 설정 및 백업, 온보딩, 알람 및 추적 서비스, 분석 화면, 습관 기록, 알림, 위젯에서 정적 문구와 주요 형식 문자열을 번역했습니다.
- 날짜에는 기기 로케일을 사용하고 알람 위젯에는 시스템 12/24시간 형식을 적용했습니다. 백업 파일명, CSV 형식, 데이터베이스 스키마와 저장 키는 기존 형식을 따릅니다.
- 자동화는 공식 안정 태그를 병합하고 XML 변화를 보고합니다. APK 빌드와 서명·게시를 별도의 Actions 작업에서 실행해 빌드 작업에 서명 비밀을 전달하지 않습니다. 충돌이나 검증 실패는 Actions 실패로 기록합니다. `ko-v*` 릴리스는 원래 `v*` 릴리스 워크플로와 태그가 겹치지 않습니다.
- 선택적 AI 번역은 소스 XML 보고서를 사용한 로컬 초안 생성 절차로 제공합니다. 자동 게시 작업에서는 AI나 번역 외부 API를 호출하지 않습니다.

## 로컬 검증 결과

- 2026-11-28에 JDK 17, Gradle 9.9.0, Android SDK 35·36으로 `:app:assembleStandaloneDebug`, `:app:assembleStandaloneRelease`, `:app:lintStandaloneRelease`를 실행했습니다. 두 APK를 빌드했고 린트에 오류는 없었습니다. 린트 경고 71건은 생성된 린트 보고서에 남아 있습니다.
- 공식 단위 테스트 작업 `testStandaloneDebugUnitTest`와 `testDebugUnitTest`가 통과했습니다. 로컬 XML 결과는 총 344건이며 Room 마이그레이션 테스트 12건을 포함합니다.
- 기본 언어와 한국어가 대응하는 리소스 632개의 형식 지정자를 확인했습니다. AAPT2로 리소스를 컴파일했고 최적화한 릴리스 APK에 한국어 로케일이 포함된 것을 확인했습니다.
- 워크플로의 태그 선택과 번역 보고를 로컬 테스트 데이터로 검증했습니다. 임시 테스트 키로 실제 릴리스 APK를 서명하고 서명 지문, 체크섬, 패키지명 `dev.vic41148.somn`과 버전 코드 `2001`을 확인했습니다. 실제 배포 키는 별도로 연결해야 합니다.

## 남은 범위

- 원문과 한국어의 기존 리소스 짝을 검사합니다. 이 보고서에서 누락이 0이어도 코드가 직접 생성하는 문구에는 영어가 남아 있습니다. 특히 리포트와 분석에서 생성하는 상세 문장, 일부 선택지·오류 상세, 온보딩 완료 요약 및 측정치 설명을 추가로 번역해야 합니다.
- 같은 서명 및 패키지명의 이전 APK와 새 APK로 실제 설치 업데이트를 수행하고, 수면 기록·알람·설정이 유지되는지 확인해야 합니다. 가상의 수면 기록과 알람을 만들고 테마·수면 목표를 바꾼 뒤, 기존 앱이 설치된 상태에서 새 APK를 설치하고 각 값이 유지되는지 확인합니다. 갤럭시 Z Fold8에서는 접힘·펼침 전환, 큰 글꼴, 한국어·영어 레이아웃을 확인합니다.
- GitHub에 개인 포크가 아직 없으며 연결된 계정의 포크 생성 API 요청은 HTTP 403으로 거부됐습니다. 본인 소유 포크와 Actions Secrets가 준비되면 실제 실행 및 게시를 검증할 수 있습니다. 설치와 복구 절차는 [README_KO.md](README_KO.md)를 따릅니다.

## 공식 PR 초안

대상은 `Vic-41148/somn:dev`이고, 소스는 `upstream/dev`에서 분기한 로컬 `korean-upstream`입니다. 배포 자동화, 저장소 주소 설정 및 서명 변경은 이 브랜치에서 제외했습니다. 제출은 사용자 승인 이후 진행합니다.

**Title** · Add Korean Android resources for Somn

**Body**

> Adds Korean Android resources for navigation, onboarding, settings, alarms, sleep tracking, analytics, notifications, and widgets. Moves translated UI copy to resources, including formatted values and plurals. Keeps the existing UI layout and storage schema.
>
> Some generated analysis text and error details still use the English fallback. Device testing is pending.
