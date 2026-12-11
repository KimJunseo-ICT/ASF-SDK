# Claude 작업 인수인계 (Codex용)

**기준 시점:** Codex의 마지막 작업 확인 2026-12-08 11:37(AI-2 새 케이스, 알루미늄 부목, CAR 3종, 인젝터, 아날긴 모션 연결).
이 문서에는 그 이후에 Claude가 한 작업과, 그 시점까지 Codex가 받았는지 확인되지 않은 작업만 적습니다.
이미 인수인계가 끝난 내용은 `docs/claude-handover-legacy.md`에 있습니다(완료분 1: 아날긴, AFAK, 배낭 착용 구조, 테이크다운, 새 IFAK, 외형 제작 공통 방식 / 완료분 2: AI-2·부목 교체 모델, 테이크다운 표시, CAR, 택티컬 슬링백, 익사 판정, 보안 컨테이너 알파, 인젝터 공용 모델).

**운영 규칙:** Codex의 새 작업이 확인될 때마다 이 문서에서 이미 반영된 내용을 레거시 문서로 옮기고, 이 문서를 그 시점부터 새로 씁니다.

- 미커밋 변경이 많으니 **작업 트리의 미커밋 변경을 되돌리거나 지우지 마세요.** 커밋 여부는 사용자가 정합니다.
- 역할 분담(사용자 지시): 아이템 **외형(모델·텍스처)은 Claude**, **모션은 Codex**가 만듭니다.
- 외형 제작 방식은 레거시 문서 완료분 1의 1절을 따릅니다. 새 모델은 공용 메시 도구 `client/FacetMesh.java`를 씁니다.
- 네트워크 규약은 30입니다.

---

## 1. 치료 아이템 사용 소리 (게임에 적용됨)

- 사용자가 준 소리 영상 `resource/Equip_Meditem/Sound/*.mp4`에서 조각 9개를 잘랐습니다(`sounds/medical/*.ogg`, `sounds.json`의 `medical.*`, 자막 `subtitles.minecrafteft.medical.*`).
  - `zipper`(CAR_IFAK_AFAK_bandage 1.00~1.80초), `salewa_open`(Salewa_bandage .50~1.25), `bandage`(CAR_IFAK_AFAK_bandage 2.78~5.98)
  - `syringe_cap`(Salewa_syring 2.28~2.50), `syringe_inject`(Salewa_syring 2.62~3.08. 3.3초 이후 캐릭터 신음이 섞여 있어 잘라냄)
  - `pills`(CAR_Analgyn 3.56~4.80 첫 알약 누르기·꺼내기·입에 넣기 + 6.04~6.60 삼키기. 첫 알약의 삼키는 소리는 둘째 알약 소리와 겹쳐서, 둘째 뒤의 깨끗한 삼키기를 이어 붙임), `splint`(Alu_Splint 1.10~끝), `injector_cap`(Injector .50~1.05), `injector_inject`(Injector 1.30~2.10)
  - `ai2_open`(AI-2_syring 1.00~1.64, 걸쇠·뚜껑), `ai2_draw`(AI-2_syring 2.16~2.82, 주사기 꺼내기). 이 영상은 녹음이 약 8dB 커서 따로 +19.9dB로 맞췄습니다(최대 -4dB).
  - 나머지 조각에는 같은 증폭(+29.9dB)을 줘서 게임 원본의 상대 음량을 유지했습니다.
  - AI-2 재생 시각: `ai2_open` .55(마지막 딸깍이 lid 끝 1.10 근처), `ai2_draw` 1.60(딸깍이 LIFT 끝 1.87), 뚜껑 2.20, 주사 2.91.
- 재생: `client/MedicalUseSounds.java`. 아이템·모션 종류마다 `Cue(모션 초, 조각)` 목록이 있고, 클라이언트 틱에서 `StatusUseTiming.elapsed`가 그 시각을 넘을 때 재생합니다. 시각은 "모션 사건 시각 − 조각의 앞 여백"입니다(예: 뚜껑 조각은 .07초에 빠지는 소리가 나므로 뚜껑이 빠지는 시각보다 .07초 앞).
  - 기준 사건: 주사기 뚜껑 = `SalewaMotion.capOff` 시작(2.29를 각 모션 시간으로 환산), 주사 = 바늘 닿는 시각, 지퍼 = 열림 시작(.54·.55), 붕대 = coverage 시작, 알약 = 알약이 손바닥으로 떨어지는 시각(CAR 2.66, +1.59초에 두 번째 / 아날긴 `POP` 1.17), 인젝터 = `RELEASE` .72와 press 끝 1.08.
  - **모션 타이밍을 바꾸면 이 표의 숫자도 같이 맞춰 주세요.**
- 모션 종류(`Ai2FirstPersonRenderer.carVariant`·`kitVariant`)를 읽으려고 두 필드를 다시 package-private으로 바꿨습니다. 무작위 선택이 클라이언트에서만 일어나서 소리도 본인에게만 납니다.
- 취소하면 이번 사용에서 튼 소리를 모두 멈추고, 끝까지 쓰면 마지막 소리는 끝까지 납니다. 상태 이상으로 느려지면 시작 시각은 따라가지만 재생 속도는 그대로입니다.
- Salewa는 사용자 목록에 없었지만 여는 소리 영상을 줘서 같이 넣었습니다. 사용자 확인 대상입니다.

## 1-1. 이전 시도 (넣었다가 뺌)

- 1절 이전에 참고 영상(주변 소리 포함)에서 뽑은 소리를 넣었다가 모두 뺐습니다. 그때 넣었던 `ModSounds`, `InjectorItem.onUseTick`(서버 재생), `StatusUseTiming.rate()`는 지금 없습니다.
- 다른 플레이어에게도 들리게 하려면 클라이언트가 고른 모션 종류를 서버와 맞춰야 합니다.

## 2. 무기 보관함 (양산형, Case_M01) (게임에 적용됨)

- `WeaponCaseKind.COMMON`(`common_weapon_case`, 7줄·높이 2, 마킹 없음)을 enum 끝에 추가했습니다. 블록·아이템은 `ModContent.COMMON_WEAPON_CASE`(`registerCase`)이고, 블록 엔티티 유효 블록 목록과 크리에이티브 탭(특수 무기 보관함 앞)에 넣었습니다. 기능 코드는 기존 케이스와 같습니다.
- 렌더: `WeaponCaseRenderer.renderCaseModel`이 COMMON일 때 `CommonWeaponCaseModel.render(pose, buffers, lid, light)`를 부릅니다. 좌표는 `SmallWeaponCaseModel`과 같아서(모서리 원점, 앞면 z=0, 뒤 경첩 y .28·z .80, 뚜껑 100° 회전) 보관 무기 표시·2칸 배치·창고 미리보기가 그대로 맞습니다.
- 형상: `client/CommonWeaponCaseShape.java`(원점 바닥 중앙, -Z 앞면, 1.70 × .38 × .80). 파츠는 `base()`, `lid()`(닫힌 자리, 경첩 `SEAM`·`HINGE_Z` 기준으로 돌림), `latch()`(피벗 원점, `LATCH_X/Y/Z`에 놓고 열 때 앞으로 28° 젖힘)입니다.
- 텍스처: `textures/block/common_weapon_case_atlas.png`(256×256 텍셀, ×2 저장), 생성기 `tools/GenerateCommonWeaponCaseAtlas.java`. 몸통은 모델 공간 투영이라 주황 줄이 뚜껑·몸체에 이어집니다.
- 생존 노트: 새 Case_M01, 기존 특수 무기 보관함은 Case_M02(번역 키도 옮김). 네트워크 규약은 29입니다.

## 2-1. 소형 케이스 2칸 배치, 특수 케이스 외형 교체 (게임에 적용됨)

- `CaseStructureBlock.PAIRED`(블록 상태 `paired`, 기본 false)를 추가했고 `WeaponCasePartBlock`도 같은 속성을 가집니다. 소형 케이스는 새로 설치하면 `CENTERED=true, PAIRED=true`이고 `span(state)`가 2라서 x=0(클릭한 칸의 오른쪽 이웃, 로컬 -x)과 x=1(루트) 두 칸만 씁니다. 대형 케이스와 예전에 설치된 소형 케이스는 `PAIRED=false`라 3칸 그대로입니다.
- 충돌 모양: 루트 [0, .85], 이웃 칸 [.15, 1]. `WeaponCaseRenderer`는 PAIRED면 -.85만큼 옮겨 1.70 모델을 두 칸 가운데에 둡니다.
- 모든 소형 종류를 `CommonWeaponCaseModel.render(pose, buffers, kind, open, light)`로 그립니다. COMMON은 `common_weapon_case_atlas.png`, 나머지는 `special_weapon_case_atlas.png`(같은 생성기에 `white` 인자: `java tools/GenerateCommonWeaponCaseAtlas.java <출력> white`)를 씁니다. 마킹은 뚜껑 프레임에서 `CROWN+.002` 높이, 15° 회전, ±.18 사각형입니다.
- 특수 케이스 블록 모델 4개의 particle도 새 아틀라스로 바꿨습니다.
- 앞뒤 중앙 정렬: `WeaponCasePartBlock.SMALL_Z0 = .1`. 소형 루트·부품 충돌 모양은 z .1~.9, 렌더러는 소형이면 z +.1 이동합니다. `shape(facing, x1, x2, h, z0, z1)` 오버로드를 추가했습니다.
- 대형 케이스: `client/LargeWeaponCaseShape.java`(원점 바닥 중앙, -Z 앞, 2.70 × 1.08 × 1.60, `SEAM .80`, `BED .30`, 경첩 `HINGE_Z`)와 `client/LargeWeaponCaseModel.java`(모서리 원점 프레임, 뚜껑 100° 경첩 회전, 걸쇠 28°). 텍스처 `textures/block/large_weapon_case_atlas.png`(512 텍셀 ×1), 생성기 `tools/GenerateLargeWeaponCaseAtlas.java`. `WeaponCaseRenderer.renderCaseModel`은 이제 소형=`CommonWeaponCaseModel`, 대형=`LargeWeaponCaseModel`입니다. 열린 뚜껑은 2칸 높이 위로 올라갑니다.
- 대형 아이템 모델 `models/item/large_weapon_case.json`을 baked 요소에서 `builtin/entity`로 바꿨고, `WeaponCaseItemRenderer`가 대형이면 .36배로 그립니다.
- `CaseStoredGunRenderer`: 소형 길이 1.46·폭 .64·두께 .24(MG .32), 바닥 .07 / 대형 2.25·1.20·.50, 바닥 .27로 키웠습니다. 사용자가 조준경·소음기 단 소총이 작게 나온다고 해서 두께 제한을 원인으로 보고 고쳤습니다. 특정 총이 여전히 작으면 그 총의 캡처 범위를 확인해야 합니다.
- 이어서 권총이 대형 케이스를 가득 채우는 문제가 있어, 길이를 `StashMenu.footprintWidth/Height` 중 큰 값(칸 수) × `CELL_SMALL .25` / `CELL_LARGE .37`로 제한합니다. 칸 수가 1(미등록 총)이면 내부 맞춤만 씁니다.

## 2-2. 서랍(Drawer)과 나무 상자 외형 (게임에 적용됨)

- 조사 로직 분리: `farming/LootInventory`(격자·미확인 표시·열람자·조사 진행, 저장 `read/write`)를 만들고 `SupplyCrateEntity`는 6×5 하나를 위임해서 씁니다. 동작은 그대로입니다. `SupplyCrateMenu`는 이제 `LootInventory`를 받고, 격자 크기를 열기 패킷에 실습니다(`writeOpen`: editor, width, height). `SupplyCrateScreen`은 `menu.width/height/size()`를 씁니다. 그래서 규약 30입니다.
- 서랍: `DrawerBlock`(바닥 블록, `FACING`, `drawers` 1~4, `open_drawers` 비트마스크), `DrawerPartBlock`(윗칸 충돌·클릭용, `drawer_top` 1/20 단위), `DrawerEntity`(서랍마다 2×2 `LootInventory`, 저장 `Drawers` 목록), `DrawerItem`(쌓기). 한 칸 `UNIT` .475, 4개면 1.9이며 부품은 바닥 위 1칸에만 놓습니다(`DrawerBlock.reach/partTop`, 사용자 요청으로 .55에서 줄임). 클릭 높이로 서랍 번호를 고릅니다(`drawerAt`).
- 쌓기: `DrawerItem.useOn`이 서랍 윗면 클릭이나 서랍 바로 위 칸 배치를 서랍장 추가(`DrawerBlock.grow`)로 바꿉니다. 4개가 차면 일반 설치로 넘어가 4번째 블록에 새 바닥이 생깁니다.
- 부수기: 어느 칸을 부숴도 서랍장 전체가 사라지고, 서랍마다 아이템이 나옵니다(내용물은 `Drawer` 태그). 크리에이티브에서는 내용물이 있는 서랍만 나옵니다(상자와 같음).
- 외형: `client/DrawerShape`(carcass·drawer·cap), `client/DrawerRenderer`(BER와 아이템 `DrawerRenderer.Item`), `textures/block/drawer_atlas.png`, `tools/GenerateDrawerAtlas.java`. 서랍은 열릴 때 .36 미끄러집니다.
- 나무 상자: `client/SupplyCrateShape`, `textures/block/supply_crate_atlas.png`(1텍셀 = 1/48), `tools/GenerateSupplyCrateAtlas.java`. `SupplyCrateRenderer`가 구운 모델 대신 이 메시를 그리고(뚜껑 103°), 아이템은 `farming/SupplyCrateItem` + `SupplyCrateRenderer.Item`입니다.
- 크리에이티브 탭과 0번 분류에 서랍을 넣었습니다. 파밍용 구조물(나무 상자·서랍)은 생존 노트에 넣지 않는다는 사용자 결정입니다.

## 2-3. 나무 상자 3종, 금고, 상호작용 면 제한 (게임에 적용됨)

- 면 제한: `SupplyCrateBlock.interactive`(UP 또는 `FACING`), `DrawerBlock.interactive`·`SafeBlock.interactive`(`FACING`). 해당 면이 아니면 `use`가 PASS를 돌려줘서, 서랍 윗면 클릭은 `DrawerItem.useOn` 쌓기로 넘어갑니다. `SupplyCrateRenderer`의 [상호작용] 안내도 같은 판정을 씁니다.
- 상자 3종: `farming/CrateMarking`(NONE·TOOLS·RATIONS·MEDICAL), `SupplyCrateBlock(CrateMarking)`. 새 블록·아이템 `tool_crate`·`ration_crate`·`medical_crate`가 `SUPPLY_CRATE_ENTITY`를 같이 씁니다. 아이템 반환과 메뉴 제목은 블록 기준입니다. 마킹 텍스처는 `textures/block/markings/crate_*.png`(64×48 텍셀 ×2, `tools/GenerateCrateMarkings.java`)이고, `SupplyCrateRenderer.marking`이 정면 오른쪽 칸(x -.52~-1.18, y .245~.74)에 데칼로 붙입니다. 무지 `supply_crate`도 크리에이티브 탭에 그대로 둡니다(사용자 요청). 주의: 데칼은 `draw()` 맨 끝에 그려야 합니다. 다른 RenderType 버퍼를 받으면 앞 배치가 닫혀서, 그 뒤 `v`에 쓴 뚜껑이 마킹 텍스처로 그려졌습니다.
- 금고(§2-4에서 LootBox로 합침): `client/SafeShape`(carcass·door 1/64, hardware 1/128), `client/LootBoxRenderer`(경첩축 `SafeShape.HINGE_X/Z`, 열림 30°), `textures/block/safe_atlas.png`, `tools/GenerateSafeAtlas.java`. 크리에이티브 탭과 0번 분류에 넣었습니다. 생존 노트에는 넣지 않습니다.

## 2-4. 한 칸 루팅 상자 통합(금고·공구 상자·탄약 상자), 금고·서랍 색 교체 (게임에 적용됨)

- `SafeBlock/SafeEntity/SafeItem/SafeRenderer`를 지우고 `farming/LootBoxKind`(SAFE 3×3 정면만, TOOLBOX 2×2 정면+윗면, AMMO_BOX 3×3 정면+윗면; 충돌 크기·소리 포함), `LootBoxBlock(kind)`, `LootBoxEntity`(저장 `LootBox` 태그, 예전 `Safe` 태그도 읽음), `LootBoxItem`, `client/LootBoxRenderer`로 합쳤습니다. 블록 엔티티 타입 `ModContent.LOOT_BOX_ENTITY`는 이미 설치된 금고 때문에 등록 이름 `safe`를 그대로 씁니다.
- 공구 상자: `client/ToolboxShape`(뚜껑 45°), `textures/block/toolbox_atlas.png`, `tools/GenerateToolboxAtlas.java`. 탄약 상자: `client/AmmoBoxShape`(뚜껑 100°, 사용자 지정 없음), `textures/block/ammo_box_atlas.png`, `tools/GenerateAmmoBoxAtlas.java`.
- 색 교체: `GenerateDrawerAtlas`와 `GenerateSafeAtlas`의 바탕 팔레트를 맞바꿨습니다(사용자 요청).
- 크리에이티브 탭과 0번 분류(`LootBoxItem`)에 넣었습니다. [상호작용] 안내는 `LootBoxBlock.interactive`를 씁니다.

## 2-5. 화폐 '마인' (게임에 적용됨)

- `economy/MoneyItem`(등록 `mine`, `ModContent.MONEY`): `stacksTo(1)`, 금액은 `Mine` int 태그(없으면 1,000, 최대 `MAX` 1,000,000). `amount/of/label`. 합치기는 바닐라 `overrideOtherStackedOnMe`(PRIMARY 클릭, 손에 든 마인 → 슬롯 마인)라서 `doClick`을 거치는 모든 메뉴에서 동작합니다. 창고 화면은 손에 든 마인이 격자 아이템(`isGridItem`)이 아니라 일반 슬롯 클릭으로 넘어갑니다. 설명 줄은 `appendHoverText`.
- 창고 합계: `StashMenu`에 데이터 슬롯 2개(하위·상위 16비트, 데이터 슬롯은 short로 전송됨)를 더했고, 서버가 창고 격자 맨 위 칸들의 `MoneyItem.amount` 합을 보냅니다(`stashMoney()`). `StashScreen.renderLabels`가 `screen.minecrafteft.stash_money`로 행·칸 표시 오른쪽에 그립니다. 케이스 전용 화면(`isCaseOnly`)은 제외입니다. 그래서 규약 31입니다.
- 외형: `client/MoneyShape`, `client/MoneyRenderer`(BEWLR), `textures/item/money_atlas.png`, `tools/GenerateMoneyAtlas.java`, `models/item/mine.json`. 지폐 도안은 실제 화폐를 본뜨지 않은 자체 디자인입니다.
- 창고 합계 문구 `screen.minecrafteft.stash_money`는 "마인 %s"(숫자만 넘김)입니다.
- 나누기: `client/MoneySplitDialog`가 Forge `ScreenEvent`(마우스·키·문자·Render.Post·Closing)로 아무 `AbstractContainerScreen` 위에나 창을 띄웁니다. 열기 조건은 Ctrl+좌클릭, 빈 커서, `getSlotUnderMouse()`가 2마인 이상(창고·가방 화면은 각자 `getSlotUnderMouse`를 재정의해 둬서 그대로 씁니다). 열려 있는 동안 화면 입력을 모두 가로챕니다. 확인 → `economy/MoneySplitPacket`(id 14: 메뉴 id, 슬롯 번호, 금액) → 서버가 슬롯·빈 커서·`mayPickup`을 다시 확인하고 `withAmount`로 나눕니다. 규약 32.
- 남은 아이디어(미구현): 상인 거래.
- 수정(규약 33 빌드에 포함): `MoneyItem.overrideStackedOnOther`가 손에 든 마인을 다른 아이템과 맞바꾸지 않게 막습니다(합칠 수 있는 뭉치에 PRIMARY 클릭일 때만 통과). 합치기 권한은 `mayPickup`으로 봅니다(격자 슬롯은 자기 자리에 1개짜리 뭉치를 '놓는' 검사를 거절해서). 강조색은 `StashScreen.renderMoneyPlacement`, `LoadoutPanel.moneyTarget`, 창 안은 `StashScreen.moneyMergeAnchor`. 나누기 창은 `ScreenEvent.Render.Pre`를 취소하고 마우스를 (-10000,-10000)으로 바꿔 뒤 화면을 다시 그려 강조·툴팁을 숨깁니다. 대화창 z는 6000.
- 화폐 기호: `assets/minecraft/font/default.json`에 비트맵 글리프 U+E9A1(`textures/font/mine_symbol.png`, 8×8)을 더했습니다. 글꼴 정의는 팩끼리 합쳐지고 바닐라 유니폰트에는 사설 영역 글리프가 없어서 겹치지 않습니다. 문구 `screen.minecrafteft.stash_money` = "\ue9a1 %s".

## 2-6. 가방 안 가방, 여러 창 (게임에 적용됨, 규약 33)

- `EquipmentGrid.accepts(host, stack)`: 저장 장비는 격자에 못 들어가지만, 호스트도 배낭이고 넣는 것도 배낭(`kind` "backpack")이면 허용합니다. `canPlace`가 이걸 쓰므로 착용 배낭, 시체 가방, 휴대 배낭 메뉴 모두 같은 규칙입니다.
- 창고 팝업을 `stash/CaseWindow` 10개로 바꿨습니다(`StashMenu.MAX_WINDOWS`). 창마다 숨은 슬롯 `CaseWindow.SLOTS`(160)개와 자기 `CasePopupHandler`가 있습니다. 예전 단일 케이스 필드·데이터 슬롯과 버튼 `OPEN_CASE_BUTTON`·`CLOSE_CASE_BUTTON`은 없앴습니다.
- 창의 대상은 `root`(창고 칸 번호, 또는 `CaseWindow.LOADOUT_ROOT` = 착용 배낭) + `path`(배낭 칸 번호들)입니다. 배낭 내용은 `StashMenu.grid(root, path, depth)`가 경로마다 `EquipmentGrid` 하나만 만들어 캐시합니다. 자식 격자는 부모 `getStackInSlot(cell)`을 호스트로 쓰고 바뀌면 부모 `flush()`를 불러 위로 저장이 전해집니다. 같은 호스트를 두 객체가 따로 캐시해서 서로 덮어쓰는 일이 없게 하려는 구조입니다. 착용 배낭 뿌리는 `LoadoutState.backpack`을 그대로 씁니다.
- 서버만 창을 열고 닫습니다: `stash/CaseWindowActionPacket`(id 15: OPEN/CLOSE/FOCUS, source = `FROM_STASH`·`LOADOUT_ROOT`·창 id, index). 창 목록은 `stash/CaseWindowSyncPacket`(id 16, `StashMenu.windowState()` 정수 배열) → `client/CaseWindowClient` → `applyWindowState`. 10개가 차 있으면 `seq`가 가장 작은 창을 닫습니다. `broadcastChanges`마다 경로가 연 순간의 호스트 객체를 그대로 가리키는지(`windowValid`) 확인하고 아니면 닫습니다(집어 옮기면 닫힘). 창고 칸은 그 칸을 뿌리로 하는 창이 하나라도 열려 있으면 잠깁니다(`isLockedStorageIndex`).
- Shift+클릭 대상은 `focusedWindow`(화면이 맨 위 창을 FOCUS로 알림)입니다. `isWindowHost`가 배낭을 자기 창이나 자기 안쪽 창으로 보내는 것을 막습니다.
- 화면(`StashScreen`): 창별 위치·스크롤 `WindowView`, 쌓는 순서 `zOrder`(마지막이 맨 위, 노란 테두리). 새 창은 계단식으로 열립니다. 창마다 z를 `LAYER_STEP`(250)씩 올리고, 툴팁·힌트·커서는 `WINDOW_TOP` 위입니다. O: 창 안 배낭이면 중첩 열기, 창 안 다른 곳이면 그 창 닫기, 창고 칸이면 열기, 착용 배낭 칸 안 배낭이면 열기. E/Esc·X는 `closeWindow`(먼저 화면에서 숨긴 뒤 서버에 CLOSE).
- 무기 케이스는 지금처럼 창고에서만 열립니다. 배낭 안 무기 케이스는 열리지 않습니다.
- 겹친 창: `renderWindow`가 창마다 그리기 전에 깊이 버퍼를 지웁니다(`RenderSystem.clear(GL_DEPTH_BUFFER_BIT)`). 뒤 창의 3D 아이템 모델 깊이가 앞 창 배경보다 앞이라 비쳐 보였습니다.
- 가방에 넣기: `StashMenu.bagUnder/bagAccepts/bagFits`, `clicked` 맨 앞에서 PICKUP 좌클릭 + 빈 손 아님 + 대상이 창고 칸(보이는 행) 또는 열린 배낭 창 칸의 배낭·안전 컨테이너이고 `EquipmentGrid.accepts`면 서버가 `EquipmentGrid.insert`(합치기 → 빈칸 → 돌린 방향)로 넣고 클릭을 소모합니다(자리 바꿈 없음).
- 놓기 판정 통합: `StashScreen.stashDrop` / `windowDrop`이 `Drop(slot, 사각형, 색)`을 돌려주고, 그리기(`fillDrop`, z +200)와 클릭이 같은 결과를 씁니다. 파랑(케이스·가방 안 넣기)은 좌클릭만. 색 상수 `DROP_GREEN/RED/BLUE`(0xAA…)를 `LoadoutPanel`, `SupplyCrateScreen`에도 같은 값으로 넣었습니다.
- 확인하지 못한 것: 실제 게임 화면. 루팅 상자 화면(`SupplyCrateScreen`)은 별도 액션 패킷을 써서 마인 파랑 표시·합치기를 넣지 않았습니다(초록/빨강만).

## 2-7. 전술 핸드폰과 메신저 (게임에 적용됨, 규약 변경 없음 33)

- 아이템 `phone/PhoneItem`(`tactical_phone`, 1개씩). 판정은 `LoadoutRules.phone(stack)`. `LoadoutRules.hotbar/offhand`와 `EquipmentGrid.accepts`가 핸드폰을 거부하므로 핫바·왼손·배낭·안전 컨테이너·시체 칸에 못 들어갑니다. 루팅 상자는 `SupplyCrateMenu`에서 막았고(편집자 제외), 창고 격자(`StashSlot`)는 허용합니다. `LoadoutSlots.blockedClick`이 커서의 핸드폰을 창 밖으로 버리기(-999)와 칸 위 THROW를 막습니다.
- 장비 상태: `LoadoutState.PHONE=4`, `equipment` 크기 `EQUIPMENT_SLOTS=5`. 예전 저장은 4칸이라 `load`에서 NBT의 `Size`를 5 이상으로 올려 읽습니다. `LoadoutSlots.phone` 슬롯(왼손 오른쪽, `LoadoutPanel` 라벨 `phone`). `LoadoutInventory.insert`는 핸드폰을 빈 핸드폰 칸에만 넣습니다(줍기·정리·창고 Shift+클릭이 이 경로). 사망: `LoadoutEvents.clonePlayer`가 PHONE을 옮기고 `CorpseDeath`가 PHONE을 시체·드롭·초기화에서 뺍니다.
- 클라이언트 `client/PhoneClient`: 키 `PHONE`(기본 ↑), `MESSENGER`(기본 Enter, 둘 다 IN_GAME). 든 상태(`raised`)에서는 커서를 풀고(`releaseMouse`), 마우스 누름·휠·상호작용 키를 막으며, 방향키는 `InputEvent.Key`로 선택을 옮깁니다. 달리기·핸드폰 없음·다른 화면 열림이면 내려갑니다. Esc는 `ScreenEvent.Opening`에서 `PauseScreen`을 취소하고 내립니다. 채팅 키로 여는 `ChatScreen`(정확히 그 클래스, 명령 키가 안 눌림)은 `setNewScreen`으로 메신저로 바꿉니다. `CHAT_PANEL` 오버레이는 `ChatScreen`이 열렸을 때만 그립니다. 앱 목록은 `PhoneClient.App` enum(지금은 MESSENGER 하나, 3열 4행 격자)이라 앱을 늘릴 때 여기에 추가하면 됩니다.
- HUD: `registerAboveAll("tactical_phone")`. 3D 모델을 화면 공간에 그리고(`PhoneRender.phone`), 화면판 위에 90×160 캔버스 단위로 첫 화면(상태줄·제목·앱 격자·조작 안내)을 그립니다. 화면판 크기는 `PhoneShape.SCREEN_W/H`(36×64 텍셀)라 모델과 페이지가 정확히 겹칩니다.
- 메신저 `client/MessengerScreen`: 10틱 동안 HUD 위치에서 가운데로 오며 -90° 돌고(가로), 플레이어 스킨 팔 두 개(`PhoneRender.arm`, `PlayerModel.leftArm/rightArm`을 위치 초기화 후 화면 공간에 그림)가 아래에서 올라와 양옆 베젤을 잡습니다. 끝나면 입력바(`EditBox`)와 전송 버튼이 나옵니다. 열려 있는 동안 1인칭 손은 `RenderHandEvent`로 숨깁니다. 이 잡기·돌리기 동작은 간단한 보간이라, Codex가 모션을 다듬을 때 바꿔도 됩니다(진행값 `progress`, 회전 `roll`, 기울기 `tilt`).
- 채팅 기록 `client/PhoneMessages`: `ClientChatReceivedEvent`에서 플레이어 대화는 기록하고 취소(기본 채팅창으로 안 감), 시스템 메시지(액션바 제외)는 기록만 하고 그대로 둡니다. 300줄까지, 접속 종료 시 비웁니다. 서버는 바뀐 게 없고, '핸드폰 가진 사람만 본다'는 클라이언트에서만 막습니다.
- 모델 `client/PhoneShape`·`PhoneModel`, 아틀라스 `tools/GeneratePhoneAtlas.java`(192×192 텍셀, ×2 저장). 아이콘 `textures/gui/phone/message.png`는 사용자 `resource/Icons/Phone/RemoveBG/Message.png`를 32×32로 줄인 것입니다.
- 등록 클래스는 `PhoneClient.PhoneRegistration`(`phoneKeys`, `phoneOverlay`)입니다. 처음에 `Registration.keys/overlay`로 지었더니 `LoadoutClient.Registration`과 Forge 래퍼 이름(`__Registration_overlay_...`)이 겹쳐 시작 시 "Overlay already registered"로 튕겼습니다. 구독자를 추가하면 `tools/checks/EventSubscriberNamesCheck.java`를 돌려 주세요.
- 2차 수정(사용자 테스트 후): 달리기로 내릴 때도 `lower()`로 커서를 다시 잡고, 달리는 중엔 `raise()`를 거부합니다. 명령 키는 `client/CommandLineScreen`(ChatScreen 하위, `input.setFilter(s→"/"로 시작)`, `handleChatInput`이 "/" 아닌 입력 무시)을 엽니다. 페이지 z는 `PhoneRender.pageZ` = 화면판 앞(HD+1.2텍셀)과 범퍼 앞(HD+1.8) 사이(HD+1.5)라 깊이 테스트로 범퍼가 페이지 모서리를 가립니다. 글자는 모서리 밖으로(HUD `CORNER_X`=14 캔버스 단위, 메신저 `cornerX()`=3.5텍셀). `client/ImeControl`이 JNA로 imm32를 불러 IME_CMODE_NATIVE(한글) 비트를 끕니다(메신저·명령어줄 `removed()`에서, 실패하면 조용히 비활성). `PhoneMessages`는 시스템 메시지를 더 이상 기록하지 않습니다.
- 확인하지 못한 것: 실제 게임 화면(팔 위치·크기, HUD 크기, 커서 해제 동작). 모델은 소프트웨어 미리보기로만 봤습니다.

## 2-8. 분대 관리·연락처 (게임에 적용됨, 규약 34)

- 서버 `social/SocialData`(SavedData `minecrafteft_social`, 오버월드): 이름 기억(`Names`), 상호 연락처(`Contacts`), 받은 연락처 요청(`ContactRequests`, 받는 사람 → 보낸 사람들), 받은 분대 초대(`SquadInvites`), 분대(`Squads`: Leader + Members, 최대 `SQUAD_MAX`=4). 분대는 초대 수락 시 초대한 사람을 분대장으로 만들어지고, 2명 미만이 되면 해체, 분대장이 떠나면 남은 첫 사람이 이어받습니다. 서로 요청하면 바로 연락처가 됩니다. 변경이 있을 때마다 모든 접속자에게 `SocialSyncPacket`을 다시 보냅니다(인원이 적다는 가정).
- 패킷: `SocialActionPacket`(id 17, C→S; 요청·수락·거절·삭제·초대·초대 수락/거절·위임·추방, 추방 대상이 자기 자신이면 탈퇴), `SocialSyncPacket`(id 18, S→C; 분대 여부·분대장·분대원·연락처·요청·초대, 초대 항목의 `size`는 상대 분대 인원). 알림은 액션바(`social.minecrafteft.*`). 접속·종료 시 `social/SocialEvents`가 다시 보냅니다.
- 클라이언트 `client/SocialClient`: 받은 상태 보관. 매 틱 시선 128블록 안의 분대원 경계 상자와 블록 충돌(`level.clip`, COLLIDER)을 보고 조준한 분대원 하나를 고릅니다. 그 플레이어에 클라이언트 쪽 `setGlowingTag(true)`로 외곽선을 켜고(매 틱 다시 켬), `RenderNameTagEvent`로 그 플레이어만 이름을 ALLOW, 나머지 플레이어는 DENY합니다. `offlineLan`: 내장 서버가 시작될 때 계정이 legacy(오프라인)면 `setUsesAuthentication(false)` — 테스트용 두 번째 프로필이 LAN 월드에 들어오게 하려는 것입니다.
- 앱 화면: 메신저의 가로 전환·양손·페이지 틀을 `client/PhoneAppScreen`(추상)으로 뺐고, `MessengerScreen`·`SquadScreen`·`ContactsScreen`이 상속합니다. 버튼 3개 바(`bar`/`barButton`), 사람 줄(`personRow`), 확인 팝업(`confirmBox`/`confirmHit`)이 공통입니다. Esc는 팝업 → 모드 → 첫 화면 순으로 닫힙니다. `PhoneClient.returnFromMessenger`는 `returnFromApp`으로 이름이 바뀌었고, `App` enum에 SQUAD·CONTACTS와 배지 수(`badge()`)가 들어갔습니다. 아이콘 `textures/gui/phone/squad.png`·`contact.png`는 사용자 아이콘을 메신저와 같은 영역으로 32×32 축소했습니다.
- 두 번째 프로필: `tools/Start-YsmClient.ps1`에 선택 매개변수 `-GameDir`(기본 run-ysm), `-Username`(기본 Dev), `-Uuid`(기본 기존 값)를 추가했습니다(기본 동작 동일). `tools/Start-SecondClient.ps1`은 `run-ysm\mods\minecrafteft-test.jar`를 그대로 써서 `run-ysm-2`에 Dev2(오프라인 UUID v3)로 띄웁니다. 처음 한 번만 `run-ysm\options.txt`를 복사합니다.
- 확인하지 못한 것: 실제 두 클라이언트 접속, 외곽선이 서버의 엔티티 플래그 갱신(웅크리기 등)에 덮였다가 다음 틱에 돌아오는 깜빡임 정도, 작은 GUI 배율에서 버튼 글자 크기.

## 2-9. F키 = 왼손 핸드폰 보이기 토글 (게임에 적용됨, 규약 변경 없음 34)

- 핸드폰은 바닐라 왼손(인벤토리 40번)에 상주합니다. `LoadoutPanel`은 `slots.offhand`를 예전 왼손 자리에 라벨 `phone`(키 표시 F)으로 그리고, 핫바의 F칸도 그대로 왼손을 보여 줍니다. `LoadoutRules.offhand` = 빈 칸 또는 핸드폰, 핫바 4~9번 규칙은 `LoadoutRules.utility`. `LoadoutInventory.insert`는 핸드폰을 빈 왼손에 넣고, Shift+클릭 대상도 `loadout.offhand`입니다.
- 손에 보이는지 여부는 아이템 NBT `Raised`(`PhoneItem.raised/setRaised`)입니다. 바닐라 장비 동기화로 다른 클라이언트에도 전달되고, `Ai2ItemRenderer`의 핸드폰 분기는 1인칭·3인칭 손 표시에서 `Raised`가 없으면 아무것도 그리지 않습니다. NBT가 바뀌면 바닐라 들기 애니메이션이 납니다.
- F: 바닐라 클라이언트가 보내는 SWAP_ITEM_WITH_OFFHAND를 서버의 `LoadoutEvents.phoneOffhandSwap`(`LivingSwapItemsEvent.Hands`)에서 취소하고 `LoadoutInventory.togglePhone`이 `Raised`를 켜고 끕니다(새 패킷 없음). 주 손이 무기거나 치료 중이면 켜지 않고 액션바 안내.
- 자동 내림: 매 틱 `normalize`에서 `Raised`인데 주 손이 `LoadoutRules.weapon`이거나 `MedikitItem`/`InjectorItem` 사용 중이면 `Raised`만 끕니다(다시 켜는 건 F뿐). 달리기는 해당 없음. 접속 종료 시 `lowerOnLogout`.
- 사망: `beforeDeath`(HIGHEST)의 `stowPhone`이 왼손 핸드폰을 `LoadoutState.PHONE` 칸으로 옮겨 기존 보존 경로(`CorpseDeath` 제외, `clonePlayer` 복사)를 타고, 부활 후 `normalize`가 다시 왼손으로 옮깁니다. 예전 저장에서 PHONE 칸에 있던 핸드폰도 같은 경로로 왼손으로 옮겨집니다. 인벤토리에서 칸 위 F(SWAP 40)는 `LoadoutSlots.blockedClick`이 항상 막고, 시체 왼손 칸에는 핸드폰이 못 들어갑니다.
- 주의: 1.20.1의 `ItemStack.removeTagKey`는 태그가 비면 태그 자체를 null로 만듭니다. 처음에 그 뒤 `getTag().isEmpty()`를 불러 F로 내리기·무기 들기 때 서버가 NPE로 튕겼습니다(수정됨).
- 1인칭 각도: `firstperson_lefthand` 회전 [-15,-12,0] — 똑바로 세우고 윗부분만 15° 뒤로, 화면은 원근 보정으로 12° 플레이어 쪽(왼손은 바닐라가 Y·Z 부호를 뒤집음). `thirdperson_lefthand`는 오른손과 같은 값.
- ↑(HUD)나 메신저 바로 열기로 화면용 핸드폰을 띄우면 `PhoneClient.lowerHeldPhone`이 바닐라 SWAP 액션을 보내 왼손 핸드폰을 내립니다(서버 `togglePhone`).
- HUD(↑)는 원래 규칙 그대로(달리기·다른 화면이면 내림)이고 `hasPhone()`은 칸 또는 왼손의 핸드폰을 봅니다. HUD 크기만 `layout`에서 texel = min(가로×0.22/48, 세로×0.73/93), 오른쪽 4·아래 3 여백으로 키웠습니다.
- 1인칭 왼손 모양은 `models/item/tactical_phone.json`의 `firstperson_lefthand` 표시 변환을 그대로 씁니다. 게임에서 보고 각도·위치 조정이 필요할 수 있습니다.
- 분대: `SocialData.disconnected`가 접속 종료 시 분대 탈퇴와 그 사람이 보낸 분대 초대 삭제를 하고 남은 분대원에게 알립니다.

## 2-10. 전술 핸드폰(소프 에디션) (게임에 적용됨, 규약 변경 없음 34)
- 이름은 '소포'가 아니라 '소프'다. 아이템 ID는 `soppo_phone` 그대로다. 이름색은 `PhoneItem.getName`에서 연분홍 0xFFB3C8을 입힌다.
- 범퍼 ㄱ자(두 핸드폰 공통, `PhoneShape.build`)
  - 범퍼마다 세 덩어리로 나뉜다. 뒷블록은 z가 HD+0.4까지로, 화면판(HD+1.2) 아래에 묻힌다.
  - 옆팔은 바깥에서 화면 옆선까지 범퍼 전체 높이이고, 나사가 있는 `BUMPER`를 쓴다.
  - 윗팔은 화면 위·아래선 바깥, z HD+1.65로 옆팔보다 살짝 낮고, 나사 없는 `BUMPER_PLAIN`(두 아틀라스 모두 160,10)을 쓴다.
  - 두 팔이 겹치는 곳은 앞면 높이가 달라서 z-fighting이 없다.
- 범퍼 갱신(두 핸드폰 공통): 위의 세 덩어리 방식은 버렸다. 갈라져 보였기 때문이다.
  - 지금은 `FacetMesh.prism`(다각형 각기둥, 가장자리 경사, 귀 자르기 방식의 뚜껑)으로 범퍼마다 두 층을 쌓는다. 뒷층은 사각 블록(z -HD-1..HD+0.4)이고, 앞층은 ㄱ자(..HD+1.8)다.
  - 두 층의 텍셀 원점을 같게 둬서 이음매가 없다. 원점은 바깥 모서리 칸 중심이라 나사도 거기 찍힌다.
  - `BUMPER_PLAIN`은 없앴다.
- 화면 재조정
  - 앞면 개구부는 `FRAME_W/H` 40x68이고, 범퍼 안쪽 선이 여기에 맞는다. 화면판 `SCREEN_W/H`는 39x67이고, 캔버스는 94x161이다.
  - 둘 사이 반 텍셀 틈은 아틀라스 앞면 링 바깥 텍셀(x 3·42, y 7·74)을 검게 칠해 만든다.
  - 앱 화면 배율은 `min(width*.62/86, height*.5/50)`, 최대 3.4다.
- 페이지 영역: `PhoneShape.PAGE_W/H` 36x64. HUD 홈(`Layout.screenLeft/Top/unit`, 캔버스 90x160, `GRID_X` 3)과 앱 화면(`sx/sy/sw/sh`, `cornerX` 1텍셀)이 모두 이 영역을 쓴다. 아틀라스 화면 영역(40x68)은 바깥 2텍셀을 검은 유리로 칠하고, 안쪽 36x64에 기존 디자인을 그린다.
- 화면 UI 테마 `PhoneTheme`
  - 색 역할을 레코드로 정의하고 `TACTICAL`/`SOPPO` 두 벌을 둔다. `current()`는 `PhoneClient.model()`로 고른다.
  - 장식 함수: `background`(소프: 주사선), `header`(전술: 청록 선 / 소프: 검은 빗금과 체크 줄), `checker`, `hazard`, `homeWatermark`.
  - 적용 범위: `PhoneClient.home/statusRow`, 그리고 `PhoneAppScreen`의 `theme` 필드(매 프레임 갱신)를 통해 메신저·분대·연락처가 이 테마를 쓴다. 예전 색 상수(TEXT/DIM/MINT/...)는 없앴다.
  - 소프 아틀라스의 화면은 `offScreen`(꺼진 검은 유리와 반사광)이다. 예전에 켜진 화면을 그리던 `screen`은 참고용으로 남겨 두었다.
- 아이콘·로고
  - `tools/make_phone_icons.py`가 `resource/Icons/Phone/*_bg.png`에서 아이콘 테두리 사각형을 잘라내고(바깥 흰색은 투명), 128x128로 `textures/gui/phone/{message,squad,contact}[_soppo].png`를 만든다. 로고는 `resource/ARteam.png`를 장밋빛으로 물들여 `arteam_soppo.png`(256x79)로 만든다.
  - 그리기는 `PhoneTheme.image`가 맡는다. 처음 그릴 때 텍스처 필터를 선형(`setFilter(true,false)`)으로 바꾸고 블렌드를 켠다. 아이콘 경로는 `App.icon(theme)`가 고른다.
- 키링 회전: `PhoneModel`이 (PIVOT_X, PIVOT_Y, CHARM_Z)를 축으로 돌린다. 예전에는 z=0을 축으로 X회전을 해서 끈이 돌기에서 떨어졌다.
- (이전 기록) 화면: `SCREEN_W/H` 40x68, 아틀라스 화면 영역 0,84,40,68, 화면 테두리 영역 44,84. HUD 캔버스는 94x160(`GRID_X` 5, `CORNER_X` 4)이고, 앱 화면 `cornerX`는 1.5텍셀이다.
- 글자: `PhoneClient.text(...,maxWidth)`가 배율을 실제 픽셀 정수배로 맞추고(ASCII가 아니면 짝수배), 시작 위치도 픽셀에 맞춘다. 회전된 pose에서는 그대로 그린다. `PhoneAppScreen.button`도 이 함수를 쓴다.
- 키링 구조
  - 고정부 `PhoneShape.lug()`: 범퍼 앞 고리 돌기.
  - 흔들리는 부분: `hanger()`(끈 + 37° 기운 토러스 링)와 `charm()`. 축은 `PIVOT_X/Y`다.
  - 링의 아래쪽 끝이 구멍 중심(`HOLE_Y`, 텍스처 11/224)을 앞뒤로 지나간다.
  - 키링은 `RenderType.text`(확산광 없음)로 앞뒤 두 번 그린다.
- `PhoneItem.Model {TACTICAL, SOPPO}`: 생성자로 종류를 정하고, `ModContent.SOPPO_PHONE`(`soppo_phone`)으로 등록했다. 판정은 모두 `PhoneItem.is`(instanceof)를 거치므로 장비칸, F 토글, 사망 보존이 그대로 적용된다.
- 외형
  - 아틀라스: `tools/GenerateSoppoPhoneAtlas.java`가 `soppo_phone_atlas.png`를 만든다. 영역은 전술 핸드폰과 같고 텍셀당 2픽셀(384px)이라 글자를 반 텍셀 단위로 찍는다. 링(150,10)과 줄(156,10) 영역을 추가했다.
  - 키링: `tools/generate_soppo_charm.py`가 `resource/Phone/SoppoPhone/Soppo_Chibi.png`로 `soppo_phone_charm.png`를 만든다. 흰 테두리를 두르고, 고리 탭은 가로 80% 위치에 둔다.
  - `PhoneShape.ring/cord/charm`: 왼쪽 위 범퍼 앞쪽에 링을 달고, 줄 5텍셀 아래에 34텍셀 폭의 키링 사각형 하나를 단다.
- 렌더: `PhoneModel.render(...,model,hang)`이 키링을 링 중심 기준으로 `hang`도만큼 돌린다. 화면 렌더(`PhoneRender.phone`)는 Y를 뒤집기 때문에 `hang=roll`을 넘겨야 가로 화면에서도 키링이 아래로 늘어진다. 어떤 모델을 그릴지는 `PhoneClient.model()`이 정한다(왼손 핸드폰 우선, 없으면 PHONE 칸). 인벤토리 아이콘은 키링 몫만큼 작게 그리고 오른쪽으로 옮겼다.
- 흔들림 `KeyringSway`
  - 플레이어마다 매 틱 감쇠 진자를 계산한다. 축은 옆 흔들림(`side`, Z축)과 앞뒤 흔들림(`depth`, X축)이다. 입력은 수평 가속(플레이어 기준 오른쪽·앞), 시선 회전량, 수직 가속이고, 렌더 시 걷기 애니메이션 기반 흔들림을 더한다.
  - 3인칭은 `RenderPlayerEvent.Pre/Post`로 지금 그리는 플레이어(`drawing`)를 잡아 손 아이템 렌더에 넘기고, 1인칭과 화면용 핸드폰은 로컬 플레이어를 쓴다. 화면용 핸드폰은 Y가 뒤집혀 있어 각도 부호를 반대로 넘긴다.
  - 세기는 상수 `SPRING`·`DAMPING`·`PUSH`·`TURN`·`STEP`으로 조절한다.
  - YSM이 플레이어 렌더를 대신하면 Pre 이벤트가 안 와서 3인칭에서 흔들리지 않을 수 있다.
- F 수정: `PhoneClient.key`는 화면용 핸드폰이 떠 있을 때 F(swap 키)가 눌리고 왼손 핸드폰이 내려져 있으면 `lower()`를 호출한다. 서버 쪽 토글은 vanilla 패킷 그대로다.

## 2-11. 폴더블 핸드폰 2종(전술·소프) + 펼친 화면 UI + 기본 핸드폰 액정 끄기 (게임에 적용됨, 규약 변경 없음 34)

### Codex에게: 모션 작업에 필요한 것
- 사용자가 정한 형태
  - 아이템은 늘 접힌 모습이다. 인벤토리, 손, 땅, 우측 하단 화면용 핸드폰이 모두 해당한다.
  - 접은 상태에서 경첩은 왼쪽이고, 커버는 오른쪽에서 왼쪽으로 열린다(사용자가 여러 번 강조함).
  - 펼친 모습은 두 손 앱 화면에서만 보인다. 바 핸드폰과 같이 roll -90으로 돌려 안테나가 좌측 상단을 향한다(사용자 지정). 이때 경첩은 뒤쪽 반쪽 아래 가장자리(화면 가운데 가로선)에 있고, 커버 반쪽은 아래로 펼쳐진다.
- 접힘 각도는 숫자 하나(도)로만 움직인다. 0 = 접힘, 180 = 완전히 펼침.
  - 모델: `PhoneModel.render(pose,buffers,light,model,hang,depth,fold)`.
  - 화면 공간: `PhoneRender.phone(g,cx,cy,z,width,length,roll,fold)`.
  - 인자가 그보다 적은 예전 호출은 fold=0이다.
- 지금 각도를 정하는 곳
  - `PhoneAppScreen.render`: `PhoneRender.phone(g,cx,cy,z,ty,tx,-90+roll,fold?180:0)`. 들어 올리는 내내 180이다. 펴지는 모션은 없다.
    - 페이지는 다 펼쳐진 상태를 기준으로 그린다. 펴지는 도중 페이지를 숨길지는 모션 쪽에서 정해 주세요.
  - `Ai2ItemRenderer`, `PhoneClient.drawHome`: 0이다.
- 회전 구조
  - 뒤쪽 반쪽(`foldBack`)은 고정이다.
  - 앞쪽 반쪽(`foldFront`, 커버 화면·소프 키링 포함)은 경첩 축 (`HINGE_X`=-HW, `HINGE_Z`=-0.5텍셀)을 기준으로 `YP(-fold)` 돈다.
  - 경첩 배럴(`hinge`)은 `YP(-fold/2)` 돈다.
  - 펼칠수록 `-HINGE_X*fold/180`(오른쪽)만큼 옮겨 가운데를 지킨다.
  - roll -90이면 모델 +x가 가로 화면의 위쪽, 모델 +y가 왼쪽이다. 그래서 뒤쪽 반쪽의 오른쪽 위 안테나가 좌측 상단에 오고, 커버는 아래로 펼쳐진다.
  - 소프 키링은 커버 반쪽을 따라 돌고, fold>90이면 `hang` 부호를 뒤집는다.
- 손: 가로 폭(84텍셀)이 바 핸드폰과 같아서 손 위치는 바 핸드폰 그대로(40)다. `hands(...,spread)` 오버로드는 남아 있지만 지금은 쓰지 않는다.
- 판정: `PhoneItem.Model`의 `soppo`/`fold` 속성으로 한다.
  - 종류는 TACTICAL·SOPPO·FOLD·SOPPO_FOLD이고, ID는 `tactical_phone`·`soppo_phone`·`fold_phone`·`soppo_fold_phone`이다.
  - 기능은 모두 같다(`PhoneItem.is`).

### 모양(Claude)
- 아틀라스(두 생성기가 같은 영역을 쓴다)
  - 꺼진 화면 0,84,40,68. 기본 전술 핸드폰도 이제 꺼진 검은 유리다.
  - 안쪽 화면 50,84,92,82: 왼쪽 46은 앞쪽 반쪽, 오른쪽 46은 뒤쪽 반쪽이다. 반사광이 이어지고, 가운데에 접힘 자국이 있다.
  - 안쪽 베젤 142,84,46,82.
  - 경첩 배럴 178,0,10,82: 둘레 10, 길이 82. 범퍼 높이인 12텍셀 끝은 범퍼 색이고, 마디 이음매는 y 12·33·48·69다. 소프는 가운데 마디가 빨강이다.
- `PhoneShape`
  - `foldFront`/`foldBack`은 접힌 상태 좌표로 만든다. 두께는 9텍셀이고, 커버 화면은 기존 SCREEN이다.
  - 범퍼(앞쪽 반쪽은 ㄱ자 포함)는 x 양수(오른쪽) 두 모서리에 있다. 안테나(오른쪽 위)와 긴 키는 뒤쪽 반쪽, 짧은 키 두 개는 앞쪽 반쪽에 있다.
  - 소프 키링은 경첩 배럴 위 모서리에서 왼쪽(-x)으로 뻗은 붉은 고리(`foldArm()`) 끝에 단다(사용자 요청: 고리 끝이 왼쪽으로 뻗을 것).
    - `PhoneModel.foldable`은 앞쪽 반쪽 회전 안에서 `foldArm()`을 그린다. 이어서 키링(`hanger`·`charm`)을 `FOLD_LUG_DX/DY/DZ`(-6.6, +5, -2.6텍셀)만큼 평행 이동해 그린다. 그래서 축이 고리 끝(몸체 왼쪽 7텍셀, 위에서 3텍셀, 깊이 4.6텍셀)에 온다.
    - 키링 판이 깊이 4.6에 있어 경첩(최대 z 4)보다 살짝 앞이다.
    - `keyring()`은 이제 고리(`lug`)를 그리지 않는다. 바 소프 핸드폰은 호출하는 쪽에서 `lug()`를 그린다.
    - 키링의 중력 처리(`keyring(...,fold)`)는 Codex가 고친 그대로다. 평행 이동만 더했으므로 영향이 없다.
  - `hinge()`: 축 바깥(-x) 반원통, 반지름 4.5텍셀로 앞뒷면과 높이가 같다. 12면이고 길이 방향 텍셀은 1:1이다.
  - 안쪽 화면판은 0.3텍셀이고, 펼치면 `FOLD_SCREEN_Z` 평면에 놓인다.
  - 페이지는 펼친 상태에서 `FOLD_PAGE_H`(72, 가로 화면 기준 가로) x `FOLD_PAGE_W`(84, 세로)다. 몸체는 84x94다.

### 펼친 화면 UI(Claude)
- `PhoneAppScreen`, `fold()`가 참일 때
  - 전체 페이지는 `fullX/fullY/fullW/fullH`다. 높이 한도는 0.8이다.
  - 왼쪽 앱 사이드바 폭은 `rail()`=max(24px, 10.5텍셀)이다. 앱은 `sx`=fullX+rail, `sw`=fullW-rail 영역에 그려지고, `sy/sh`는 전체다. 앱 코드는 그대로다.
  - 사용자가 탭 줄보다 사이드바를 더 좋아해서 되돌렸다.
  - `foldChrome`이 그리는 것:
    - 가로 접힘선(앱 영역)
    - 사이드바 바탕과 구분선
    - 아이콘 3개(열린 앱 테두리, 마우스 올림 강조, 배지, 소프는 시안 불꽃)
    - 아래 장식(전술은 브래킷과 TAC, 소프는 별·체크·빗금)
- 사이드바 클릭: 각 앱 `mouseClicked` 첫머리의 `railClicked`가 판정하고, `PhoneClient.switchTo(app)`로 전환한다.
  - 이때 home shown을 -10으로 넘겨, 새 화면이 들어 올림 끝 상태에서 시작한다.
- 바 핸드폰 두 종의 앱 화면은 그대로다.

## 2-12. 폴더블 펼친 화면 화살표 조작 (게임에 적용됨, 규약 변경 없음 34)
- 작업 기준: Codex가 고친 `PhoneAppScreen`(패널 크기 계산, `motion.held/lower(fold)`, `renderDisplay`의 밝기)과 `PhoneModel.keyring(...,fold)` 위에 더했다. 그 코드는 바꾸지 않았다.
- `PhoneAppScreen`
  - 포커스: 폴더블은 `railFocus`(처음 true)로 시작한다. `appFocused()`는 바 핸드폰이면 늘 true다.
  - 진입·이탈: `focusApp/focusRail`이 앱의 `onFocusApp/onFocusRail`을 부른다. 앱 안에서 맨 왼쪽 버튼에서 왼쪽을 누르면 `leftEdge()`로 사이드바로 돌아간다.
  - 키 처리
    - ESC: `back()`(팝업·모드 닫기) → 앱 포커스면 사이드바 → 사이드바면 `onClose`(내리기).
    - 사이드바 포커스에서는 `railKey`가 받는다. 위/아래는 `PhoneClient.switchTo`로 앱을 바꾸고(새 화면도 사이드바 포커스로 시작), 오른쪽·Enter는 앱으로 들어가고, 왼쪽은 내린다.
  - 사이드바 그림: 열린 앱 테두리는 사이드바 포커스면 `theme.railFocus()`(소프 시안 / 전술 0xFF6FC3E8), 앱 포커스면 `cellFrame`이다.
  - `railClicked`: 다른 앱이면 전환하고, 열린 앱이면 포커스를 토글한다. 사이드바 포커스에서 앱 영역을 클릭하면 앱 포커스로 들어간다. 각 앱 `mouseClicked`는 그 뒤 `appFocused()`가 아니면 무시한다.
  - 공용 위젯 강조: `keyBar`(하단 버튼)와 `keyConfirm`(확인 창 0 확인 / 1 취소)은 테두리(`cellFrame`)와 hover로 그린다. `follow()`는 키보드로 고른 줄이 화면에 보이게 스크롤을 맞춘다.
- 메신저: Enter 단축키·채팅 키로 열면 `PhoneClient.messenger()`가 `typing()`으로 앱 포커스부터 시작한다(홈에서 메신저를 골라 Enter를 눌러도 같음). `onFocusApp`이 입력창에 포커스를 준다. 커서가 0일 때 왼쪽을 누르면 사이드바로 간다. 위/아래는 스크롤한다. 사이드바 포커스에서는 `charTyped`를 막는다.
- 분대(`SquadScreen`)
  - `onList`, `barSel`, `rowSel`, `btnSel`로 선택 위치를 기억한다. 클릭 처리는 `pressBar`·`pickRow`·`confirm`으로 나눠 마우스와 키보드가 같이 쓴다.
  - 하단 버튼 Enter로 모드에 들어가면 목록 첫 줄로 내려간다. 목록 맨 아래에서 아래를 누르면 버튼으로 돌아간다.
- 연락처(`ContactsScreen`)
  - `foldKey`가 처리한다. 버튼·목록·초대 메뉴(`menuKey`)·삭제 확인을 다룬다.
  - '연락처 추가'에서는 `rowSel` -1이 검색창이고, 처리하지 않은 키(문자, 커서 이동, Enter로 입력값 신청)는 기존대로 검색창으로 간다.
- 바 핸드폰은 동작이 그대로다(키보드 강조 없음).

## 2-13. 캐릭터 레벨 경험치·스킬 탭 레벨 영역·버튼 길게 누르기 (게임에 적용됨, 규약 변경 없음 34)
- `profile/PlayerLevel` (서버·클라이언트 공용)
  - 테스트 값은 `STEP`=10,000(레벨당), `KILL`=100이다. 레벨 L의 시작 누적값은 (L-1)*STEP이다.
  - 레벨마다 필요량을 다르게 하려면 `start/next/of`를 표 기반으로 바꾸면 된다. 지금은 일정 간격 공식이다.
  - `settle(level,xp)`가 저장값을 맞춘다: 경험치가 부족하면 레벨 시작값으로 올리고, 경험치가 넘치면 레벨을 올린다.
- `ProfileData`
  - `player()`가 매번 `settle`을 적용한다. `experience(player,amount)`로 경험치를 더한다.
  - 크리에이티브 `level(±1)`은 경험치를 새 레벨의 시작값으로 맞춘다.
  - 군번줄 등 다른 기능이 읽는 `Level` 키는 그대로다.
- `ProfileEvents.death`: 피해 원인 엔티티가 서버 플레이어면 처치 경험치를 주고 동기화한다(자기 자신, 갑옷 거치대, FakePlayer 제외). 새 `@SubscribeEvent`는 없다.
- `SkillsView`
  - 맨 위 `STRIP`(44) 영역은 스크롤 밖에 고정된다. 카드 시서·스크롤바·클릭은 `y+TOP`부터다.
  - 영역 구성: 엠블럼(`ProfileView.emblem`), `%02d` 레벨, 게이지와 그 위아래 수치.
  - 크리에이티브 −/+는 `Button(skill=null)`이고 `ProfileLevelPacket`을 보낸다.
  - `draw`에 마우스 좌표 인자가 추가됐다(`LoadoutScreen`에서 넘김).
- `HoldRepeat`: 처음 한 번 실행하고, 0.4초 뒤부터 110→55→25ms 간격으로 반복한다. GLFW로 왼쪽 버튼 상태를 직접 확인하고, 커서가 버튼 밖이면 멈춘다. 스킬 레벨, 캐릭터 레벨(스킬 탭), 종합정보 레벨 버튼에 적용했다.

## 2-14. 마킹된 군번줄(소프) (게임에 적용됨, 규약 변경 없음 34)
- 아이템
  - `inventory/SoppoDogtagItem`이 `DogtagItem`을 상속한다. 이를 위해 `DogtagItem`의 `final`만 뺐다.
  - `instanceof DogtagItem`으로 처리하는 군번줄 칸·시체·세부 정보·1인칭(`Ai2FirstPersonRenderer.renderDogtag`)이 그대로 동작한다.
  - 등록: `ModContent.SOPPO_DOGTAG`(`soppo_dogtag`). 렌더러는 `Ai2ItemRenderer`다.
- 모양: `client/SoppoDogtagShape`(순수 JOML, 1텍셀=1/128블록). 원점은 체인 꼭대기다.
  - `chain()`: 꼭대기 반원과 두 가닥, 길이 `DROP`=50텍셀.
  - `pieces()`: 매달린 조각 목록 `Piece(mesh,x,y,z,tilt,side,depth)`. 앞 태그, 뒤 태그(짧은 체인), 가스통(짧은 체인), 빨간 끈(왼쪽 가닥).
  - 태그는 `tag()`로 만든다. 모두 `FacetMesh.box`(새로 추가한 축 정렬 상자) 블록이다. 계단식 판(`PLATE_STEPS`), 양각 글자 블록(`emboss`, 아틀라스 글자 위치와 같은 3×5 글꼴), 사각 아일렛, 사일런서 두 단(`ring`: 바깥 `OUTER`→`OPEN` 깊이 ±2.1, 립 `OPEN`→`LIP_OPEN` 깊이 ±1.6).
  - 계단 윤곽 `{inset,height}` 배열은 아틀라스 생성기(`OUTER/OPEN/LIP_OPEN`)와 같아야 한다. 한쪽을 바꾸면 다른 쪽도 고친다.
  - 체인은 강철 구슬 블록(`bead`)과 어두운 연결 블록(`link`, 아틀라스 126,0)이 번갈아 있다. 가스통 몸통·계기판·끈은 둥근 형상을 그대로 둔다.
  - 앞면 아틀라스는 양각 글자의 그림자만 그린다. 글자 위치를 바꾸면 `pieces()`의 줄 위치와 아틀라스를 같이 고쳐야 한다.
- 그리기: `client/SoppoDogtagModel.render(pose,buffers,light,side,depth)`
  - 전체를 side(Z축)·depth(X축)로 돌린 뒤 체인을 그린다.
  - 조각마다 (x,y,z)로 옮기고 `tilt + side×piece.side`, `depth×piece.depth`만큼 더 돌린다.
  - 각도는 `KeyringSway.angles`에서 받는다. 1인칭 들기는 `ItemDisplayContext.NONE`으로 들어온다.
  - `icon()`은 인벤토리 칸 구도다.
- 블록 안 배치: 기본 인식표 JSON처럼 체인 꼭대기를 블록 위쪽(y≈.97)에 둔다. 그래서 Codex의 1인칭 들기(`scale .38`, `translate -.47`)와 아이템 JSON 표시값을 그대로 쓴다.
- Codex에게: 1인칭 들기 모션을 고칠 때 이 모델은 `KeyringSway` 흔들림을 자체로 더한다. 별도 손 흔들림과 겹치면 각도를 줄이면 된다.

## 2-15. 장비 탭 재배치 + 인식표·핸드폰 외형 해금 (게임에 적용됨, 규약 34 → 35)
- 배치: `LoadoutPanel.drawEquipment`(장비 탭 전용). 건강상태 탭은 기존 `drawRenewed` 경로를 그대로 쓴다(사용자 요청: 건강 탭은 건드리지 않음).
  - 패널 좌표: 주무기1 (12,4,144×70), 주무기2 (12,80,144×68), 보조 (12,154,86×44), 근접 (104,154,52×44), 인식표 (12,204,69×63), 핸드폰 (87,204,69×63).
  - 캐릭터 (162,4,96×166), 방어구 (262, 4+42i, 38×40), 바이탈 (162,176,138×92).
  - 장비 탭에서는 오른쪽 주머니 영역의 핸드폰을 그리지 않고 가방 영역을 44 올린다(`bagShift/toggleTop/bagTop`). 건강 탭·창고(비갱신 배치)는 그대로다.
  - `fixed(...,reserve)`: 오른쪽 위 버튼 자리만큼 라벨을 줄인다. 키 표시는 오른쪽 끝에 두고, 버튼은 `swapX`가 키 표시 왼쪽(키가 없으면 오른쪽 끝)에 놓는다.
  - 키 표시 글자는 상자 안에서 가로·세로 가운데 정렬이다(대문자 높이 7픽셀 기준).
  - 스크롤 영역 잘라내기(`SkillsView`, `SkinPicker`)는 윗변을 내림 처리한다. 올림하면 첫 줄 윗테두리가 잘린다.
- 해금 데이터: `profile/SkinUnlocks`. 프로필 행(`ProfileData`)에 `Skins{Dogtag,Phone}` id 목록과 `SkinSelected{Dogtag,Phone}`.
  - 목록은 모드 네임스페이스의 `DogtagItem`/`PhoneItem` 전부(등록 순서)라 새 외형 아이템을 등록하면 자동으로 들어간다. 기본: `DOGTAG`, `TACTICAL_PHONE`(항상 해금).
  - 임무·상인 보상에서 해금하려면 `SkinUnlocks.set(row,kind,item,true)` 후 `ProfileData.setDirty()`·`ProfileEvents.sync`를 부르면 된다.
- 패킷 `network/SkinPacket`(id 19, C2S): 착용(서바이벌은 해금된 것만) 또는 크리에이티브 권한 토글. `LoadoutMenu`가 열려 있을 때만 받는다.
- 착용: `LoadoutInventory.wear`가 착용 중인 스택을 새 아이템으로 바꾸고 NBT를 복사한다. 인식표 발급(`DogtagItem.issue`)은 플레이어면 고른 외형을 쓴다.
- 핸드폰 칸 잠금: `LoadoutSlots.offhand`의 `mayPlace/mayPickup`이 항상 false다. `LoadoutInventory.normalize`가 손과 보관 칸 모두 비면 고른 핸드폰을 지급한다. 예전에 창고에 넣어 둔 핸드폰이 있으면 하나 더 생길 수 있다.
- UI: `client/SkinPicker`(팝업, 교체 버튼 그림, 체크박스). `LoadoutScreen.mouseClicked`가 `panel.pickerClick`을 가장 먼저 부른다. 팝업이 열린 채 바깥을 누르면 닫기만 한다. 툴팁은 `panel.pickerTooltip`이다.
- 마킹된 군번줄(소프) 아이콘: `soppo_dogtag.json` gui 표시값을 기본 인식표와 같게 했다(7/-22/-15, 1.02). `SoppoDogtagModel.icon`은 위치·크기만 잡는다.

## 3. 정리해도 되는 남은 파일 (Codex 확인 필요)

- 예전 인젝터 baked 모델 `models/item/injector/*.json`과 `textures/item/injector_*.png`(라벨·금속·바늘·링 포함)는 이제 코드에서 쓰지 않습니다. `InjectorMotion.register`가 없어져서 등록도 되지 않습니다.
- 예전 AI-2 모델 `client/Ai2KitModel.java`도 다른 곳에서 부르지 않습니다.
- 예전 흰색 소형 케이스 모델 `client/SmallWeaponCaseModel.java`, `WeaponCaseRenderer.renderModel`과 `WeaponCaseRenderer.TEXTURE`도 이제 부르지 않습니다. `weapon_case_atlas.png`는 `weapon_case_part` 블록 모델 particle에만 남아 있습니다.
- 예전 나무 상자 구운 모델 `models/block/supply_crate_body.json`·`supply_crate_lid.json`과 `textures/block/supply_board/brace/iron/interior.png`도 이제 그리지 않습니다(`SupplyCrateRenderer`의 모델 등록만 남음).
- 지우는 것은 Codex나 사용자가 판단해 주세요. Claude는 지우지 않았습니다.

## 4. 확인 상태

컴파일, 배포 JAR 빌드, `run-ysm` 적용까지 확인했습니다. 인게임 확인은 사용자가 합니다.
