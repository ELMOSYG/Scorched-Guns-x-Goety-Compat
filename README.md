# Scorched Guns × Goety Compat (`scguns_goety_compat`)

> **当前实际客户端路径（2026-12-30 起）**：`D:\MCJAVA\.minecraft\versions\个人游玩客户端`。旧文档中的 `D:\MCJAVA\.minecraft\versions\1.21.1-NeoForge_21.1.265` 是旧实例/测试副本；以后客户端部署以“个人游玩客户端”为准。



> **当前发布版本：1.1.5**（合并此前 1.1.1–1.1.14 的全部内部更新；详见 [CHANGELOG.md](CHANGELOG.md) / [CHANGELOG-en.md](CHANGELOG-en.md)）。旧的 1.1.5–1.1.14 为内部热修构建编号，现在的 1.1.5 为合并发布版。

Minecraft 1.21.1 / NeoForge 21.1.x 的 Scorched Guns 与 Goety（诡厄巫法）联动附加模组。

## 1.1.0 新增：远程仆从用枪

玩家可以把 **Scorched Guns 枪械**交给自己的远程类仆从。仆从**保留 Goety 原有远程 goal 的走位/侧移/后退行为**，但**装填与点射/连发循环是本模组自己写的**：每次开火是 3–8 发的短点射 + 停顿，打空后真实装填，而不是套用 Goety 的弓/弩蓄力节奏或 scguns 的 GunAttackGoal 枪手 AI。

### 怎么给

- 主人**主手拿枪械右键**自己的远程仆从（副手别拿魔杖）。
- 按 Goety 原本的换装规则：旧主手武器掉落（如果旧武器本来保证掉落），枪在仆从死亡时**必定掉落返还**；创造模式不消耗枪。
- 按 Goety 原本的方式给回弓/弩/剑等，仆从就恢复原来的武器行为，旧枪掉回。
- 目前只接受**弹道/弹匣枪与光束枪**；能量枪（FE）和空气枪（需要玩家气源）会被拒绝并提示（scguns 的怪物开枪管线没有给生物充 FE/气源）。
- **点射（2026-12-19 新增）**：
  - 非 BURST 模式（全自动/自动光束/半自动/半自动光束/普通光束/脉冲）：每次点射 **随机 3–8 发**，每发间隔仍用 `MobGunFire.fireInterval`（枪 rate、速射附魔/配件、`mobFireRateMultiplier` 生效）；最后一发的正常冷却跑完后，再 **随机停顿 10–20 tick（均值 15）**（`BURST_PAUSE_MIN/MAX`，每轮独立取值）再开始下一轮 3–8 发。全自动不再按住扳机无限泼水。**两轮之间的间隔 = fireInterval + 随机停顿**，低射速半自动也能吃到停顿。
  - **BURST / BEAM_BURST 枪械**（`fireMode == scguns:burst`）使用枪自己配置的 `burstAmount` 与 `burstCooldown`：例如 inquisitor 3 发/15 tick、super_shotgun 2 发/6 tick、micina 2 发/9 tick、kalaskah 3 发/5 tick；若配置为 0 则回退到 3–8 发 / 10–20 tick。**BURST 枪的总间隔 = fireInterval + 配置 `burstCooldown` + 随机额外 10–20 tick**（`BURST_EXTRA_MIN/MAX`；额外值最低 10 tick）。
  - 弹匣在点射中途打空：先按 `reloadTimer` 装填，装填完重新 10 tick 瞄准，**继续打完本轮剩余发数**（不会把一整轮吞掉）；打完后才进入随机停顿/配置冷却停顿。新目标 / goal 重启会重新开始一轮点射。
- 弹匣打空后会按枪的 `reloadTimer` 暂停射击并装填，补满到枪的（配件修正后）弹匣容量后继续；枪本身不会被怪物开枪流程磨损。
- 射击与装填有 10 tick 的瞄准门槛；入战、换弹后都需要重新瞄准。射速用 `MobGunFire.fireInterval`（枪的 rate、射速附魔/配件、`mobFireRateMultiplier` 都生效）。
- 瞄准/点射/走位停步**不再要求每 tick 都有 `hasLineOfSight`**：只需目标存活、在 `fireRange` 内。之前一个看不见的 tick 就把 10 tick 瞄准清零、`seeTime` 归零并触发原版“向目标靠近”走位，实际表现是一枪后冲到敌人脸上、再也不开火。现在走位只按距离（到半径就停/侧移/后退），偶尔丢失视线不会重置瞄准，也不会冲脸；目标超出 `fireRange` 才重置瞄准。`seeTime` 仍记录用于日志/原版节奏参考。

### 默认支持哪些仆从

由实体类型标签 `#scguns_goety_compat:gun_servants` 控制，默认：

`goety:skeleton_servant`、`goety:stray_servant`、`goety:rattled_servant`、`goety:mossy_skeleton_servant`、`goety:wither_skeleton_servant`、`goety:sunken_skeleton_servant`、`goety:skeleton_pillager`、`goety:pillager_servant`

用数据包改这个标签即可增减。`rogueguard`/`imperial_guard` 没放进去（Goety `canHaveWeapon=false` 且渲染器没有手持物品层）；`vanguard`（近战）、`drowned`/`frozen_zombie`（三叉戟/雪球专属目标）未默认启用，避免改掉它们的原行为。Drowned/Frozen 即使加到标签里也会按普通骷髅的弓行为走，不建议。1.1.12 起另有独立的 `#scguns_goety_compat:melee_gun_servants` 近战随从标签与受限枪械白名单，见文末 1.1.12 节（不会把近战随从混进本节的远程标签）。

### 保留的走位行为（按 Goety 3.2.3 原 goal 复刻）

| 仆从 | 走位来源 | 保留的行为 |
|---|---|---|
| 骷髅/流浪者/Rattled/苔藓/凋灵骷髅 | `CreatureBowAttackGoal` | 15 格内靠近；稳定后停步/侧移；弓持握的姿态 |
| SunkenSkeletonServant | `CreatureCrossbowAttackGoal` | 13 格接近；路径点延迟；弩持握/装填姿态 |
| SkeletonPillagerServant / AbstractSkeletonPillager | `CreatureCrossbowAttackGoal` | 8 格接近；同上；弩持握/装填姿态 |
| PillagerServant | `BackawayCrossbowGoal` | 8 格接近；14 格内后退/侧移；弩持握/装填姿态（装填时后退更慢） |

**只有走位/停步/侧移/后退沿用原 goal**；弓/弩的 20 tick 拉弓、20–40 tick 延迟、`performRangedAttack` 都已经移除。攻击由 `ServantGunAttackGoal` 自己的循环负责：10 tick 瞄准 → 到 `fireRange`（原走位半径与枪的 `idealAttackRange` 取大）→ 按枪的射速一发接一发 → 弹匣空 → 按枪的 `reloadTimer` 装填 → 继续。没有用 scguns 的 `GunAttackGoal`（无点射档案、掩体、拉远、64 格跟随）。`stop()` 时仍按原 goal 的差异：弓骷髅不清 target，弩/掠夺者清 target；但死亡/受保护目标对所有类型都会清。

### 动画

- 骷髅类：`SkeletonModel` 的 gun 被当作弓 → 使用原有的 `BOW_AND_ARROW` 持握/瞄准姿态（不再做近战挥臂）。
- 骷髅类装填时也借用弩的 `CROSSBOW_CHARGE` 动画（通过临时 `startUsingItem` 驱动 `animateCrossbowCharge`，装填结束/目标死亡/换枪都会 `stopUsingItem` 复位），装填完切回 `BOW_AND_ARROW`。
- Sunken / SkeletonPillager：`SunkenSkeletonModel` / `SkeletonVillagerModel` 的 gun 被当作弩 → 进攻时 `CROSSBOW_HOLD`；装填时由 `setChargingCrossbow(true)` 驱动原有的 `CROSSBOW_CHARGE` 动画。
- PillagerServant：`getArmPose()` 在持枪时返回 `CROSSBOW_HOLD` / `CROSSBOW_CHARGE`（装填）——同样是 Goety/原版弩动画。
- **左撇子变种修复**：Minecraft 的 `Mob.finalizeSpawn` 会给所有生物 5% 概率 `setLeftHanded(true)`（`getMainArm()==LEFT`），Goety 的随从也一样。骷髅类的 `SkeletonModel` / `SunkenSkeletonModel` / `SkeletonVillagerModel` 本身区分左右手（我们的 armPose 也按 `getMainArm()` 放在 `leftArmPose`/`rightArmPose`）；但 **`IllagerServantModel` 的 `CROSSBOW_HOLD`/`CROSSBOW_CHARGE` 硬编码 `rightHanded=true`**——左撇子 PillagerServant 的枪在左手，手臂却按右手姿势摆，所以看起来很怪。新增 `IllagerServantModelMixin`（setupAnim TAIL）：仅对“左撇子 + 持枪 + 战斗/装填”的仆从，用 `AnimationUtils.animateCrossbowHold/Charge(RightArm, LeftArm, ..., false)` 重新套用镜像姿势；右手、空闲、非枪物品保持不变。
- **战斗时保持持枪姿态，空闲时不播放**：之前只要状态变化（goal stop / Goety 近战 goal 的 `stop()` 清 aggressive / 目标切换 / 装填结束等）把 aggressive 清掉，`getArmPose`/`prepareMobModel` 就会退回 `NEUTRAL`/`EMPTY` 空闲动画。现在 `ServantGunAttackGoal.tick()` 每 tick 重新 `setAggressive(true)`（防止别的 goal 的 `stop()` 把战斗标志清掉），战斗中的姿态稳定为：骷髅 `BOW_AND_ARROW`（装填 `CROSSBOW_CHARGE`）；Sunken/SkeletonPillager `CROSSBOW_HOLD`（装填 `CROSSBOW_CHARGE`）；Pillager `CROSSBOW_HOLD`/`CROSSBOW_CHARGE`。**空闲（goal 停止、`isAggressive()` 为 false 且没有在装填/use item）时不显示持枪姿态**，恢复 Goety 的空闲 `NEUTRAL`/`EMPTY`；放下枪/换回普通武器也同样恢复原逻辑。
- 这些是客户端 mixin（只在检测到 Goety 时应用），枪模型本身照旧由 scguns 的 BEWLR 渲染。

### GeckoLib 护甲（PillagerServant 等使用 Goety 分层护甲层的仆从）

- 骷髅类/Sunken/SkeletonPillager 用原版 `HumanoidArmorLayer`，GeckoLib 4.9.6 自己的 `HumanoidArmorLayerMixin` 会走 `InternalUtil.tryRenderGeoArmorPiece`，能渲染 Geo 护甲。
- **PillagerServant / EvokerServant**（使用标准 `IllagerServantModel`）用的是 Goety 自己的 `HierarchicalArmorLayer`，不是原版 `HumanoidArmorLayer`，所以 GeckoLib 的 mixin 进不来；Geo 护甲（Scorched Guns 的 Adrien/Ridgetop 等）会被跳过/走错模型。
- **仅对标准 `IllagerServantModel` 类型渲染 Geo 护甲**（PillagerServant、EvokerServant）。Enchanter（附魔师）、Cryologer、Crusher、Geomancer、Iceologer、Mountaineer 等使用 `EnchanterModel`/`CryologerModel` 等**特殊护甲位置/骨骼**的模型，Geo 护甲的骨骼绑定会错位，因此这些类型**不渲染 Geo 护甲**：Geo 槽位被隐藏（不显示错位模型，也不会退回紫黑块）；原版护甲仍走 Goety 自己的分层护甲正常渲染。
- 新增客户端 mixin `HierarchicalArmorLayerMixin`（只在 Goety+GeckoLib 都存在时应用）：
  - `render` HEAD：先判断 `renderer.getModel() instanceof IllagerServantModel`；不是（附魔师等特殊模型）则只把 Geo 槽位记为 hidden（`@Redirect` 返回 EMPTY，不渲染），跳过下面步骤。标准模型才对 HEAD/CHEST/LEGS/FEET 中每个 Geo 护甲，先把 Goety 模型**实际骨骼**的旋转和位置复制到 `defaultBipedModel/innerModel`，再按护甲使用的 GeckoLib 接口走对应渲染：
    - **新接口**（`GeoRenderProvider` 非 DEFAULT，如 Scorched Guns 的 Adrien/Ridgetop）：调用 GeckoLib `InternalUtil.tryRenderGeoArmorPiece(...)`（用 Goety 的外层/内层 biped 模型作为 baseModel，partVisibility 用 Goety 的 `setModelSlotVisible`）。
    - **旧接口**（`GeoRenderProvider` 为 DEFAULT、仍用 `IClientItemExtensions#getHumanoidArmorModel`，如 **Scorched Guns Extra** 的 `GeoArmorSetPartItem` 系列）：调 `ClientHooks.getArmorModel(entity, stack, slot, baseModel)` 取回已 `prepForRender` 的 `GeoArmorRenderer`，直接 `renderToBuffer(...)`。之前原分层渲染器拿到它会按 `HumanoidModel.head/body/arm.render()` 画默认模型 + 护甲材质层贴图（scgextra 没有这种贴图）→ **紫黑格**；现在直接走 Geo 渲染并让原路径跳过该槽位。
    - **注意**：`IllagerServantModel` 是 `HierarchicalModel`，不是 `HumanoidModel`；它的 `copyPropertiesTo(IllagerServantModel)` 泛型重载对 `EntityModel` 版本是 no-op，所以从 `HierarchicalArmor` 的 `headPartArmors/bodyPartArmors/rightHandArmors/leftHandArmors/rightLegPartArmors/leftLegPartArmors` 取实际 `ModelPart`，把 `x/y/z` 与 `xRot/yRot/zRot` 复制到 biped baseModel 的 head/body/rightArm/leftArm/rightLeg/leftLeg。
    - **位置也要复制**：Goety 原 `renderChestplate` 每次会把 `defaultBipedModel` 的 `rightArm/leftArm.x/y/z` 清零；GeoArmorRenderer 的公式是 `(x + 5, 2 - y)`，上一版只复制旋转、不复制位置，所以第二帧起手臂偏移变成 `(5, 2)` → **两只手臂落在胸甲正中心**。现在每帧从真实骨骼恢复 `x/y/z`（RightArm -5,2,0 / LeftArm 5,2,0），手臂回到肩膀；头部俯仰/歪头、持枪/装填手臂姿态、腿部走路也都跟随。
    - **幼年体型修复**：`EntityModel.young` 的默认值是 **true**（只有 `LivingEntityRenderer` 会把主模型的 young 设成 `entity.isBaby()`，然后 `HumanoidModel.copyPropertiesTo` 再传给 vanilla 护甲 baseModel）。我们自建的 `defaultBipedModel/innerModel` 是裸 `HumanoidModel`，young 保持 true → `GeoArmorRenderer.applyBaseModel` 复制后 `scaleModelForBaby` 把所有 Geo 护甲按**幼年比例**缩放（0.5/0.75）。现在每帧先 `baseModel.young = renderer.getModel().young`（成年仆从为 false），Geo 护甲恢复正常体型。
  - `@Redirect getItemBySlot`：用 `render` HEAD 记录的“本轮已由 Geo 渲染的槽位 bitmask”把对应槽位替换成 `ItemStack.EMPTY`，让原分层渲染路径跳过这些槽位，避免重复/错误模型；**原版护甲、旗帜头饰、以及未能识别为 Geo 的护甲保持原样**。
  - `build.gradle` 加 `compileOnly libs/geckolib-neoforge-1.21.1-4.9.6.jar`（不会打进 jar）；Mixin 插件对 GeckoLib 做存在性判断，缺 GeckoLib 时不应用该 mixin。

### 目标死亡 / 切换

- 目标死亡或无效时该 goal 会立刻停止（不再因为旧导航路径未完成而继续占用 MOVE/LOOK），清理 current target、装填状态、using-item 与 `isChargingCrossbow`，让 Goety 的目标 goal 重新索敌；弓骷髅的 `stop()` 也会清掉已死亡/失效的 target。
- **打一半不换目标**：
  - **受击反击保留**：Goety 的 `ServantHurtByTargetGoal`（继承原版 `HurtByTargetGoal`）被别的怪打了可以切到攻击者——按玩家要求保留。之前的 `ServantHurtByTargetGoalMixin`/`TargetGoalAccessor` 已移除；边界锁敌里明确放行 `newTarget == mob.getLastHurtByMob()` 的受击换目标。
  - **`LivingChangeTargetEvent` 边界锁敌（2026-12-20）**：实测日志里#4 曾从 `pillager#924` 无 stop/start 直接切到 `pillager#919`、从 `pillager#919` 在 `alive=true` 时直接切到 `pillager#915`（旧目标还活着）——不是被击 retaliate。每次开火改 AmmoCount → `LivingEquipmentChangeEvent` → scguns `GunnerMobSpawner.reassessWeaponGoal` + Goety 目标机制重新评估，新靠近的敌人会抢走 target。现在 `GoetyServantGuns.onLivingChangeTargetLock`（HIGHEST）在 `mob.setTarget(...)` 边界直接拦截：持枪仆从的当前目标仍存活、非受保护、同维度且在锁定范围内（≥32 格或枪 `idealAttackRange + 8`）时，非受击的 target 变更（别的目标或 null）会 `setCanceled(true)` 并写 `[GunAI] lockTarget old=... blockedNew=...`。**受击（newTarget == lastHurtByMob）直接放行**；旧目标死亡/移除/受保护/超出范围、换非枪，或 **主人命令**也放行。因此非受击的 nearest 重选、LoS 60 tick 丢失、枪状态触发的 target 清空都被挡住；被攻击时会正常反击；旧目标死后下一次 Goety 正常索敌照常。
  - 主人命令 `Summoned.setPriorityTarget` 会在 `overrideSetTarget` 前先改 target（那时 priorityTarget 字段还没赋值），所以新增 `SummonedPriorityTargetMixin` 在该方法 HEAD/RETURN 设置 `OWNER_TARGET_COMMAND` ThreadLocal，让锁敌处理器放行主人指定的目标或清空命令；守卫模式（guarding）下 Goety 的 `IServant.servantTick` 清远目标也被放行。
  - 锁敌只取消 target 变更，不改 goal 列表；不删除/重建 target goal。测试时可看日志里的 `lockTarget` 行确认拦截了哪些目标切换；如果目标一直在 32 格外跟随/丢失视线，锁会释放给正常索敌。
- 换枪（手持物品真的换了）会重建 goal 并清掉旧的装填/蓄力状态；**单纯子弹数变化不会重建 goal**（见下）。

### 射击后 AI 冻结的真正原因（2026-12-19 修复）

- 开一枪后子弹数（`AmmoCount`）改变 → `LivingEntity.detectEquipmentUpdates()` 认为主手 ItemStack 变了 → 触发 `LivingEquipmentChangeEvent`；scguns 的 `GunnerMobSpawner.onLivingEquipmentChange` 因为它的 `hasGunAttackGoal()` 不认我们的 goal（故意的，我们不是 scguns 枪手 AI），会重新加一个 generic `GunAttackGoal`。
- 旧版我们的 `onEquipmentChange` / `onEntityTick` 一看到这种“装备变化”就调用 `ensureServantGunGoal`，而它用 **`goalSelector.removeAllGoals(...)`** 删除旧 goal。`removeAllGoals` 只从集合删，**不调用 `WrappedGoal.stop()`** → 旧 WrappedGoal 的 `isRunning` 永远是 true，`GoalSelector.lockedFlags` 一直指向这个已删除的 goal；新 goal 同为 priority 0（`0 < 0` false）永远无法替换 → **所有 MOVE/LOOK goal 永久冻结**（目标 goal 还活着，所以 target 仍非空，日志里没有 stop/dropTarget，只是不再 tick 任何移动/射击 goal）。
- 现在：
  - 子弹数变化时**不再重建**已有 goal（只在没有我们的 goal 时 `ensure`；有 generic 时只移除 generic，保留运行中的 goal 及其 fireCooldown/reload 状态）。
  - 需要删除运行中的 goal 时逐个用 `goalSelector.removeGoal(goal)`（内部会先 `WrappedGoal.stop()`），绝不再用 `removeAllGoals`。
  - 首次装备/换枪/重载仍正确建立 goal；generic 只在 first ticks 被 scguns 重加时立即移除。
额外保留的仆从保护：

- 不会把主人或同主盟友当成目标（`isProtectedTarget`）。
- `protect_owner_and_allies` 会取消**双向**友伤：仆从的子弹/光束打到主人或同主 `OwnableEntity`；以及主人/同主宠物/同主仆从打到玩家拥有的 Goety 仆从。反向取消发生在 `LivingEntity.hurt()` 设置 `lastHurtByMob` 之前，避免 `ServantHurtByTargetGoal` 把主人/盟友设为 target 后导致我们的枪 goal 拒战、目标永久残留的 AI 卡死。
- **友方射弹不再“命中 0 伤害”**：新增 `FriendlyProjectileMixin`（`ProjectileEntity.getHitResult` HEAD 返回 null；`ProjectileEntity.onHit` HEAD 对 `ExtendedEntityRayTraceResult` 的友方目标直接 cancel）。对持枪 Goety 仆从的射弹，主人、同主宠物/同主仆从、以及仆从自己都会在**碰撞检测阶段**被跳过，子弹直接穿过而不是命中/消失；真正打中敌人或非友方目标仍走原伤害。`isFriendlyProjectileTarget` 复用 `isProtectedTarget`。光束（无射弹）本来只打目标，不受影响。
- **电击弹（`scguns:shock_cell`）连锁不再打友方**（2026-12-19）：`arc_worker` / `lone_wonder` / `pulsar` / `teslock_rifle` 的 `LightningProjectileEntity` 原本 `findNextTarget` 在 10 格内随便选一个未命中 LivingEntity 连锁（最多 3 次、伤害 75%/次）。现在 scguns 新增 `GunAllyHelper.isFriendly(shooter, target)`，并用于 `findNextTarget`、`bounceToNextTarget`、以及该投射物的初始 `findEntitiesOnPath`/`findEntityOnPath`/`findCustomEntitiesOnPath`：
  - 沿 `OwnableEntity#getOwner()` 追根 owner（Goety `Owned` 仆从、TamableAnimal 宠物、Viventrum 等），也反射兼容 Iron's Spells 的 `getSummoner`；
  - 同 root owner / 同队（`isAlliedTo`，含 owner 队伍）/ Guard Villagers 的守卫友军规则 / 原本 Monster、TamableAnimal 的同类型友军规则 → 都不是连锁目标，也不会被电击弹直接命中；
  - 玩家自己的 shock 弹不再连锁/直击自己的仆从、宠物、同主仆从和同队友军；Goety 仆从的 shock 弹也不再连锁主人、同主仆从/宠物；敌人之间的连锁照常。
- 另外用 `LivingChangeTargetEvent` 拒绝把主人/同主盟友设为目标；每 tick 只清理残留的死目标/受保护 target 和 `lastHurtByMob`，**不删除/重建 target goal**（上一版删除再重建 `ServantHurtByTargetGoal` 会破坏目标死亡后的重新索敌，表现为“只能开一枪”）。
- 不改变仆从的 `follow_range`（清掉 scguns 给持枪 PathfinderMob 加的 +64 范围 modifier）。

### 奥斯本弹枪械禁用（2026-12-19）

奥斯本弹（`scguns:osborne_slug`）枪械 —— `big_bore`（74）、`ultra_knight_hawk`（65）、`whizzbanger`（88）—— 对仆从/守卫这类 AI 射手伤害过高，现已**对 mob 射手全部禁用**（玩家正常使用不受影响）：

- **scguns 本体**：
  - `MobGunFire.isOsborneRound(stack)` 检查 `gun.getProjectile().getItem() == ModItems.OSBORNE_SLUG.get()`；
  - `MobGunFire.fire(...)` 对奥斯本弹直接 `return false`（所有通过 MobGunFire 的 mob 枪手：Goety 仆从、Guard Villagers 守卫、掠夺者/maid 联动都不会开火）；
  - `GunnerMobSpawner.reassessWeaponGoal` 不再给持有奥斯本弹枪械的 mob/守卫添加 `GunAttackGoal`/`GuardGunAttackGoal`；
  - **Guard Villagers 联动**：`GuardVillagersCompat.isHoldingGun` 对奥斯本弹返回 false；`GuardGunAttackGoal.canUse` 排除；`GuardEquipmentMixin` 不让守卫拾取/替换成奥斯本弹枪械；守卫原战利品表本来就只含 longarm/fencer_carabine/musket/saketini/winnie/repeating_musket，不含奥斯本弹枪。
- **Goety compat**：
  - 玩家**主手拿奥斯本弹枪右键仆从会被拒绝**（新提示 `message.scguns_goety_compat.osborne_round_disabled`），与能量枪/空气枪同等处理；
  - `isSupportedGun` 对奥斯本弹返回 false：即使通过命令把枪放进仆从主手，也不会建立/保留枪械 goal（`onEntityTick`/装备变化会移除旧的 `ServantGunAttackGoal` 和 scguns generic `GunAttackGoal`），不会尝试开火；换回普通枪恢复正常。

### 配置 `config/scguns_goety_compat-common.toml`

| 选项 | 默认 | 说明 |
|---|---|---|
| `bullet_resistance.servant_bullet_resistance` | `0.5` | 普通 Goety 仆从的子弹/光束减伤比例（0=不抗，0.5=减半，1=免疫） |
| `bullet_resistance.powerful_servant_bullet_resistance` | `0.8` | `#goety:powerful_servants` 的减伤；0 表示沿用普通值 |
| `bullet_resistance.only_player_owned` | `true` | 只对玩家拥有的仆从生效 |
| `servant_guns.servant_guns_enabled` | `true` | 是否允许按标签给仆从发枪 |
| `servant_guns.protect_owner_and_allies` | `true` | 取消仆从枪械伤害打到主人/同主盟友 |

改完配置后重进世界/重启服务器；`/reload` 不一定重读 common config。

## 1.0.0 原有功能：仆从子弹抗性

Scorched Guns 自带的 `scguns:bullet_resistance` 属性（1.0 默认，`ProjectileEntity.onHitEntity` 和 `BeamWeaponHandler.calculateBeamDamage` 都会乘它）。
本附加模组在 `EntityJoinLevelEvent` 给符合条件的 Goety 仆从挂一个临时 `AttributeModifier`：

- `#goety:servants`：默认 0.5（减伤 50%）
- `#goety:powerful_servants`：默认 0.8（减伤 80%）
- 默认只对 `OwnableEntity.getOwner() instanceof Player` 的玩家仆从生效；敌对的死灵法师召唤物不吃加成
- 属性乘区覆盖普通弹、特殊弹与光束；爆炸溅射不走这个乘区
- 修改配置后重进世界/重启

标签读取沿用 Goety 数据标签（没有 Goety 时标签为空，模组不会报缺类）。1.1.0 的用枪功能引用 Goety 类，因此只在检测到 `goety` 时注册那些事件；Goety 缺失时 1.0.0 的抗性部分仍可独立工作。

## 构建

将以下 `compileOnly` 依赖放入 `libs/`（不随仓库分发）：

- `scguns-1.2.3.jar`
- `goety-3.2.3.jar`
- `geckolib-neoforge-1.21.1-4.9.6.jar`

然后运行 `./gradlew build`（Windows 用 `gradlew.bat build`）。

- 产物：`build/libs/scguns_goety_compat-1.1.0.jar`
- 依赖：NeoForge 21.1.x、Scorched Guns ≥1.2.2；Goety 3.2.3+ 可选（不装只保留抗性功能）
- 客户端与服务端都需要装同一个附加模组

## 许可证

本附加模组采用 **GNU General Public License v3.0 or later（GPL-3.0-or-later）**，与 Scorched Guns 本体一致。完整条款见 `LICENSE`。

原 MIT 许可声明保留在 `LICENSE-MIT` 中。


## 1.1.1 性能修复（2026-12-25）：不祥火盆训练 / 灾厄村民仆从

玩家反馈用 **不祥火盆（Ominous Pyre）** 训练灾厄村民仆从队伍时掉刻；Observable 测得：
- 不祥火盆方块实体峰值 **约 3.86 ms/t**；
- 每个 Goety 灾厄村民仆从约 **0.06–0.25 ms/t**，队伍人数一多累计明显。

### 1) Ominous Pyre / Barracks getTrainedMob 缓存（`BarracksTrainingCacheMixin`）
Goety 的 `BarracksBlockEntity.getTrainedMob` 为了确认训练目标能生成，会 **`EntityType.create(level)` 两次**；训练时 `serverTick` 每 tick 会调用它多次（顶部一次、`trainMobs` 每只训练生物一次、POWERED 状态一次）。一队 8 只训练生物相当于每 tick 构造 20+ 个 Mob；这是 3.86 ms/t 的主要来源。

新增 `BarracksTrainingCacheMixin`（mixin 列表已注册）：按 `entityTrainTo` 内容 + Level 缓存 `getTrainedMob` 结果；`entityTrainTo` 改变/换 Level 自动失效。训练行为不变，重复 Mob 构造消除（稳定后每 tick 0 次 create）。

### 2) 枪械仆从的 tick 开销优化（`GoetyServantGuns` / `ServantGunAttackGoal`）
- `GoetyServantGuns.onEntityTick`：先过滤 `IServant`，不再对每种 PathfinderMob 跑清理；每 tick 不再对所有无枪/有枪的灾厄村民全量扫描 `goalSelector`——前 40 tick 每 tick 检查，之后每 10 tick 修复一次（装备变化仍由 `LivingEquipmentChangeEvent` 立即处理）。
- `isProtectedTarget`：普通敌对目标（非 Player、非 OwnableEntity）直接走快速路径，不再每个仆从每 tick 解析两次 owner 链。
- `ServantGunAttackGoal.updateFireRange`：不再每 tick 调 `getModifiedGun`（会哈希/反序列化枪械 NBT）；主手物品变化时刷新，否则每 40 tick 刷新一次，start 时强制刷新。
- `aiLog` 从无条件 INFO 改为 debug 级；每 20 tick 的 state 日志在 debug 关闭时不再构造字符串/写日志。

### 兼容/部署
- 版本 1.1.1，仍为 compileOnly Goety 3.2.3 / scguns 1.2.3，但 mixin 目标在 Goety 3.2.4 中一致。
- 构建：`E:\mod\gradle-9.2.1\bin\gradle.bat -p E:\mod\scguns-goety-compat build --offline`（Gradle wrapper 下载失败时用本地 9.2.1）。
- jar：`scguns_goety_compat-1.1.1.jar`，**42,345 B**，SHA-256 `E171B121C1A8559439BBAF2C2576CFF799916BFB15A3C213725FA24A078E1523`。
- 已替换客户端 `mods/scguns_goety_compat-1.1.1.jar`、`E:\Server\mods\scguns_goety_compat-1.1.1.jar`、`E:\mod\dist\scguns_goety_compat-1.1.1.jar`；旧 1.1.0 备份：`E:\mod\backups\goety-performance-20261225\scguns_goety_compat-1.1.0-pre-perf-345C4437.jar`。
- 未实机验证；需服务器上传新 jar 并重启。验证点：Ominous Pyre 训练队伍时不再是 3.8ms/t 量级；仆从仍能正常瞄准/射击/装填/换目标；不祥火盆训练进度与产物不变；日志不再刷 `[GunAI] state` INFO。


## 1.1.2 性能修复（2026-12-25 21:25）：不祥火盆训练剩余 ~1.5 ms/t

玩家新 profile `profile-2026-12-25_21.13.24.sparkprofile`（947 ticks / 2 windows，17.19 TPS）显示：
- `BarracksBlockEntity.serverTick` **1,408 ms / 947 ticks（~1.49 ms/t）**；
- 其中 `trainingMobs.removeIf -> IBarrack.checkEligibility` **1,172 ms**；
- 再往下 **`OminousPyreBlockEntity.trainingRequirements` 596 ms → `IllagerType.getIllagerFromType` 596 ms → `ModIllagerType.getIllager` → `RitualChecker.checkBlocks`（多方块结构扫描）**；
- 其余 ~576 ms 是每个训练生物 `mobCanTrainTo` 等谓词判断。
- 1.1.1 的 `getTrainedMob` 缓存已生效（不再出现在热点中）；持枪仆从从 ~212 µs/t 降到 ~100 µs/t。

**1.1.2 修法**：新增 `OminousPyreTrainingCacheMixin`（mixin 列表已注册）：
- 缓存 `OminousPyreBlockEntity.trainingRequirements(level, pos)` 返回的谓词 **20 ticks（1 秒）**；命中期间不再每 tick 重跑 `IllagerType.getIllagerFromType` 的多方块 `RitualChecker` 扫描。
- 同时对该谓词的 `Mob -> boolean` 结果按 UUID 记忆 20 ticks，避免每只训练生物每 tick 重跑 `mobCanTrainTo`。
- `entityTrainTo`（训练目标）、Level、BlockPos 变化立即失效；否则过期自动重算（破坏仪式方块/生物状态变化最多 1 秒内生效）。训练总时长 1200 秒，20 tick 缓存对进度/产物无感知。
- 预计不祥火盆从 ~1.5 ms/t 降到 ~0.3 ms/t 左右；训练行为、产物不变。

**构建/部署**：
- `scguns_goety_compat-1.1.2.jar`，**44,764 B**，SHA-256 **`CCA019ACA7A029A65E21215AC4A88D148E20EF5D74E406168C53CFDFA9150B04`**。
- 已替换客户端 mods、`E:\Server\mods\scguns_goety_compat-1.1.2.jar`、`E:\mod\dist\scguns_goety_compat-1.1.2.jar`；旧 1.1.1 备份 `E:\mod\backups\goety-pyre-predicate-20261225\scguns_goety_compat-1.1.1-pre-predicate-E171B121.jar`；中间 1.1.2 构建备份 `...-before-shadowfix-6B52C960.jar`。
- 远程服务器需上传新 jar 并重启。未实机验证。


## 1.1.3 性能修复（2026-12-26 18:25）：随从“工作 / 繁殖”循环卡顿

新 profile `profile-2026-12-26_18.15.11.sparkprofile`：3 windows，2687 ticks，157.98 s，平均 58.48 ms/tick（17.10 TPS），server thread busy 157.1 s。实体 tick 占 101.3 s（64.5%），其中 `CrusherServant.tick` 13.5 s、`Neollager.tick` 9.7 s；`GoalSelector.tick` 29.9 s，其中 `WrappedGoal.canUse` 23.9 s。

### 1) 粉碎者仆从 LootOreGoal.canUse —— 每 tick 重跑整套配方匹配
- `CrusherServant$LootOreGoal.canUse` **8,480 ms** → `IllagerChestGoal.isChestRaidable` 8,476 ms；
- 其中 `CrusherServant.isCraftingIngredient` **7,572 ms**（`Ingredient.test` / 枚举所有 crafting recipes），`canBeSmelted` **896 ms**；
- Goety 的 `isChestRaidable` 对附近箱子每个物品格都调用这两个纯配方判断，`LootOreGoal.canUse` 又每 tick 跑，导致 1863 µs/t 的粉碎者仆从。
- **修法**：新增 `CrusherRecipeCacheMixin`（`@Mixin(CrusherServant.class)`）+ `PerformanceCaches`：按 `ServerLevel` + 组件感知的 `ItemStack` key 缓存 `isCraftingIngredient` / `canBeSmelted`，30 秒过期（配方/数据包重载后自动重算），最多 4096 条。纯查询、行为不变。

### 2) 灾厄村民仆从 MakeLove（繁殖）—— 每 tick 扫同伴 / 扫床 / 寻路
- `MakeLove.canUse` **3,864 ms**：`getFreePartner` 2,128 ms（16 格 AABB + 排序 + 逐个 canBreed/视线），`hasVacantBed` 2,532 ms -> `getVacantBed` + `canReach`（`PathNavigation.createPath`）1,500 ms；
- `MakeLove.tick` **3,016 ms**，主要是每 tick 再次 `getNavigation().moveTo(partner, 0.5)` 重建路径；`canContinueToUse` 880 ms 也反复调用 `hasVacantBed`。
- 没有合适对象/床时 `canUse` 仍每 tick 重复整套扫描 → 表现为在“工作（LootOreGoal）↔ 繁殖（MakeLove）”之间反复切换、AI 卡顿。
- **修法**：新增 `IllagerMakeLoveCacheMixin`（`@Mixin(AbstractIllagerServant.MakeLove.class)`）：
  - `getFreePartner` 结果按 goal 实例缓存 20 ticks（含 null 结果）；
  - `hasVacantBed` 结果缓存 10 ticks（含 false 结果，避免每 tick 的 POI + `createPath` 可达性判断）；
  - `tick` 中 `moveTo(partner)` 仅当导航已结束或每 10 ticks 重建一次（`@Redirect`）。
  - 繁殖逻辑/产物/工作切换均保留；取消的是重复的相同扫描和寻路；失败后最多 0.5–1 s 重试。

### 3) 不祥火盆训练残留（1.1.2 之后）
18:15 profile 中 Ominous Pyre 仍有 3,052 ms / 2687 ticks（1.14 ms/t）：`trainingRequirements` 332 ms、`mobCanTrainTo` 2,920 ms、`ModIllagerType.getIllager` 3,248 ms（`RitualChecker.checkBlocks` 多方块扫描仍在每个训练生物每次 `mobCanTrainTo` 中执行）。
- 新增 `ModIllagerTypeTrainingCacheMixin`：按枚举常量缓存 `getIllager(level,pos,range)` 20 ticks；按 `mobCanTrainTo` 的 mob UUID 缓存结果 20 ticks。结构破坏/换目标最多 1 秒内生效。

### 其它
- 1.1.3 版本；`scguns_goety_compat-1.1.3.jar` **53,156 B**，SHA-256 **`45B213E1276D5C3EC4E594779E82C8B45AC8D0645438AA4308927BDDB6428A78`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.3.jar` / `E:\mod\dist\scguns_goety_compat-1.1.3.jar`；旧 1.1.2 备份：`E:\mod\backups\goety-servant-ai-20261226\scguns_goety_compat-1.1.2-pre-servant-ai-CCA019AC.jar`。
- 远程服务器需上传重启；未实机验证。
- 仍存在但本次未改：`NearestAttackableTargetGoal` 2.2 s、`AvoidEntityGoal` 1.8 s、`SummonTargetGoal` 1.4 s、`IllagerStoreChestGoal` 0.86 s 等通用目标/存储 AI；本次优先处理工作/繁殖循环的两个最大热点。


## 1.1.4 性能/Bug 修复（2026-12-26 18:33）：卫道士厨师仆从反复拿取/放入食物

玩家反馈：**卫道士厨师仆从（VindicatorChefServant）** 也会反复把食物拿进/放回箱子，查询成本很高。18:15 profile 里未包含厨师，但 Goety 代码路径和此前 Crusher/MakeLove 完全同型，已按代码定位并处理：

### 为什么会反复拿取/放入
1. `VindicatorChefServant.LootUncookedFoodGoal`（优先级 6）从箱子拿 **可烹饪/可做配方的食物**（`validCook || isCraftingIngredient`）进背包；`itemsInInv(该predicate).size() < 24` 就会继续拿。
2. `AbstractIllagerServant.chestGoal()` 给所有灾厄村民加了 `IllagerPutFoodChestGoal`（优先级 2）：背包里某食物堆叠数量 `> max/2` 或 `> 24` 就视为“多余食物”，放回箱子。
3. 生肉/土豆等既有食物属性、又是可烹饪材料，同时满足两边条件：**LootUncookedFoodGoal 拿进 → PutFoodChestGoal 放回 → 又拿进**，每次移动都重跑整箱 predicate + 配方匹配 → 查询成本高、AI 卡在循环。
4. 同时厨师的 `LootUncookedFoodGoal` 箱子 predicate / `itemsInInv` 以及 `CraftingGoal.findCraftableStack` 会对每个物品格调用 `validCook` / `isCraftingIngredient` / `findSatisfiableRecipe`（遍历 CRAFTING/SMELTING 配方 + container 匹配），开销与 Crusher 的 `isCraftingIngredient` 同型。

### 修法（两个 mixin）
- **`ChefRecipeCacheMixin` + `ChefRecipeCache`**：
  - 缓存 `VindicatorChefServant.canCook`、`validCook`、`isCraftingIngredient`（按 ServerLevel + 组件感知 ItemStack key，30 秒 / 数据包重载后重算）；
  - 缓存 `findSatisfiableRecipe`（按目标 item + **容器内容签名** + 容器大小；拿取/放入/合成改变容器内容立即换 key），同时覆盖 `canCraft` / `craftIngredientCount` / `CraftingGoal.findCraftableStack`。
- **`ChefPutFoodFilterMixin`**：
  - 仅对 `VindicatorChefServant` 包装 `IllagerPutFoodChestGoal.predicate`：`validCook` 或 `isCraftingIngredient` 的物品不当作“多余食物”放回箱子；
  - 生食材留在背包给 `CookingGoal`/`CraftingGoal` 消耗；熟食和其他非食材仍照常放回。这样从行为上**打断拿进/放回循环**，不只降低查询成本。
  - 其它仆从的 PutFood 行为不变。

### 构建/部署
- 版本 1.1.4；`scguns_goety_compat-1.1.4.jar` **60,506 B**，SHA-256 **`BDC4DAA107D2C70A506805798BB02BF2BD8791462AAAB73081DF20715DB3C6DE`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.4.jar` / `E:\mod\dist\scguns_goety_compat-1.1.4.jar`；旧 1.1.3 备份：`E:\mod\backups\goety-chef-food-20261226\scguns_goety_compat-1.1.3-pre-chef-45B213E1.jar`。
- 远程服务器需上传重启；未实机验证；1.1.3 的修复全部保留。
- 验证：厨师不再对同一堆生食材反复拿取/放回；食物仍会被拿、烹饪、熟食仍会存回箱子；`CraftingGoal` 仍能合成；若仍有循环/高占用，请发包含厨师的新 Spark profile。


## 1.1.5 Bug 修复（2026-12-26 18:35）：粉碎者仆从制造盔甲 SMITH 动画不播放

玩家反馈：**粉碎者仆从（CrusherServant）制造盔甲的动画没有正确播放**。

### 根因（Goety 3.2.4 客户端 tick）
- `CrusherServant$ForgeArmorGoal.playWorkAnimation()` 在到达工作进度时设置动画状态 **`SMITH`**（`setAnimationState(CrusherServant.SMITH)`），`CrusherServant` 的 `onSyncedDataUpdated` 收到状态 3 后也会正确 `smithAnimationState.start(tickCount)`，`CrusherModel.setupAnim` 也有 `CrusherAnimations.SMITH` 的渲染分支。
- 但 `CrusherServant.tick()` 客户端分支有：
  ```
  if (isAlive() && getCurrentAnimation() != getAnimationState(ATTACK)) {
      setAnimationState(IDLE);
      isRunning = isAggressive();
  }
  ```
  它只放过 `ATTACK`，于是 **`SMITH` 在同步到客户端的同一/下一 tick 被强制改回 `IDLE`**，`smithAnimationState` 随即被停止，模型永远看不到 SMITH 动画。
- 这个清理块本来是为战斗 SMASH 设计；同一条路径也影响 ForgeWeaponGoal / ForgeOminousSaddleGoal / ForgePuttyGoal 的 SMITH 动画（玩家先注意到盔甲）。

### 修法：`CrusherSmithAnimationMixin`
- 对 `CrusherServant.tick` 里的 `getCurrentAnimation()` 调用做 `@Redirect`：
  - 如果当前是 `SMITH`，返回 `ATTACK` 的状态码给 `!= ATTACK` 检查，使原清理逻辑跳过、**不改写 SMITH**；
  - 其余状态（IDLE / ATTACK / 0）原样返回，行为不变；攻击 SMASH、idle、isRunning 更新逻辑保持原样。
- 仅客户端受影响（原清理块本身在 `level.isClientSide` 分支内），服务端动画状态机不变。

### 构建/部署
- 版本 1.1.5；`scguns_goety_compat-1.1.5.jar` **61,368 B**，SHA-256 **`6D8C75BC2AFDE7D7BE5980FA7A3C63017300598F3473FC62099D456A33EC5256`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.5.jar` / `E:\mod\dist\scguns_goety_compat-1.1.5.jar`；旧 1.1.4 备份：`E:\mod\backups\goety-crusher-smith-anim-20261226\scguns_goety_compat-1.1.4-pre-smith-anim-BDC4DAA1.jar`。
- 远程服务器需上传重启；未实机验证。1.1.3 / 1.1.4 全部修复保留。
- 验证：粉碎者制造盔甲时应有 SMITH 动画（敲打/锻造动作）；武器/鞍/腻子锻造也应有 SMITH；近战 SMASH 和 idle 正常。


## 1.1.6 性能修复（2026-12-26 19:41）：随从每 tick 目标 / 附近实体查询

玩家反馈：随从每 tick 都在查询周围所有目标，导致服务器卡顿。18:15 profile 复核（除已修的 Crusher/MakeLove/训练热点外）：

- `IOwned.targetingTick` **3,796 ms** / 2,687 ticks inclusive，其中 `Level.getEntitiesOfClass` **1,620 ms**、`isAllyWith` 272 ms。`targetingTick` 虽用 `(tickCount + id) % 2` 只跑一半 tick，但每 2 tick 仍为每个随从查询 **FOLLOW_RANGE 内所有 Mob**（找被攻击的盟友 + 找“目标是我主人”的其他 Owned）。
- `NearestAttackableTargetGoal.canUse` **3,640 ms** inclusive（其中 `SummonTargetGoal.canUse` 1,412 ms）；目标 goal 有 randomInterval 5/10，但随从多了每 tick 累计仍很大。
- `AvoidEntityGoal.canUse` **2,248 ms**（骷髅仆从躲狼等）；`AvoidEntityGoal` 没有 randomInterval，**每 tick** 都 `getEntitiesOfClass`。
- `EntityGetter.getEntitiesOfClass` 总量 9,368 ms / 2,687 ticks。

### 修法（三个 mixin，只作用于 `IServant`）

1. **`OwnedTargetScanThrottleMixin`**（`@Mixin(IOwned.class)`）
   - `@Redirect` `targetingTick` 里的 `Level.getEntitiesOfClass`：对 `IServant` 只在 `(tickCount + id) % 10 == 0` 时真正查询；其它 tick 返回空列表。
   - `targetingTick` 里的 cheap 检查（无效目标清理、复制主人目标、ownerCheck 等）**保持每 tick 不变**；只是把昂贵的“扫描附近所有 Mob”从每 2 tick 降到每 10 tick。
   - 预期 `targetingTick` 的实体查询成本约 **1/5 → 1/10 下降**（仍保留防守反应，最多延迟 0.5 s）。
2. **`ServantTargetGoalThrottleMixin`**（`@Mixin(NearestAttackableTargetGoal.class)`，SummonTargetGoal 通过 super.canUse 一并覆盖）
   - `canUse` 返回 false（没找到目标）后，对该 goal 实例设置 **10 tick 冷却**；冷却内直接返回 false，不调用 findTarget / getEntitiesOfClass。
   - 找到目标（true）时立即正常开始 goal，并清除冷却；不会延迟已发现目标的攻击。
3. **`ServantAvoidGoalThrottleMixin`**（`@Mixin(AvoidEntityGoal.class)`）
   - 对 `IServant` 的 `AvoidEntityGoal.canUse` 同样在“没有发现要躲避的实体”后缓存 10 tick；发现要躲避的目标时立即正常开始。

- 只影响 Goety servants（`IServant`）；主世界其它 mob、非 Goety 实体不变。
- 代价：目标/躲避反应最多延迟 0.5 s；目标寻找成功后没有延迟。`SummonTargetGoal` 的 hostile 过滤等外层检查不变。
- 预期可消掉 profile 里 target/avoid 相关的数秒实体查询（3.6 s + 2.2 s + targetingTick 1.6 s 的大头），但完整效果需要新 profile 验证。

### 构建/部署
- 版本 1.1.6；`scguns_goety_compat-1.1.6.jar` **65,070 B**，SHA-256 **`48182AC35775D7D49AE329A9BCC9747E0154466319B7114AD74282F5D6ED4AFA`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.6.jar` / `E:\mod\dist\scguns_goety_compat-1.1.6.jar`；旧 1.1.5 备份：`E:\mod\backups\goety-target-throttle-20261226\scguns_goety_compat-1.1.5-pre-target-throttle-6D8C75BC.jar`。
- 远程服务器需上传重启；未实机验证；1.1.3 / 1.1.4 / 1.1.5 全部修复保留。
- 验证：随从仍能正常寻找并攻击敌对目标；同主随从仍会替主人/盟友防守；骷髅仆从仍会躲避狼；目标发现后没有明显 0.5 s 延迟（只对“未发现”的重复查询限流）。


## 1.1.7 紧急修复（2026-12-26 19:46）：1.1.6 启动崩溃（@Shadow 继承字段）

`latest.log` 19:44:32 显示 1.1.6 启动失败：
```
[FATAL] [mixin/]: Mixin apply for mod scguns_goety_compat failed ... ServantTargetGoalThrottleMixin
InvalidMixinException: @Shadow field mob was not located in the target class
net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
```
原因：`mob` 字段实际声明在父类 `TargetGoal`，Mixin 的 `@Shadow` 只解析目标类自身声明的字段，不会解析继承字段（No refMap loaded 下也不会重映射）。

修法（1.1.7）：
- 删除 `ServantTargetGoalThrottleMixin` 里的 `@Shadow Mob mob`；
- 新增 **`TargetGoalMobAccessor`**（`@Mixin(TargetGoal.class)` + `@Accessor("mob")`）直接访问 `TargetGoal` 自身字段；
- `ServantTargetGoalThrottleMixin` 通过 `(TargetGoalMobAccessor)(Object)this` 取 mob，其余限流逻辑不变；
- `ServantAvoidGoalThrottleMixin` 的 `mob` 字段是 `AvoidEntityGoal` 自身声明，保留 `@Shadow`；
- `OwnedTargetScanThrottleMixin`（IOwned 接口 mixin）未报错。

构建/部署：
- `scguns_goety_compat-1.1.7.jar` **65,616 B**，SHA-256 **`602BCE7775BF06BA5E0E61897A8417EBFFE4D8A44A3DC4D45D9123B28CDA3501`**。
- 已替客户端/E:\Server\mods/dist；坏的 1.1.6 备份：`E:\mod\backups\goety-target-throttle-fix-20261226\scguns_goety_compat-1.1.6-crashed-mixin-48182AC3.jar`。
- 1.1.7 尚未实机启动验证（需要重新启动客户端确认无后续 mixin 错误）。


## 1.1.8 性能/功能修复（2026-12-26 20:06）：粉碎者背包满后不把多余锭放回箱子、无法继续工作

玩家反馈：粉碎者背包满了不会把多余材料放进箱子，导致无法工作。对照 1.20.1 2.5.62.2 源码确认这又是一项 **1.21.1 移植未跟上的 1.20.1 修复**：

- 1.20.1 `CrusherServant.chestGoal()` 注册了 **`StoreSmeltedGoal`**（1.21.1 源码里完全没有）：当背包**没有空格**时，走到绑定的 dump/普通箱子，把多余的**已冶炼矿物**（`Tags.Items.INGOTS` / `GEMS` / `NUGGETS` 且 `!canBeSmelted`）存入箱子；每种物品保留一个最大/最靠前的堆叠（`isKeptStack`）。
- 1.20.1 `SmeltingGoal` 有 `canSmeltStack`（数量>1 时确认结果放得下）且 `onSmelt` 溢出时 `spawnAtLocation` 掉到地上；1.21.1 的 `onSmelt` 在背包放不下时**静默丢弃产物**，`canStartFurnaceUsing` 也不检查输出空间。
- 1.20.1 `CrusherServant.LootOreGoal` 的 `canTake`：可熔炼原料只要有空间就拿；其它 crafting ingredient 需要 **≥4 个空格**（`MIN_FREE_SLOTS_FOR_INGREDIENTS`）。1.21.1 没有这条规则，所以 StoreSmelted 刚腾出一格，LootOre 又会把锭当 crafting ingredient 拿回来。

### 1.1.8 修法（把 1.20.1 对应逻辑回移到 1.21.1）

1. **`CrusherStoreSmeltedGoal`**（新 goal，`extends IllagerStoreChestGoal<CrusherServant>`）
   - 仅在背包无空格时启动；到绑定箱子存入多余冶炼矿物；保留每种一份最大堆叠；`insert` 先合并同类堆叠再填空格。
   - 由 `CrusherStoreSmeltedGoalMixin` 在 `CrusherServant.chestGoal()` TAIL 以优先级 5 加入（与 1.20.1 一致）；通过 `MobGoalSelectorAccessor` 取 `Mob.goalSelector`。
2. **`CrusherSmeltingOverflowMixin`**（`CrusherServant$SmeltingGoal`）
   - `canStartFurnaceUsing`：使用 1.20.1 的 `canSmeltStack` 逻辑（数量>1 必须能放下输出）；
   - `onSmelt`：照 1.20.1 实现，放不下的部分 `spawnAtLocation` 掉在地上，不再凭空消失；取消原版直接丢弃的实现。
   - `mob` 从父类 `MobFurnaceGoal.mob`（public）通过 cast 读取。
3. **`CrusherLootOreSlotGuardMixin`**（`CrusherServant$LootOreGoal.chestInteract`）
   - `@Redirect` `SimpleContainer.canAddItem(ItemStack)`：能熔炼的原料照常拿；不可熔炼的 crafting ingredient 需要 ≥4 个空格才拿。防止刚从箱子存出的锭被 LootOre 立即拿回来形成循环。

- 仅影响 CrusherServant；其它仆从不变。1.21.1 source 3.2.3 没有这些代码，3.2.4 jar 同样没有；1.20.1 2.5.62.2 已有。
- 验证点：背包满（尤其全是锭/宝石）时，粉碎者会去绑定箱子存多余锭 → 腾出空间 → 继续从箱子拿原矿并熔炼；箱子满/无箱时，熔炼溢出掉在地上不会消失；锭不会被 LootOre 立刻拿回。

### 构建/部署
- 版本 1.1.8；`scguns_goety_compat-1.1.8.jar` **73,526 B**，SHA-256 **`9157813E96A8CDAF97E2A6741670371BD2AF3BDB3AECE54A4ACDA5C51C29D01C`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.8.jar` / `E:\mod\dist\scguns_goety_compat-1.1.8.jar`；旧 1.1.7 备份：`E:\mod\backups\goety-crusher-full-inventory-20261226\scguns_goety_compat-1.1.7-pre-crusher-full-602BCE77.jar`。
- 远程服务器需上传重启；未实机验证；1.1.3–1.1.7 全部修复保留。


## 1.1.9 修复（2026-12-26 20:18）：粉碎者把弓/成品装备当材料无限拿取，塞满背包无法锻造

玩家反馈：弓这类会被粉碎者当材料拿取；原因可能是斯巴达武器（Spartan Weaponry）的重弩等更高级武器配方；然后背包满格无法制作新装备/武器。

### 确认原因
- 检查 modpack 里 `spartan_weaponry_unofficial` 的配方：**所有 `heavy_crossbow_*_strengthened` 配方都使用 `minecraft:bow` 作为材料**（`"D": {"item": "minecraft:bow"}`），同时还有锭、木板、tripwire hook、handle。
- `CrusherServant.isCraftingIngredient` 遍历所有 CRAFTING 配方；因此 `minecraft:bow` 对它返回 true；`LootOreGoal.chestInteract` 于是会把绑定箱子里**每一把弓都拿走**。
- `validWeapon(bow)` 为 false（只认 TieredItem/CrossbowItem/十字弓 tag/斧/tag 等），所以弓既不会被 EquipWeaponGoal 装备，也不在 StoreSmeltedGoal 的“已冶炼矿物”清理范围里；而 `ForgeWeaponGoal.allyNeedsWeapon` 对非 TieredItem（如重弩）的 `isBetterTier` 为 false，通常也不会真的需要反复大量做这些武器 → 弓只进不出，塞满背包，ForgeArmor/ForgeWeapon 无法放成品 → 停止工作。
- 1.20.1 同样有 `isCraftingIngredient`，但 1.20.1 的 `LootOreGoal` 有 4 空格限制；仍会最多堆到 32 格弓。1.21.1 + Spartan 食谱下问题更明显。

### 1.1.9 修法
1. **`CrusherLootFilters`**：
   - `isFinishedEquipment(stack)`：ArmorItem、`ProjectileWeaponItem`（含 BowItem/CrossbowItem）、TridentItem、ShieldItem、`CrusherServant.validWeapon`、剑/镐/锹/锄 tag、盔甲 tag。
   - `isExcessBow(stack)`：`ProjectileWeaponItem` 但 `!validWeapon(stack)`（原版/modded 弓、长弓；十字弓/重弩仍算 validWeapon，不当作多余弓）。
2. **`CrusherLootOreSlotGuardMixin`**（原来只做 4 空格限制）：
   - 对不可熔炼的 crafting ingredient，在 4 空格限制之外：若目标是 `isFinishedEquipment`，且背包里**已有同种物品**（`inventory.countItem(item) > 0`）→ 不拿。
   - 即：**成品装备最多留 1 份/1 把**；因此弓最多拿 1 把（足够 heavy crossbow 配方），不会把一箱子弓都搬进背包。
3. **`CrusherStoreSmeltedGoal`** 扩展：
   - 背包满（0 空格）时除了存入多余已冶炼矿物，还会把**多余的弓**存入绑定箱子，**保留第一把弓**（`isKeptBow`），多余的清掉 → 已经塞满弓的存档也能自愈。
   - 十字弓/重弩（validWeapon）不当作 excess bow 清理；ForgeWeapon/EquipWeapon 正常。

### 构建/部署
- 版本 1.1.9；`scguns_goety_compat-1.1.9.jar` **74,874 B**，SHA-256 **`730ED0BD8B0FC22680C7E6F41B29E741D629097593B8C17DD2799E19617A987B`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.9.jar` / `E:\mod\dist\scguns_goety_compat-1.1.9.jar`；旧 1.1.8 备份：`E:\mod\backups\goety-crusher-bow-hoard-20261226\scguns_goety_compat-1.1.8-pre-bow-hoard-9157813E.jar`。
- 远程服务器需上传重启；未实机验证；1.1.3–1.1.8 全部修复保留。
- 验证：粉碎者从箱子最多拿 1 把弓（不再一箱弓全拿）；满背包时多余弓会存回绑定箱并保留 1 把；仍能拿锭/原矿/其它材料；有合适材料+盟友需求时仍可用 1 把弓合成重弩；背包满时 StoreSmelted 仍清多余锭。


## 1.1.10 修复（2026-12-26 20:23）：粉碎者被木棍/线/绊线钩等所有合成材料塞满

玩家补充：不只锭/宝石/粒，木棍、线、绊线钩这类合成材料也会占满粉碎者背包。

### 1.1.10 把 1.1.8/1.1.9 的“只清矿物/只限成品装备”推广到所有不可熔炼合成材料
1. **`CrusherLootOreSlotGuardMixin`**
   - 非可熔炼的合成材料统一保留 **8 个空格**（从 4 提到 8，给熔炉/工作台/成品留空间）；
   - 同类不可熔炼材料最多拿 **1 个满堆叠**：不可堆叠物品（弓/武器/盔甲）已有 1 个就不再拿；可堆叠材料（木棍/线/绊线钩等）已有堆叠未满时最多补到 1 个满堆叠，不会拿第二堆。
   - 可熔炼原料（原矿/粗矿）仍照常拿取，不受此限制。
2. **`CrusherStoreSmeltedGoal`** 扩展
   - 背包满（0 空格）时，除多余已冶炼矿物外，还会存入：
     - 多余的**不可熔炼合成材料**（木棍、线、绊线钩、木板、手柄等）——每种保留一份堆叠，多余堆叠存入绑定箱；
     - 多余的**弓**（保留第一把）——1.1.9 行为；
   - 不存入**可熔炼原料**（留给熔炉烧）、不存入**成品装备/武器/盔甲**（留给 Equip 目标）。
   - 这样原来已经被多组木棍/线等塞满的存档，也会在背包满时自动清掉多余堆叠。
3. 与 1.1.9 的弓限量（最多一把）、1.1.8 的锭/宝石/粒存入、Smelting 溢出掉落配合：背包不会再被单一/少数合成材料长期占满，熔炼和锻造能继续。

### 构建/部署
- 版本 1.1.10；`scguns_goety_compat-1.1.10.jar` **74,989 B**，SHA-256 **`334FE0504B1828A720A03670EAC8A703B68622586242AB0B5C48ED205059F31C`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.10.jar` / `E:\mod\dist\scguns_goety_compat-1.1.10.jar`；旧 1.1.9 备份：`E:\mod\backups\goety-crusher-general-ingredients-20261226\scguns_goety_compat-1.1.9-pre-general-ingredients-730ED0BD.jar`。
- 远程服务器需上传重启；未实机验证；1.1.3–1.1.9 全部保留。
- 验证：带多组木棍/线/绊线钩/木板的箱子，粉碎者每种最多拿 1 堆（不是无限拿）；背包满时多余堆叠会回存绑定箱；原矿/锭仍正常；弓最多 1 把；锻造可继续。


## 1.1.11 紧急修复（2026-12-26 20:34）：1.1.10 后粉碎者不制作装备、一直站在箱子上

玩家反馈：更新 1.1.10 后，粉碎者完全不做装备，一直站在箱子上面卡着。

### 根因（1.1.10 引入）
1. 1.1.10 把不可熔炼材料的“保留空格”从 4 提到 **8**，并把“是否可拿”的判断只放在 `LootOreGoal.chestInteract()` 的 `@Redirect(canAddItem)` 里。
2. 1.21.1 的 `LootOreGoal.canUse()` 没有 1.20.1 的 `hasAnythingToTake(serverLevel)` 检查：
   - 当背包只剩 4–7 个空格（不满足 8 空格）或同类材料已达上限时，`canUse()` 仍返回 true（箱子有可匹配物品、距离够）；
   - 粉碎者走到/站在箱子上，`chestInteract` 因 guard 拒绝全部物品，什么也不拿；`tick` 调 `stop()` 后下一 tick `canUse()` 又 true → 反复走箱子；
   - `LootOreGoal` 优先级 **6**，压住 `ForgeArmorGoal`（7）和 `ForgeWeaponGoal`（8），所以完全不做装备。
3. 另外 1.1.10 的 StoreSmeltedGoal 对不可熔炼材料使用 `isKeptStack`（满堆叠会全部存走），可能把仅有的一整组木板/木棍/绊线钩存走，导致没材料可锻造。

### 1.1.11 修法
1. **恢复 1.20.1 的 4 空格阈值**（`MIN_FREE_SLOTS_FOR_INGREDIENTS = 4`）——4 格足够放一个成品并保留工作空间，不会把正常背包状态卡死。
2. **补上 1.20.1 的 `hasAnythingToTake`**（`CrusherLootOreSlotGuardMixin` 在 `LootOreGoal.canUse` RETURN 处）：
   - 用与 `chestInteract` 完全相同的 canTake 规则检查绑定箱；若没有任何可拿物品 → `canUse=false`；
   - 不会再因为“canUse=true 但 chestInteract 一个都不拿”而站在箱子上；把优先级让给 ForgeArmor/ForgeWeapon。
3. **`CrusherStoreSmeltedGoal`**：
   - 不可熔炼合成材料改用 `isKeptIngredientStack`：**即使是一整组也保留一组**，只把**多余的同种堆叠**存入箱子；
   - 不再把仅有的一组木板/木棍/绊线钩等存走；多余锭/宝石/粒与多余弓逻辑保留。
   - 可熔炼原料不存；成品装备不存。

### 构建/部署
- 版本 1.1.11；`scguns_goety_compat-1.1.11.jar` **76,196 B**，SHA-256 **`BCF3AB0432A4A76A30E950293001C5F1C5635F28701E7CF4C1206FE6C50B00D6`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.11.jar` / `E:\mod\dist\scguns_goety_compat-1.1.11.jar`；坏的 1.1.10 备份：`E:\mod\backups\goety-crusher-stuck-fix-20261226\scguns_goety_compat-1.1.10-broken-lootore-stuck-334FE050.jar`。
- 远程服务器需上传重启；未实机验证；1.1.3–1.1.9 全部保留。
- 验证：粉碎者不再长时间站在箱子上；背包有 4 格以上时会正常拿可拿材料、做装备/武器；木棍/线/绊线钩仍每种最多 1 组（多余回存箱）；不含仅一组材料被存走。



## 1.1.13 新增（2026-12-27 14:44）：Goety 近战随从用枪（受限枪械白名单）

> **1.1.14 起默认关闭**：近战仆从用枪现在是 opt-in——`melee_servant_guns_enabled` 默认 `false`，近战仆从默认不能拿枪/用枪，远程仆从不受影响。要启用 1.1.13 节的僵尸/卫道士近战枪械，请把该配置改为 `true`；详见文末 1.1.14 节。



玩家要求：让 Goety 近战随从也支持使用枪械，但需要限制可用枪械。1.1.12 初版默认开放 `mountaineer_servant` 与 `vindicator_chef_servant`；玩家指出 **mountaineer 只用登山镐（特殊武器）、vindicator_chef 不渲染武器模型**，因此 1.1.13 已把这两个从默认名单移除，改为默认**僵尸类近战仆从**（按玩家提示参考僵尸类）；同时保留标准 `vindicator_servant`。

### 默认开放哪些近战随从

新实体标签 `#scguns_goety_compat:melee_gun_servants`，默认：

- `goety:vindicator_servant`（卫道士随从）——标准 `IllagerServantModel`，有手持物品层，沿用 1.1.12 的姿态 mixin；
- `goety:zombie_servant`（僵尸仆从）
- `goety:husk_servant`（尸壳仆从）
- `goety:frayed_servant`（干瘪仆从）
- `goety:jungle_zombie_servant`（丛林僵尸仆从）
- `goety:zombie_vindicator`（僵尸卫道士随从）

僵尸类这些类型都继承 `ZombieServant`（`Summoned`、`canHaveWeapon()=true`；`ZombieVindicatorServant` 继承 `AbstractZombieVindicator extends ZombieServant`），且使用 `HumanoidMobRenderer` → 自带 `ItemInHandLayer`，会渲染手里的枪；`ZombieVindicatorRenderer` 也显式添加了 `ItemInHandLayer`。原有的 `gun_servants` 远程标签不变（远程骷髅/掠夺者等不受影响）。

**未默认启用**：
- `goety:vindicator_chef_servant`：不渲染武器模型（1.1.13 移除）；
- `goety:mountaineer_servant`：只用登山镐/冰斧特殊武器（1.1.13 移除）；
- `goety:vanguard_servant`、`goety:piker_servant`、`goety:crusher_servant`、`goety:imperial_guard_servant`、`goety:royal_guard_servant`、`goety:blackguard_servant`、`goety:rogueguard_servant`：`canHaveWeapon=false`（有的还没有手持物品层）；
- `goety:drowned_servant` / `goety:frozen_zombie_servant`：分别是三叉戟/雪球远程特殊目标，保留原行为；
- 其它特殊模型/职业（`zombie_villager_servant` 等）未纳入；需要时可在数据包标签里加，但模型姿态不一定适配。

### 给枪 / 收回 / 行为

与远程随从完全一样：主人**主手拿枪右键**自己的近战随从（副手别拿魔杖）；旧主手武器掉落、死亡必掉返还枪、创造不消耗；换回剑/斧/冰斧等原近战武器就恢复原近战 AI。没有目标时近战随从继续原空闲/工作行为；有目标且持允许的枪时 `ServantGunAttackGoal`（priority 0）接管移动/瞄准/点射/装填/换弹，原近战 goal（priority 4）被 MOVE/LOOK 锁定；目标死亡/失效或枪被换走后松开。

走位沿用 `Style.BOW` 的通用弓类走位（15 格接近、停步、侧移、持续看向目标；不要求每 tick 有视线），开火/点射/换弹循环与远程随从共用；瞄准 10 tick 门槛、3–8 发短点射、BURST 用枪自己配置、打空按 `reloadTimer` 真实装填。目标锁敌、主人命令 (`Summoned.setPriorityTarget`)、受击反击、同主/同队保护、枪弹穿过友军等现有机制全部沿用。

### 枪械限制（默认只允许近距离/常规枪）

**默认允许的 `Gun.WeaponType`**：`pistol`、`magnum`、`smg`、`shotgun`（共 48 把；例：flintlock_pistol、defender_pistol、greaser_smg、blunderbuss、boomstick、combat_shotgun、fencer_thumper、repeating_musket 等）。

**默认拒绝**：
- 类型为 `rifle`、`lmg`、`sniper`、`heavy`、`flamethrower`、`shock`、`plasma`、`laser`、`special` 的枪；
- `#scguns:heavy_weapon` 标签里的枪（即使类型在允许表里也拒绝）；
- `#scguns:entity_blacklisted_gun` 标签里的枪（`melee_servants_respect_entity_gun_blacklist=true`，例：super_shotgun、inquisitor、umax_pistol、red_raydar、locust、bazooka 类等）；
- 对**所有**随从原本就拒绝的：能量枪 (`IEnergyGun`)、空气枪 (`IAirGun`)、奥斯本弹枪 (`MobGunFire.isOsborneRound`)。
- 远程随从（骨架/掠夺者等）**不受**这份近战白名单影响，仍按旧规则使用所有非能量/空气/奥斯本枪。

**配置**：`config/scguns_goety_compat-common.toml` 的 `servant_guns` 节新增：

```toml
	# Gun weapon types ... that Goety MELEE servants may use.
	# Default: pistol, magnum, smg, shotgun. Add e.g. "rifle" if you want melee servants to use rifles too.
	melee_servant_weapon_types = ["pistol", "magnum", "smg", "shotgun"]
	# If true, melee servants also refuse guns in #scguns:entity_blacklisted_gun.
	melee_servants_respect_entity_gun_blacklist = true
```

把 `"rifle"` 加进列表后允许数从 48 变为 71（仍然排除 `entity_blacklisted_gun` / `heavy_weapon` 以及上表其它类型）；想放开 `lmg`/`sniper` 等也可自行加（不建议）。被拒绝的枪右键时服务端提示 `message.scguns_goety_compat.melee_gun_disallowed`（中文“该近战随从不能使用这种枪械。”），不会换枪/不消耗物品。

### 动画 / 姿态

- `vindicator_servant`：新增客户端 mixin `MeleeGunServantArmPoseMixin`（仅 VindicatorServant）：持枪战斗返回 `CROSSBOW_HOLD`、装填（`isUsingItem()`）返回 `CROSSBOW_CHARGE`、空闲返回 `NEUTRAL`；模型 `IllagerServantModel` 直接复用弩姿态动画；`IllagerServantModelMixin` 的左手持枪镜像也覆盖它（`GunPoseSupport` 同时识别两个标签，并用 `isSupportedGunFor` 判断当前枪是否允许）。
- 僵尸类：`ZombieServantModel`（zombie/husk/frayed）、`VillagerServantModel`（zombie_vindicator）、`PlayerZombieModel`（jungle_zombie）会在各自 `setupAnim` 最后调用 `AnimationUtils.animateZombieArms` 覆盖手臂；新增 `ZombieGunServantArmPoseMixin`、`ZombieVindicatorGunArmPoseMixin`、`PlayerZombieGunArmPoseMixin` 在 `setupAnim` **TAIL** 调用 `GunPoseSupport.applyHumanoidGunPose`，按主手方向重新套用 `CROSSBOW_HOLD`（`isAggressive`）或 `CROSSBOW_CHARGE`（`isUsingItem`），仅对持有允许枪的 gun servant 生效；空闲/非枪保持原 zombie 手臂动作。
- 1.1.12 的 `VindicatorChefGunArmPoseMixin` 已删除（该类型不渲染武器模型，不再默认支持）；`MeleeGunServantArmPoseMixin` 不再针对 `MountaineerServant`。

### 关键文件

- `GoetyServantGuns.java`：`MELEE_GUN_SERVANTS`、`isGunServantType`/`isMeleeGunServant`/`isSupportedGunFor`；`isEligibleServant` 接受两标签；mob 相关 `isSupportedGun` 调用统一 `isSupportedGunFor`；近战走位 `Style.BOW` 半径 15。
- `GunPoseSupport.java`：`applyHumanoidGunPose`（僵尸类姿态）；`Config.java`：两个配置项；`lang/*.json`：拒绝提示；`data/.../tags/entity_type/melee_gun_servants.json`：6 个默认 ID。
- 新客户端 mixin：`MeleeGunServantArmPoseMixin`、`ZombieGunServantArmPoseMixin`、`ZombieVindicatorGunArmPoseMixin`、`PlayerZombieGunArmPoseMixin`。

### 构建/部署

- 版本 1.1.13；`scguns_goety_compat-1.1.13.jar` **82,660 B**，SHA-256 **`281952486A7CA69FEF94FC9EF301B7E05290F6EA68DC0268E36F3BDDDD5CD187`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.13.jar` / `E:\mod\dist\scguns_goety_compat-1.1.13.jar`；旧 1.1.12（默认名单错误）备份：`E:\mod\backups\goety-melee-gun-servants-20261227\scguns_goety_compat-1.1.12-wrong-melee-list-0DF485AC.jar`。
- 远程服务器需上传 1.1.13 并重启；未实机验证。
- 验证建议：给 `zombie_servant` / `husk_servant` / `frayed_servant` / `jungle_zombie_servant` / `zombie_vindicator` 一把 `flintlock_pistol` 或 `greaser_smg`，确认其持枪瞄准/点射/装填时手臂为持弩/装填姿态（不是僵尸挠臂），左右手变种正常；给 `vindicator_servant` 同样正常；给 `big_bore`（heavy/实体黑名单）或 `arc_worker`（shock）应提示拒绝；远程骷髅步枪仍应允许；换回剑/斧恢复近战。`mountaineer_servant` / `vindicator_chef_servant` 现在默认不再接受枪。


## 1.1.14 调整（2026-12-27 14:55）：近战仆从用枪默认关闭（opt-in）

玩家要求：让近战仆从默认无法使用枪械，并把“近战仆从可用枪械”配置选项默认关闭。

- 新增配置项（`config/scguns_goety_compat-common.toml`，`servant_guns` 节）：
  ```toml
  melee_servant_guns_enabled = false
  ```
  **默认 `false`**：默认情况下，所有 `#scguns_goety_compat:melee_gun_servants` 标签里的近战仆从（`vindicator_servant`、`zombie_servant`、`husk_servant`、`frayed_servant`、`jungle_zombie_servant`、`zombie_vindicator`）都不能接受或使用枪械。远程仆从（`#scguns_goety_compat:gun_servants`：骷髅/掠夺者等）**不受影响**，仍然照旧可用枪。
  - 默认关闭时，主人拿枪右键近战仆从会被服务端拒绝并提示 `message.scguns_goety_compat.melee_guns_disabled`（“已关闭近战随从用枪（可在 scguns_goety_compat-common.toml 的 melee_servant_guns_enabled 开启）。”），不会换枪、不消耗物品；Goety 原有的剑/斧等近战换装照常。
  - 默认关闭时 `isSupportedGunFor` 对近战随从直接返回 false：不会装枪械 goal、不会用枪械姿态（`GunPoseSupport` 也为 false）、不会触发枪械目标锁/友军弹丸穿透；即使通过命令/旧存档让近战仆从拿着枪，`onEntityTick`/`EquipmentChange` 的修复路径也会移除 `ServantGunAttackGoal` 和 scguns 通用 `GunAttackGoal`（前 40 tick 每 tick、之后每 10 tick），不会开火。换回原近战武器/空手恢复原近战 AI。
- **启用方式（opt-in）**：把 `melee_servant_guns_enabled` 改为 `true`（可重启或 `/reload`？common config 建议重启；NeoForge 重新加载配置后 10 tick 内会重新安装 goal），再按 1.1.13 节的 `melee_servant_weapon_types` 白名单限制可用枪械（默认仍 `pistol,magnum,smg,shotgun`；排除 `heavy_weapon`、`entity_blacklisted_gun`、能量/空气/奥斯本）。启用后 1.1.13 的僵尸类姿态 mixin、远程/近战分离逻辑全部照常工作。
- 新增/保留的配置项：
  - `melee_servant_guns_enabled = false`（**新增，默认关**）
  - `melee_servant_weapon_types = ["pistol", "magnum", "smg", "shotgun"]`（仅启用后生效）
  - `melee_servants_respect_entity_gun_blacklist = true`（仅启用后生效）
  - `servant_guns_enabled = true`（`#gun_servants` 远程仆从总开关，保持原默认）
- 代码点：`Config.MELEE_SERVANT_GUNS_ENABLED`（默认 false）；`GoetyServantGuns.onInteractWithServant` 的 `meleeDisabled` 提示/拒绝；`isSupportedGunFor` 在 melee 分支第一道 gate 检查该配置，所有 goal/姿态/目标锁/友伤/弹丸穿透调用都经由 `isSupportedGunFor`，所以默认关闭时不会残留任何近战枪械行为；`isEligibleServant` 仍识别标签以便清理旧 goal，而不是把带枪近战仆从直接放给 scguns 通用枪手 AI。

### 构建/部署

- 版本 1.1.14；`scguns_goety_compat-1.1.14.jar` **83,086 B**，SHA-256 **`11EEC75787B0F986209979ADA0CDB6FDE084014ADBFE044D86D023F3E9EC5E74`**。
- 已替 client mods / `E:\Server\mods\scguns_goety_compat-1.1.14.jar` / `E:\mod\dist\scguns_goety_compat-1.1.14.jar`；旧 1.1.13 备份：`E:\mod\backups\goety-melee-gun-opt-in-20261227\scguns_goety_compat-1.1.13-pre-opt-in-28195248.jar`。
- 远程服务器需上传 1.1.14 并重启；未实机验证。
- 验证建议：默认配置下拿任意枪右键僵尸/卫道士近战仆从，应拒绝并提示“已关闭近战随从用枪”，不被换装；远程骷髅仍能用枪；把 `melee_servant_guns_enabled=true` 后重启/重载，近战仆从恢复 1.1.13 的受限用枪行为；再切回 false 后旧近战枪 goal 会被移除。


### 1.1.5 补充修复（2026-12-30）：Goety 法杖在副手时攻击停顿

玩家反馈：Goety 法杖放在副手时进行攻击会停顿一段时间，怀疑是“禁用法杖攻击的数据包”导致。

- **根因**：`bettercombat_goety_staves_blacklist` 数据包用 `{ "attributes": {} }` 覆盖了 12 个 Goety 法杖的 weapon_attributes，使它们没有 attacks；但 Better Combat 2.4.0 的 `PlayerAttackHelper.isDualWielding(WeaponAttributes, WeaponAttributes)` 只判断两边 attributes 非 null 且非 two_handed，**没有检查 attacks**。于是当主手是 Better Combat 武器、副手是法杖时，Better Combat 误判为双持：`shouldAttackWithOffHand` 每两次攻击交替到副手法杖；`getCurrentAttack` 看到法杖 attacks == null 返回 null，下一次攻击无法执行 → 表现为停顿/卡刀。
- **修法**：在 scguns_goety_compat 新增可选 Better Combat 兼容 mixin `BetterCombatEmptyWeaponDualWieldMixin`（`@Mixin(PlayerAttackHelper.class)`），在 `isDualWielding(WeaponAttributes, WeaponAttributes)` HEAD 检查：任意一边 attributes 的 attacks 为 null 或长度 0 → 返回 false，不视为可双持武器。`shouldAttackWithOffHand`、`poseForPlayer`、双持攻速、服务端攻击等所有双持判断都走这个两参数方法，全部修复。
- **为什么不用 two_handed: true 数据包方案**：Better Combat 的 `PlayerEntityMixin.getItemBySlot` 会把 two_handed 的副手物品隐藏为 EMPTY（`getEquippedStack`/`getItemBySlot` 被拦），导致 Goety 看不到副手法杖，破坏副手施法/持杖。因此数据包保持 `{ "attributes": {} }` 不变，只修正双持误判。
- **可选依赖**：`bettercombat-neoforge-2.4.0+1.21.1.jar` 只加入 `libs/` 作 compileOnly，不打包；`ScgunsGoetyMixinPlugin` 检查 `bettercombat` mod 是否加载，未安装 Better Combat 时不应用该 mixin。缺 Better Combat 的客户端/服务器不会因此崩溃。
- **验证**：`gradlew build --offline` 成功；jar 内含 `BetterCombatEmptyWeaponDualWieldMixin` 且 mixin 配置已注册；jar 未打包任何 `net/bettercombat` 类；`neoforge.mods.toml` version 仍 1.1.5。未实机挥杖验证。
- **部署**：版本保持 1.1.5；新 `scguns_goety_compat-1.1.5.jar` **84,300 B**，SHA-256 **`DECF4D0A84EB187C3F05275DF163DA57F4A75563C5CF247753D0DFF7E2B866CD`**；旧 1.1.5 构建（0DA8A3C3）备份于 `E:\mod\backups\goety-staff-offhand-pause-20261230\scguns_goety_compat-1.1.5-pre-offhand-fix-0DA8A3C3.jar`；已替 client/E:\Server\mods/dist；远程服务器需上传重启。


### 1.1.5 补充修复（2026-12-30）：双手锤/镰刀与 Better Combat 的副手可见性

玩家反馈：Goety 的锤类和镰刀这类双手武器，理论上副手为空会增加攻速（Goety ItemEvents 的 Two Handed Scythe/Hammer +25%），但 Better Combat 下看起来不生效。

- **根因**：Goety 的锤/镰刀经 Better Combat 武器属性父级 `bettercombat:hammer` / `bettercombat:scythe` 解析为 `two_handed: true`。Better Combat 2.4.0 的 `PlayerEntityMixin.getItemBySlot` 在主手 two_handed 时会把 **副手**结果强制返回 `ItemStack.EMPTY`。Goety `ItemEvents.PlayerTick` 用 `player.getOffhandItem().isEmpty()` 判断是否给 `Two Handed Scythe` / `Two Handed Hammer` 的 +25% 攻速加成；副手被隐藏后该判断 **永远为 true**——不论副手是否真的空着，+25% 都会生效，而副手放东西时本来应移除加成。同时 `player.getOffhandItem().getItem() instanceof DarkStaff` 的副手法杖加成也看不到法杖。这就是“副手为空才加速”的规则不生效的原因。
- **修法**：新增可选 mixin `GoetyTwoHandedOffhandVisibilityMixin`（`@Mixin(LivingEntity.class)`，注入 `getOffhandItem()` HEAD）：当玩家主手是 Goety 的 `HammerItem` / `DarkScytheItem` / `BladeOfEnderItem` 且 Better Combat 属性 `two_handed` 时，直接从背包 `inventory.offhand.get(0)` 返回真实副手，绕过 Better Combat 的隐藏。只在 `goety` 与 `bettercombat` 都加载时应用（插件门控）。
  - 放在 `getOffhandItem()` 而不是 `Player.getItemBySlot` 上，避免与 Better Combat 自己的 `getItemBySlot` HEAD 注入争抢回调顺序。
  - Better Combat 仍认为主手是 two_handed，`isDualWielding` 为 false，不会用副手攻击/双持；只恢复 Goety 与副手相关的检查。
  - 效果：主手锤/镰刀 + **真正空副手** → Goety 的 +25% 攻速加成生效；副手放任何物品 → 加成移除（符合 Goety 原版）；副手 Dark Staff 加成恢复；空副手时不再被 Better Combat 误隐藏。
- **验证**：`gradlew build --offline` 成功；jar 含 `GoetyTwoHandedOffhandVisibilityMixin` 与 `BetterCombatEmptyWeaponDualWieldMixin`，mixin 配置已注册，未打包 Better Combat 类。
- **部署**：版本保持 1.1.5；新 `scguns_goety_compat-1.1.5.jar` **85,722 B**，SHA-256 **`F0F3201E5671D123338C9F68A3180F3E51B18387999C679A73A27B8F6330E36C`**；旧 1.1.5（DECF4D0A）备份于 `E:\mod\backups\goety-twohanded-offhand-20261230\scguns_goety_compat-1.1.5-pre-twohanded-fix-DECF4D0A.jar`；已替 client/E:\Server\mods/dist；远程服务器需上传重启；未实机验证。
