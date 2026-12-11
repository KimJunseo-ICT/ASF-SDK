# 의존성 정책과 모델·모션 제작 도구

Claude와 Codex가 함께 개발하면서 확인한 내용을 정리한 인수인계 문서입니다. 새 라이브러리를 쓰거나 모션·모델을 만들기 전에 먼저 읽습니다. 기준 시점은 2026-12-07입니다.

## 1. 배포 모드의 필수 의존성

사용자가 Minecraft EFT를 쓰려면 아래 세 가지만 설치하면 된다. 이 목록을 늘리는 변경은 사용자 승인 없이 하지 않는다.

| 구분 | 모드 | 근거 |
|---|---|---|
| 필수 | Forge, Minecraft 1.20.1 | `mods.toml` |
| 필수 | TACZ 1.2.0-hotfix | `mods.toml`의 `modId="tacz"`, `mandatory=true` |
| 선택 | YSM 2.6.5 | `compileOnly`. 클라이언트에서 버전과 활성 상태를 확인한 뒤에만 호출한다(AGENTS.md) |
| 필수 아님 | GeckoLib 4.8 | 개발 도구로만 연결되어 있다. 아래 2절 참조 |

2026-12-07 확인 결과는 다음과 같다.

- 빌드된 `run-ysm/mods/minecrafteft-test.jar`의 클래스 중 `software/bernie`(GeckoLib)를 참조하는 것은 0개였다.
- `src/main/java`에는 `software.bernie` import가 없다.
- `mods.toml`에 GeckoLib 의존성이 없다.
- Salewa 가방·주사기 모델(`SalewaKitModel`, `SalewaSyringeModel`)과 사용 모션(`SalewaMotion`)은 모드 자체 Java 코드로 그린다. GeckoLib이 없어도 동작한다.

## 2. GeckoLib이 연결된 위치와 주의점

| 위치 | 내용 | 영향 |
|---|---|---|
| `libs/geckolib-forge-1.20.1-4.8.jar` | 원본 JAR. `*.jar` 규칙으로 커밋에서 제외된다 | 없음 |
| `tools/Install-LocalDependencies.ps1` | 해시를 확인하고 `local-maven`에 설치한다 | 없음 |
| `build.gradle` | `implementation fg.deobf("software.bernie.geckolib:...")` | 개발용 `runClient` 클래스패스에 GeckoLib이 올라간다 |
| `tools/Start-YsmClient.ps1` | `run-ysm/mods`에 GeckoLib JAR을 함께 복사한다 | 테스트 클라이언트에 GeckoLib이 설치된 상태가 된다 |

주의: 개발 실행 환경과 `run-ysm` 테스트 환경에는 GeckoLib이 늘 들어 있다. 그래서 실수로 GeckoLib 클래스를 쓰는 코드를 넣어도 테스트에서는 문제가 드러나지 않는다. 실제 사용자 환경(TACZ만 설치)에서만 `NoClassDefFoundError`로 실패한다.

지켜야 할 규칙은 다음과 같다.

1. `software.bernie` 클래스를 모드 코드에서 import하거나 GeckoLib 렌더러·애니메이션(`GeoItem`, `GeoItemRenderer`, `*.geo.json`, `*.animation.json` 런타임 로딩)을 쓰지 않는다. 정말 필요하면 먼저 사용자에게 다음 둘 중 하나를 정해 달라고 묻는다.
   - `mods.toml`에 필수 의존성으로 추가한다. 이 경우 사용자 설치 요구가 늘어난다.
   - YSM처럼 선택 의존성으로 둔다. `ModList`로 설치 여부를 확인한 뒤에만 별도 클래스를 로드하고, 없으면 기존 Java 렌더링으로 대체한다.
2. 의존성이 없는지 확인할 때는 빌드된 JAR을 검사한다. 클래스 안에 `software/bernie` 문자열이 없어야 한다. 위 1절의 확인 방법과 같다.
3. `build.gradle`의 GeckoLib `implementation`과 `Start-YsmClient.ps1`의 GeckoLib 복사를 유지할지는 사용자가 정한다. 사용자 환경과 똑같이 테스트하려면 둘 다 빼거나 `compileOnly`로 바꾸는 방안을 제안할 수 있다. 사용자 승인 없이 바꾸지는 않는다.

## 3. 모델·모션 제작 도구

도구는 만들고 미리 보는 데 쓴다. 게임 안 재생은 모드의 Java 코드가 맡는다. 결과물을 모드에 넣을 때는 Java 키프레임이나 메시 코드로 옮긴다.

| 도구 | 위치 | 용도 |
|---|---|---|
| Blender 5.3 | `C:\Program Files\Blender Foundation\Blender 5.3\blender.exe` | 화면 없이 Python으로 실행한다(`--background --factory-startup`). 모션 제작, 렌더 미리보기, 카메라 기준 좌표 내보내기에 쓴다 |
| 모션 파이프라인 | `tools/blender/Motion.ps1`, `tools/blender/motion.py` | 동작 종류는 `create`(새 장면), `render`(mp4), `still -Frame N`(png), `export`(카메라 기준 JSON), `blockbench`(GeckoLib 형식 `.bbmodel`) |
| Blockbench | `%LOCALAPPDATA%\Programs\Blockbench\Blockbench.exe` | 화면에서 조작하는 프로그램이다. 사람이 `.bbmodel`을 열어 확인·수정하는 용도로 쓴다 |
| 오프라인 미리보기 | 각 모델의 메시 코드를 Java로 단독 실행 | 게임을 켜지 않고 형태를 이미지로 확인한다 |

사용할 때는 아래를 지킨다.

- `Motion.ps1`의 장면과 출력물은 `out/blender/`에 둔다. `out/`과 `build/blender-profile`은 커밋에서 제외된다. `create`는 이미 있는 장면을 덮어쓰지 않는다. 시험할 때는 새 `-Scene` 경로를 쓴다.
- Blockbench에서 GeckoLib 형식으로 내보낸 파일은 확인용이다. 그 파일을 리소스에 넣고 GeckoLib으로 재생하면 2절의 규칙에 걸린다.
- 모션은 일반 스킨과 YSM 팔 모두에서 동작해야 하고, 왼손잡이에서는 좌우를 반전해야 한다(AGENTS.md). Blender에서 만든 손 위치는 카메라 기준 좌표로 내보내 기존 `renderArms` 경로에 연결한다.
- 렌더링과 모션은 치료 시간이나 효과를 바꾸지 않는다. 모션 길이는 `MedikitType` 등 아이템 정의의 시간에 맞춘다.

## 4. 작업 전 확인 목록

- [ ] 새 import 중 `software.bernie`, YSM 패키지, 기타 외부 모드 패키지가 없는가? YSM은 기존 선택 의존성 경로에서만 쓴다.
- [ ] `mods.toml`의 필수 의존성이 Forge, Minecraft, TACZ 그대로인가?
- [ ] 외부 모드 JAR, 캐시, `out/`, 실행 폴더를 커밋하지 않았는가?
- [ ] CHANGELOG에 확인한 것(컴파일·빌드·오프라인 렌더)과 사용자가 확인할 것(인게임)을 나눠 적었는가?
