# Claude 인수인계 레거시 (Codex가 이미 받은 내용)

이 문서는 기록 보관용입니다. 새 작업은 `docs/claude-handover.md`를 보세요.
Codex의 작업에서 반영이 확인된 인수인계 내용은 이곳으로 옮기고, `claude-handover.md`는 그 시점부터 새로 씁니다.
같은 파일이 이후에 바뀌었을 수 있으니, 여기 적힌 내용과 지금 코드가 다르면 코드를 따르세요.

---

## 완료분 1: 2026-12-07 20:49 ~ 2026-12-08 03:25

- 기준: Codex의 Salewa 사용 모션(`SalewaMotion.java`, 2026-12-07 20:49) 이후 Claude의 작업입니다.
- 완료 확인: Codex가 2026-12-08 03:25까지 IFAK·AFAK·Salewa 모션을 새 모델(`IfakPouchShape`, `AfakKitShape`)에 연결한 것을 확인했습니다.
- 확인 이후 달라진 점:
  - AFAK는 이제 `Ai2FirstPersonRenderer`의 IFAK 모션 경로를 탑니다. 아래 3절의 "바닐라 손 모습" 설명은 지난 내용입니다.
  - 새 IFAK 모델은 IFAK 아이템과 `IfakMotion`에 연결되어 있습니다(7절).

### 1. 공통: 외형 제작 방식 (살레와 방식)

새 외형은 모두 같은 구조입니다. 모션을 붙일 때 이 구조를 그대로 쓰면 됩니다.

- `client/<Name>Shape.java`: JOML만 쓰는 순수 형상입니다. 메시는 `float[]`이고, 정점마다 `x,y,z,u,v,nx,ny,nz` 8개 값이 들어 있으며 4개 정점이 사각형 하나입니다. 파츠는 `enum Part`로 나뉩니다.
- `client/<Name>Model.java`: Minecraft 렌더링입니다. `RenderType.entityCutoutNoCull(atlas)`로 그리고, 파츠별로 `PoseStack`을 곱해 그립니다.
- `tools/Generate<Name>Atlas.java`: `java tools/Generate<Name>Atlas.java`로 실행하면 128×128 텍셀 아틀라스를 2배(256px)로 저장합니다. 영역 좌표는 파일 머리 주석과 Shape의 `Material`이 일치해야 합니다.
- 면마다 평면 노멀을 쓰고, 면의 지배 축에 따라 평면 투영해 텍셀이 정사각형을 유지합니다. `PIXEL`은 텍셀 1칸의 모델 단위 크기입니다.
- 아이템 JSON은 `builtin/entity`이고, `Ai2ItemRenderer`에 분기가 있습니다. 아이템 클래스는 `initializeClient`로 `Ai2ItemRenderer`를 연결합니다.

### 2. 아날긴 (모델 재작업, 모션 삭제)

- 모델: `client/AnalginModel.java`. `blister(...)`는 블리스터 본체, `pill(...)`은 낱알 알약입니다. 터진 칸(`torn`)과 돔 눌림(`squash`) 인자도 있습니다. 아틀라스는 `tools/GenerateAnalginAtlas.java`로 만듭니다.
- **삭제한 파일**: `client/AnalginMotion.java`, `client/AnalginPose.java`, `tools/blender/analgin_preview.py`, `tools/Generate-AnalginAssets.ps1`, 이전 아날긴 요소 모델(`models/item/analgin/`)과 이전 텍스처.
- `status/SimpleTreatmentItem.java`: 아날긴 효과음(`ANALGIN_SOUNDS`), `onUseTick`, `getArmPose` 재정의를 지웠습니다. `UseAnim.NONE`(먹는 소리 방지)과 `getCustomRenderer()`는 남아 있습니다.
- `client/Ai2FirstPersonRenderer.java`: 아날긴 1인칭 모션 분기를 지웠습니다. 지금은 바닐라 손 모습으로 보입니다.
- `client/Ai2ItemRenderer.java`: 아날긴 분기는 자체 배율(GUI 3.3, 그 외 2.4)로 그리고 바로 반환합니다. 항상 가득 찬 블리스터로 보입니다.
- 사용 시간 3초, 사용 횟수 4회, 효과 적용 시점은 바뀌지 않았습니다. **모션은 Codex가 새로 만들 차례입니다.** 사용자가 원하는 흐름은 다음과 같습니다. 오른손에 든 것을 화면 아래로 내림 → 왼손으로 옮겨 듦 → 왼손을 꼼지락거리며 알약을 빼서 오른손 위에 올림 → 삼킴.

### 3. AFAK (새 구급키트)

- 아이템: `afak_medikit`, `MedikitType.AFAK(48,60,124,50,8)`, 8회 사용, 1회당 50 회복, 사용 시간 6.2초입니다.
- 과다 출혈 소모량은 `MedikitType.heavyBleedingCost()`가 정합니다. AFAK는 2, 나머지 키트는 3입니다. `TreatmentPlan`이 이 값을 씁니다.
- 등록 위치:
  - `ModContent.AFAK_MEDIKIT`. 크리에이티브 탭에서 Salewa 다음입니다.
  - 생존 노트 `Med_Kit04`.
  - 번역 키: `item.minecrafteft.afak_medikit`, `tooltip.minecrafteft.afak_*`, `note.minecrafteft.Med_Kit04.*`.
  - `MedikitItem`의 툴팁 접두사는 `"afak"`입니다.
- `Ai2FirstPersonRenderer`는 AFAK일 때 일찍 반환해 바닐라 손 모습으로 둡니다(모션 없음). **모션을 붙일 때 이 반환을 바꾸면 됩니다.**
- 모델: `client/AfakKitShape.java` + `client/AfakKitModel.java` + `tools/GenerateAfakAtlas.java`(`afak_atlas.png`).
  - 파츠는 `BACK_SHELL, FRONT_SHELL, TOP_STRAP, ZIP_PULL, TOURNIQUET, GAUZE, BANDAGE, SHEARS, CHEST_SEAL, GLOVES`입니다.
  - `AfakKitShape.layout(open)`은 열림 정도 0~1에 맞춰 모든 파츠의 변환을 돌려줍니다. 순서는 다음과 같습니다.
    - 버클을 풀어 스트랩을 넘김 [0, .28]
    - 지퍼를 엶 [.22, .62]
    - 앞판이 115° 접힘 [.60, 1]
  - 단계별 변환을 따로 쓰려면 `lid(fold)`, `zipper(s)`, `stowed(tool)`, `zipLength()`를 씁니다. 내용물은 각자 원점 기준이라 `stowed(tool)`을 곱한 뒤 따로 꺼내 움직일 수 있습니다.
  - `AfakKitModel.kit()`(닫힘), `render(..., open)`, `part(...)`.

### 4. 네트워크 규약

`ModNetwork.PROTOCOL`: 23 → **24**(AFAK 등록) → **25**(배낭 외형 동기화 값의 의미 변경, 아래 5절).
서버와 클라이언트는 같은 빌드를 써야 합니다.

### 5. 배낭 착용 표시를 데이터 방식으로 바꿈 (중요)

이전에는 `LoadoutState.exterior()`가 블랙잭이면 2, 그 외 1을 돌려줬고, `BackpackLayer`가 `large` 여부로 위치·크기를 하드코딩했습니다. 지금은 다음과 같습니다.

- `DayPackItem.Wear(down, back, scale, roll)` 레코드가 생겼습니다. 생성자는 `DayPackItem(inside, outside, tooltip, wear)`입니다.
  - 데이 팩: `DAY_PACK_WEAR = (.37, .235, .88, 0)`. 기존 값 그대로입니다.
  - 블랙잭 50: `(.32, .30, 1.18, 0)`. 기존 값 그대로입니다.
  - 테이크다운: `(.36, .235, 1, -38)`.
- `LoadoutState.exterior()`는 0(안 보임) 또는 **아이템 레지스트리 숫자 id + 1**을 돌려줍니다. `BackpackAppearancePacket`이 이 값을 그대로 보내고, 클라이언트는 `BuiltInRegistries.ITEM.byId(값-1)`로 아이템을 찾습니다. DayPackItem이 아니면 데이 팩으로 대체합니다.
- `BackpackLayer.draw(...)`의 순서는 다음과 같습니다.
  1. `translate(0, down, back + (흉갑 착용 시 .045))`
  2. Z 180°
  3. `scale`
  4. Z `roll`
  5. `renderStatic(NONE)`

  Z 180° 뒤 축은 다음과 같습니다.
  - **+X**: 착용자의 오른쪽
  - **+Y**: 위
  - **+Z**: 등에서 멀어지는 쪽

  `roll`이 음수면 가방 윗부분이 오른쪽 어깨로 기웁니다.
- 테이크다운은 예외로 `renderStatic` 대신 `TakedownBagModel.worn(...)`을 직접 부릅니다. 기울기와 가슴을 가로지르는 끈을 모델이 직접 그리기 때문입니다.
- 바닐라 몸은 `draw(..., true)`로 가슴 끈을 그립니다. YSM(`Ysm265BackpackLayer`)은 `draw(pose,buffers,light,player)`로 끈 없이 가방만 그립니다. YSM 모델은 몸 모양이 제각각이라 끈이 맞지 않기 때문입니다.
- **새 배낭을 추가하는 방법**: `DayPackItem`을 `Wear`와 함께 등록하면 착용 표시가 자동으로 됩니다. 일반 JSON 모델이면 `renderStatic`으로 그려집니다. 별도 처리가 필요하면 `BackpackLayer.draw`에 테이크다운처럼 분기를 넣습니다.

### 6. Hazard 4 테이크다운 슬링백 (새 배낭)

- 아이템: `hazard4_takedown_sling`(`ModContent.TAKEDOWN_SLING`). 내부 3×8(24칸), 외부 3×7(21칸)이고, 툴팁 키는 `tooltip.minecrafteft.hazard4_takedown`입니다. 크리에이티브 탭에서 데이 팩과 블랙잭 사이에 있습니다.
- **생존 노트 번호 변경**: 테이크다운이 `Bag02`, 블랙잭 50이 **`Bag03`**이 됐습니다. 한/영 번역 키 `note.minecrafteft.Bag02.*` → `Bag03.*`도 함께 바꿨습니다. 노트 id는 클라이언트 표시와 `{SE_xx}` 링크에만 쓰이고 저장되지 않으므로 기존 월드에 영향이 없습니다.
- 모델: `client/TakedownBagShape.java` + `client/TakedownBagModel.java` + `tools/GenerateTakedownAtlas.java`(`takedown_atlas.png`, 멀티캠 팔레트). `PIXEL=.0125`입니다.
  - 가방 공간(블록 단위): 원점은 가방 중심, +Y는 윗부분, **+Z는 정면(포켓·패치가 있는 바깥면)**, -Z는 몸에 닿는 패드 면입니다. 크기는 약 폭 .30 × 길이 .82 × 두께 .26입니다.
  - `Part.BODY`: 몸통, 아래 큰 포켓(MOLLE 4줄), 가운데 포켓(벨크로 패널), 위 포켓(마름모 로고), 양옆 MOLLE 사다리와 압축 스트랩·버클, 위아래 손잡이, 오른쪽 옆면(+X)의 세로 휴대 손잡이와 웨빙 패널, 뒤판 패드 5개.
  - `Part.LOOP_STRAP`: 아이템으로 볼 때 뒤판 뒤로 늘어진 어깨끈 고리입니다.
  - `wornSling(armor)`: 착용 시 끈입니다. 가방 윗부분 → 오른쪽 어깨 위 → 가슴을 가로질러 → 왼쪽 옆구리 → 가방 아래로 이어집니다. 흉갑을 입으면 몸 쪽 구간이 .05 바깥으로 밀립니다. 좌표는 기울기를 적용하기 전의 착용 좌표계 기준입니다(바닐라 몸통 x ±.25, 어깨 y .36, 가슴 z -.36, 등 z -.11).
  - 착용 상수: `WORN_DOWN=.36`, `WORN_BACK=.235`, `WORN_ROLL=-38`, `WORN_SCALE=1.15`, `WORN_PUSH=.018`. 몸통은 `translate(0,0,WORN_PUSH)` → 기울기 → `WORN_SCALE` 순으로 그립니다. 끈은 몸통 구간은 그대로 두고 양 끝점만 같은 배율과 밀림을 따릅니다. 가방이 오른쪽 어깨에서 왼쪽 엉덩이로 기울어진 슬링 착용 모습입니다.
  - `TakedownBagModel.item(...)`: 아이템 표시용입니다(GUI는 높이에 맞춰 1.12배, 약간 돌려서 표시). `worn(pose, buffers, light, armor, chestStrap)`: 착용용이며 기울기를 직접 적용합니다.
- 아이템 JSON은 `models/item/hazard4_takedown_sling.json`(`builtin/entity`)입니다. `DayPackItem.initializeClient`가 `Ai2ItemRenderer`를 연결하며, 데이 팩과 블랙잭은 일반 JSON 모델이라 영향을 받지 않습니다.
- 모션 작업 참고: 가방을 여는 모션이 필요해지면 `Part`를 더 나눠야 합니다(포켓 덮개, 지퍼 등). 지금은 닫힌 외형만 있습니다.

### 7. 새 IFAK 모델

> 2026-12-08 확인: Codex가 이 모델을 IFAK 아이템과 `IfakMotion`에 이미 연결했습니다(`IfakKitModel`, `Ai2ItemRenderer`, `IfakMotion`이 `IfakPouchShape`를 씀).
> Claude는 그 연결 작업을 건드리지 않았습니다.

- 파일 위치:
  - 형상: `src/main/java/com/minecrafteft/client/IfakPouchShape.java`
  - 렌더: `src/main/java/com/minecrafteft/client/IfakPouchModel.java`
  - 텍스처: `src/main/resources/assets/minecrafteft/textures/item/ifak_pouch_atlas.png`
  - 텍스처 생성기: `tools/GenerateIfakPouchAtlas.java`
- 참고 이미지: `resource/Skill_Meditem/ex/IFAK_1~6.png`.
- 디지털 우드랜드 위장 무늬의 립어웨이 파우치입니다. 크기는 폭 .22 × 높이 .28 × 두께 .13입니다. AFAK와 같은 축과 방식을 씁니다.
  - 원점은 지퍼 이음선 중심입니다. +Y는 위, +Z는 회색 십자 패치가 있는 정면, -Z는 MOLLE 뒤판입니다.
- 파츠(`IfakPouchShape.Part`):
  - `BACK_SHELL`: 뒤 트레이, 단단한 MOLLE 뒤판(웨빙 4줄), 윗부분을 넘어 고리를 이루고 아래에서 스냅으로 잠기는 세로 스트랩 2개, 옆과 위를 도는 굵은 지퍼 테이프(바닥은 경첩이라 없음), 안쪽 고무줄.
  - `FRONT_SHELL`: 둥근 돔 형태의 덮개입니다. 바닥 이음선이 경첩이며, 십자 패치와 안쪽 고무줄이 있습니다.
  - `PULL_TAB`: 덮개 윗면에 박힌 "IFAK" 당김 탭입니다. 덮개를 따라 움직이고, 자기 경첩(`TAB_HINGE`)으로 들립니다.
  - `ZIP_PULL` ×2: 지퍼 손잡이입니다.
  - 내용물: 뒤 트레이에 지혈대(CAT), 이스라엘 붕대, 압축 거즈가 있고, 덮개 안에 의료용 테이프 롤, 비강 기도기(NPA), 니트릴 장갑이 있습니다. 내용물은 각자 자기 원점 기준입니다.
- API(AFAK와 같은 형태):
  - `layout(open)`: 0 닫힘 ~ 1 열림. 순서는 다음과 같습니다.
    - 탭 들기 [0, .12]
    - 지퍼 열기 [.08, .58]
    - 덮개를 아래로 110° 접기 [.55, 1]
  - `lid(fold)`, `tab(lift)`, `zipper(s)`, `zipLength()`, `stowed(tool)`. 덮개 안 도구는 `lid(...)`에 곱해서 씁니다.
  - `IfakPouchModel.kit()`(닫힘), `render(..., open)`, `part(...)`.
- 나중에 적용할 때 참고: 기존 `IfakMotion`의 경첩 높이(`POUCH_HINGE_Y=-.151`)와 크기가 이 모델과 다릅니다. 모션의 기준점을 이 모델의 `HINGE`에 맞춰야 합니다.


### 8. 문서

- `docs/dependencies-and-motion-tools.md`: 배포 필수 의존성(Forge·Minecraft·TACZ, YSM 선택), 개발 전용 GeckoLib, Blender·Blockbench 모션 파이프라인 규칙. AGENTS.md에서 이 문서를 가리킵니다.
- 이 문서(`docs/claude-handover.md`)도 AGENTS.md에서 가리킵니다.

---

## 완료분 2: 2026-12-08 03:25 ~ 11:37

- 기준: 완료분 1 이후 Claude의 작업입니다(AI-2·알루미늄 부목 교체 모델, 테이크다운 표시, CAR, 택티컬 슬링백, 익사 판정, 보안 컨테이너 알파, 인젝터 공용 모델).
- 완료 확인: Codex가 2026-12-08 11:30에 AGENTS.md에 인수인계 문서 확인 규칙을 넣고, 11:31~11:37에 아래 모델들을 모션에 연결한 것을 확인했습니다.
  - AI-2: `Ai2FirstPersonRenderer`가 새 `Ai2CaseModel`(케이스·주사기)을 그립니다.
  - 알루미늄 부목: `SplintMotion`과 `AluSplintModel.render(unroll, trough)`, 아이템은 `AluSplintModel.rolled`.
  - CAR: `CarMotion`(붕대·주사·알약 3종)과 `CarKitModel.performance`.
  - 인젝터: `InjectorMotion`·`Ai2FirstPersonRenderer`가 `InjectorModel.render`를 씁니다. 아날긴도 `AnalginMotion`이 다시 생겼습니다.
- 확인 이후 달라진 점:
  - 아래 1·2절의 "저장만 함, 아직 적용 금지"와 4절의 "모션은 아직 없음, CAR일 때 return"은 지난 내용입니다. 지금은 모두 게임에 적용되어 있습니다.
  - 8절의 `InjectorMotion.draw`/`InjectorMotion.register`는 Codex가 바꿔서 더 이상 없습니다.

### 1. AI-2 교체용 모델과 주사기 (저장만 함, 아직 적용 금지)

> **⚠ 사용자가 직접 지시하기 전에는 이 모델을 게임에 적용하거나 모션을 씌우지 마세요.**
> AI-2 아이템과 `Ai2Motion`/`Ai2YsmMotion`/`Ai2FirstPersonRenderer`는 지금도 기존 `Ai2KitModel`을 씁니다. 그 파일들은 건드리지 않았습니다.

- 파일 위치:
  - 형상: `src/main/java/com/minecrafteft/client/Ai2CaseShape.java`
  - 렌더: `src/main/java/com/minecrafteft/client/Ai2CaseModel.java`
  - 공용 메시 도구: `src/main/java/com/minecrafteft/client/FacetMesh.java`
  - 텍스처: `textures/item/ai2_case_atlas.png`, 생성기: `tools/GenerateAi2CaseAtlas.java`
- 참고: EFT AI-2(주황 케이스, 원 안의 십자, 글씨 띠, 줄 4개) 외형과 `resource/Skill_Meditem/ex/AI-2_sample2.png`의 내부 배치입니다. 여는 방식은 기존 AI-2와 같습니다.
- 좌표는 기존 `Ai2KitModel`과 같습니다. 원점은 케이스 중심, +Y는 위, +Z는 덮개 바깥면이며, 크기는 약 .29 × .33 × .084입니다(기존보다 얇음, 경첩 위치는 같음).
- 경첩 `HINGE=(0,.173,.057)`도 `Ai2Motion.HINGE_Y/Z`와 같습니다. 덮개는 윗변 경첩을 축으로 앞-위-뒤로 `LID_ANGLE=-125°`까지 젖혀집니다.
- 파츠(`Ai2CaseShape.Part`):
  - `BASE`: 케이스 몸통입니다. 경첩 고리, 아래 걸쇠 받이, 칸막이 3개로 나뉜 4칸, 맨 위 칸의 주사기 받침이 있습니다.
  - `LID`: 덮개입니다. 바깥에 양각 원·십자, 글씨 띠 2개, 줄 4개가 있고, 아래 걸쇠 탭과 안쪽 고무줄이 있습니다.
  - `PACKS`: 몸통 안의 약품입니다. 둥근 알약통 2개와 빨간 해독제 케이스, 상자 5개, 앰플 4개.
  - `LID_PACKS`: 덮개 안 고무줄에 끼운 포일 포장 3개입니다. `lid(...)`에 곱해서 그립니다.
  - `SYRINGE`(배럴·손가락 걸이·허브·바늘), `PLUNGER`, `CAP`: AI-2 전용 주사기입니다.
    - X축을 따라 만들어졌고 바늘이 -X 쪽, 원점은 배럴 중심입니다.
    - 케이스 맨 위 칸 `stowed()` 위치에 누워 있어서 모션에서 꺼내 쓰면 됩니다.
    - `plunger(press)`: 0 당겨진 상태 ~ 1 끝까지 누름(`PLUNGER_TRAVEL=.058`).
    - `cap(distance)`: 바늘 방향(-X)으로 뚜껑을 빼는 변환입니다.
- API:
  - `layout(open)`: 0 닫힘 ~ 1 열림. 걸쇠 풀림(덮개 6° 들림) [0, .15] → 덮개 젖힘 [.15, 1].
  - `lid(fold)`, `stowed()`, `plunger(press)`, `cap(distance)`.
  - `Ai2CaseModel.kit()`, `render(..., open)`, `syringe(..., press, capOff, drawCap)`, `part(...)`.

### 2. 알루미늄 부목 교체용 모델 (저장만 함, 아직 적용 금지)

> **⚠ 사용자가 직접 지시하기 전에는 이 모델을 게임에 적용하거나 모션을 씌우지 마세요.**
> 부목 아이템과 `SplintMotion`은 지금 모델 그대로입니다. 그 파일들은 건드리지 않았습니다.

- 파일 위치:
  - 형상: `src/main/java/com/minecrafteft/client/AluSplintShape.java`
  - 렌더: `src/main/java/com/minecrafteft/client/AluSplintModel.java`
  - 텍스처: `textures/item/alu_splint_atlas.png`, 생성기: `tools/GenerateAluSplintAtlas.java`
- 참고: `resource/Skill_Meditem/AluSplint_using.mp4`. 말린 부목을 양손으로 잡아 펴고, 다리에 대는 흐름입니다.
- SAM 스플린트 형태입니다. 바깥면은 테라코타색, 안쪽 면은 남색 폼이고, 가운데에 알루미늄 층이 있습니다. 크기는 폭 .14 × 길이 .90 × 두께 .008이며, 말렸을 때 지름은 약 .11입니다.
- 메시 하나가 말린 상태와 펼친 상태를 연속으로 표현합니다(`strip(unroll, trough)`, 1/100 단위로 캐시).
  - `unroll` 0~1: 0은 완전히 말림(아이템 모습), 1은 완전히 폄입니다. 중간 값에서는 손에 잡힌 끝부분만 펴지고 나머지는 말린 채 남습니다. 영상처럼 양손으로 펴는 모션에 그대로 쓰면 됩니다.
  - `trough` 0~1: 펴진 부분을 폭 방향으로 C자 홈처럼 휘게 합니다. SAM 부목을 다리에 대기 전에 접는 모양입니다.
- 좌표: 원점은 손으로 잡는 바깥쪽 끝입니다. 펴진 부분은 +X로 뻗고, 폭은 Z축 가운데 정렬, 남색 면이 +Y입니다. 말린 뭉치는 +X 끝에 있습니다. `rollCentre(unroll)`가 말린 축 위치를 돌려줍니다.
- `AluSplintModel.rolled()`: 말린 뭉치 중심 기준(아이템 표시용). `render(..., unroll, trough)`: 끝부분 원점 기준(모션용).

### 3. 테이크다운 창고 표시 수정

- 테이크다운 자체는 레거시 문서 6절에 있습니다. 아래는 그 이후의 화면 수정입니다.
- 창고·배낭 격자 미리보기: `InventoryItemPreview.previewAspect(stack)`가 세로로 긴 모델의 폭 비율(테이크다운 .46)을 알려 주고, 그 비율로 칸을 꽉 채웁니다. 새 세로형 가방도 여기에 비율을 넣으면 됩니다.
- 창고에서 연 배낭 창 이름: `StashScreen.backpackName()`이 열린 내부 크기와 같은 DayPackItem을 찾아 `bag_short.minecrafteft.<아이템id>` 번역 키로 짧은 이름을 씁니다. 새 배낭은 이 키를 추가하고, 내부 크기가 다른 배낭과 겹치지 않게 하세요. 배낭 창 폭은 최소 112입니다.

### 4. 차량용 응급 치료 키트 CAR (게임에 적용됨, 모션은 아직 없음)

- 아이템 `car_medikit`, `MedikitType.CAR`(7회분, 6.2초, 1회분당 30 회복). 가벼운 출혈은 1회분이고 과다 출혈은 치료할 수 없습니다. `TreatmentPlan`은 이제 `type.treatsHeavyBleeding()`으로 판단합니다(AI-2·CAR가 false).
- 생존 노트 번호를 바꿨습니다: Med_Kit02 = CAR, 03 = IFAK, 04 = Salewa, 05 = AFAK.
- 네트워크 규약은 26입니다.
- 1인칭: 모션이 없어서 `Ai2FirstPersonRenderer.hand`가 CAR일 때 바로 return하고, 바닐라가 아이템을 그립니다. **모션을 만들 때 이 줄을 바꾸세요.** 사용자 계획은 주사·붕대·알약 복용 모션 3개입니다.
- 파일 위치:
  - 형상: `src/main/java/com/minecrafteft/client/CarKitShape.java`
  - 렌더: `src/main/java/com/minecrafteft/client/CarKitModel.java`(그리기 함수는 `Ai2CaseModel.draw`를 같이 씁니다)
  - 텍스처: `textures/item/car_kit_atlas.png`, 생성기: `tools/GenerateCarKitAtlas.java`
- 좌표: 원점은 파우치 중심, +Y 위, +Z 인쇄된 앞면. 크기 .60 × .34 × .15(Salewa를 눕힌 정도)입니다.
- 여는 방식(사용자 지시): 지퍼는 z=0에서 **왼쪽 옆면 중간 높이(y=`ZIP_END`=0) → 윗면 → 오른쪽 옆면 중간 높이**까지만 있습니다. 옆면 아래 절반과 바닥은 봉제되어 있습니다.
  그래서 덮개처럼 꺾여 열리지 않습니다. 지퍼를 연 뒤 앞판 한 장이 앞으로 **살짝만** 벌어지고, 그 틈으로 도구를 꺼냅니다.
  앞판은 지퍼 끝보다 조금 아래(`BEND_START=-.06`)부터 위로 갈수록 부드럽게 휩니다. 윗변 기울기는 최대 `SPREAD_ANGLE=30°`이고, 이때 윗부분 틈은 약 .07입니다. 앞판이 강체로 도는 것이 아니라 메시가 휘는 방식입니다.
- 파츠(`CarKitShape.Part`):
  - `BASE`: 뒤쪽 껍데기, 지퍼 반쪽, 옆면 아래·바닥 봉제선, 위 손잡이, 오른쪽 옆 고리입니다.
  - `FRONT`: 앞판 한 장(십자·글씨), 지퍼 반쪽, 안쪽 그물 주머니입니다. 벌어진 정도에 따라 휜 메시는 `front(spread)`가 줍니다. `FRONT_PACKS`(반창고·장갑)는 `frontPacks(spread)`를 씁니다.
  - `bend(y, spread)`: 높이 y에 있는 앞판 줄의 변환입니다. 틈 윗변에 손이나 도구를 붙일 때 `bend(H, spread)`를 쓰면 됩니다.
  - `ZIP_PULL`: 지퍼 손잡이입니다. `zipPull(amount)`: 0은 왼쪽 옆면 중간(닫힘), 1은 오른쪽 옆면 중간입니다.
  - `CONTENTS`: 고정 내용물(드레싱 2개, 지혈대, 고무줄)입니다.
  - 주사 모션: `SYRINGE`·`PLUNGER`·`CAP`. X축 방향이고 바늘이 -X, 원점은 배럴 중심입니다. `syringeStowed()`, `plunger(press)`(이동 .070), `cap(distance)`.
  - 붕대 모션: `BANDAGE`. 축은 X, 원점은 롤 중심이며 반지름 .033, 폭 .075입니다. `bandageStowed()`에서는 축이 세로로 서 있습니다.
  - 알약 모션: `PILL_BOX`(아날긴형 상자, X 방향 .10)와 `BLISTER`. `pillBoxStowed()`, `blister(out)`은 상자 +X 끝으로 블리스터를 .085까지 밀어냅니다.
- API:
  - `layout(open)`: 0 닫힘 ~ 1 열림. 지퍼 열기 [0, .5] → 틈 벌어짐 [.5, 1]. `Placed`에는 그릴 메시(`mesh()`)가 함께 들어 있습니다. 앞판은 이미 휜 메시이니 `CarKitShape.mesh(part)` 대신 이 메시를 그리세요.
  - `CarKitModel.kit()`, `render(..., open)`, 꺼낸 도구를 빼고 그리는 `render(..., open, syringe, bandage, pills)`, `syringe(...)`, `bandage(...)`, `pills(..., out, box)`, `part(...)`.

### 5. 택티컬 슬링백 (카키) (게임에 적용됨)

- 아이템 `tactical_sling_khaki`(`ModContent.TACTICAL_SLING`)입니다. `DayPackItem` 내부 3×2, 외부 3×3이고 툴팁 키는 `tactical_sling`, 창고 짧은 이름은 `bag_short.minecrafteft.tactical_sling_khaki`입니다.
- 생존 노트 번호를 바꿨습니다: Bag01 = 택티컬 슬링백, 02 = LBT-8005A, 03 = 테이크다운, 04 = 블랙잭 50.
- 네트워크 규약은 27입니다.
- 파일 위치:
  - 형상: `client/TacticalSlingShape.java`. 테이크다운의 `TakedownBagShape.Mesh`/`Material`을 같이 써서 텍셀 크기가 같습니다(.0125).
  - 렌더: `client/TacticalSlingModel.java`
  - 텍스처: `textures/item/tactical_sling_atlas.png`, 생성기: `tools/GenerateTacticalSlingAtlas.java`
- 좌표: 원점은 몸통 중심, +Y 위(끈 뿌리 쪽으로 좁아짐), +Z 주머니 면, -Z 등판입니다. 몸통은 약 .27 × .50 × .14입니다.
- 착용(`BackpackLayer`가 테이크다운처럼 모델을 직접 그림):
  - `WORN_DOWN=.26`, `WORN_BACK=.215`, `WORN_ROLL=-32`(윗부분이 오른쪽 어깨 쪽)입니다.
  - 몸통은 `WORN_RIGHT=.05`만큼 오른쪽으로 옮기고 `WORN_SCALE=1.12`로 그립니다.
  - 가슴 끈은 `wornSling(armor)`이 만듭니다. 바닐라 몸통일 때만 그리고, YSM 몸통에는 그리지 않습니다.
- 아이템 표시는 `item()`이 몸통과 위로 솟았다 왼쪽으로 내려오는 끈 고리를 `ITEM_CENTRE` 기준으로 가운데 맞춰 그립니다.

### 6. 익사 대미지 판정 수정

- `StatusEvents.injured`: 총상이 아닌 환경 대미지(익사·질식·화염·동결·굶주림·건조·압사·마법·위더·공허)는 출혈·골절·재출혈 판정 없이 끝납니다(`environmental(source)`).
- `statusPlayerTick`의 `running`은 수영 중이거나 물속이면 false입니다. 그래서 물속에서 상처 재출혈 판정이나 다리 골절 달리기 대미지가 생기지 않습니다.

### 7. 보안 컨테이너 알파 (게임에 적용됨)

- 아이템 `secure_container_alpha`(`ModContent.SECURE_CONTAINER`, `inventory/SecureContainerItem`)는 `BlockItem`이면서 `StorageEquipment`입니다. 종류는 `secure`, 내부 2×2, 외부 2×2입니다. 내용물은 배낭과 같이 아이템 NBT(`StorageEquipment.DATA`)에 있습니다.
- 블록 `block/SecureContainerBlock`(즉시 파괴, `FACING`)과 `block/SecureContainerBlockEntity`(설치한 아이템 스택을 그대로 보관)입니다. 부수면 그 스택이 나옵니다.
- 설치된 컨테이너와 손에 든 컨테이너는 `PortableBackpackMenu`로 엽니다. 설치된 경우 `sourceSlot=PLACED(-2)`, `block`에 위치가 들어가고, 클라이언트는 열 때 받은 스택 사본을 씁니다. 다른 사람이 열고 있으면 열리지 않습니다.
- 사망 처리:
  - `CorpseDeath.remember`가 시체 POUCH 칸에 복사하지 않습니다.
  - `collect`가 SECURE 칸을 비우지 않고, 시체 생성 실패 시에도 떨어뜨리지 않습니다.
  - `LoadoutEvents.clonePlayer`가 사망 시 SECURE 칸을 새 플레이어에게 옮깁니다.
- 창고: `StashMenu.isOpenable`·`footprint`·`openCase`가 보안 컨테이너를 배낭처럼 다룹니다. 창고 팝업 이름은 `bag_short.minecrafteft.secure_container_alpha`입니다.
- 분류: 크리에이티브 분류와 생존 노트에 `SECURE`(main_5)를 군번줄 앞에 넣었습니다. 아이콘은 `textures/gui/categories/guide_secure_container.png`입니다. 노트 상위 분류는 '보관함'으로 표시됩니다.
- 형상: `client/SecureContainerShape.java`(원점은 바닥 중앙, +Z 앞면, 폭 .80 × 높이 .54 × 깊이 .66). 텍스처는 `textures/item/secure_container_atlas.png`, 생성기는 `tools/GenerateSecureContainerAtlas.java`입니다. 렌더는 `SecureContainerModel`·`SecureContainerRenderer`입니다.
- 같이 고친 것: 노트 문장 분리에서 괄호로 시작하는 부분은 앞 문장에 붙입니다(`SurvivalNotesView.sentences`). 슬링백 GUI 배율은 1.28입니다.
- 네트워크 규약은 28입니다.

### 8. 인젝터 공용 모델 (게임에 적용됨)

- 형상: `client/InjectorShape.java` 하나를 6종이 같이 씁니다. `body()`는 뚜껑을 뺀 펜(다이얼, 몸통, 바늘), `cap()`은 뚜껑입니다. 둘을 같이 그리면 닫힌 펜입니다.
- 좌표는 예전 baked 템플릿과 같습니다. 원점은 템플릿 픽셀 (8,8,8), 바늘과 뚜껑은 +Y, 바늘 끝은 픽셀 15.7, 뚜껑은 9.0~16, 라벨은 +Z 앞면입니다.
- 뚜껑을 벗기면 흰 바늘 보호부(픽셀 9.3~14.6, `NOZZLE_PX`)와 짧은 바늘(14.6~15.7)이 보입니다. 사용 영상(`resource/Equip_Meditem/Injector_using.mp4`) 기준입니다.
- 텍스처: `textures/item/injector/<종류>.png`(64×64 텍셀, ×4 저장). 생성기는 `tools/GenerateInjectorAtlas.java`이고, 새 자극제는 `KINDS`에 색만 추가하면 됩니다.
- 렌더: `client/InjectorModel.java`(`closed`, `render(kind, body, cap)`). 아이템은 `Ai2ItemRenderer`가 그리고, 아이템 JSON은 `builtin/entity`에 예전 표시값을 그대로 썼습니다.
- 모션 쪽 변경: `InjectorMotion.draw`가 baked 모델 대신 `InjectorModel.render`를 부릅니다. 모션 계산은 건드리지 않았습니다.
- 예전 `models/item/injector/*.json`과 `textures/item/injector_*.png`는 더 이상 그리지 않지만 지우지 않았습니다. `InjectorMotion.register`가 아직 등록만 합니다. 정리해도 됩니다.
