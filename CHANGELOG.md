# scguns_goety_compat 更新日志

## 1.1.5

本版本合并了此前 1.1.1–1.1.14 的全部更新（性能优化、近战随从用枪及配置、粉碎者等修复）。

### Goety 仆从性能优化

- **不祥火盆 / 兵营训练**：缓存训练产物 getTrainedMob，并缓存训练条件、ModIllagerType 判断与目标结果 1 秒；队伍训练时不再每 tick 重扫多方块结构。
- **粉碎者配方查询**：缓存 isCraftingIngredient / canBeSmelted 30 秒（配方重载自动失效），不再对箱子的每个格子、每 tick 重跑整套配方匹配。
- **灾厄村民繁殖**：缓存同伴/空床判断，限制繁殖寻路更新频率，消除工作/繁殖目标之间的来回卡顿。
- **卫道士厨师**：缓存烹饪/配方判断并过滤无用食材，停止反复把生食拿进/放回箱子。
- **目标、躲避与守卫扫描**：对仆从的 NearestAttackableTargetGoal、AvoidEntityGoal 和 IOwned.targetingTick 查询加 10 tick 冷却/分摊；已发现目标不延迟，只限制“没找到目标”时的重复实体查询。
- **枪械仆从**：枪械射程只在主手变化/每 40 tick 刷新，跳过非仆从实体和多余的 goal 扫描，调试日志不再构造无用字符串。

### 近战仆从可用枪械（默认关闭，可配置）

- 新增配置 **servant_guns.melee_servant_guns_enabled = false**：**默认关闭**。关闭时近战仆从不能接受或使用枪械，右键会被拒绝并提示；不会安装枪械 goal/姿态/目标锁，已有的近战枪械 goal 会被自动清理；Goety 原本的近战行为不变。
- **远程随从不受影响**：#scguns_goety_compat:gun_servants 的骷髅、掠夺者等仍按原规则使用枪械；servant_guns_enabled 保持默认 true。
- 将该配置改成 true 后，启用 #scguns_goety_compat:melee_gun_servants 默认名单（vindicator_servant、zombie_servant、husk_servant、frayed_servant、jungle_zombie_servant、zombie_vindicator）的受限用枪：
  - 可配置允许的枪械类型 **melee_servant_weapon_types**，默认 ["pistol", "magnum", "smg", "shotgun"]；
  - 默认排除 heavy_weapon 标签、entity_blacklisted_gun 标签里的枪（melee_servants_respect_entity_gun_blacklist = true），以及能量枪、空气枪和奥斯本弹枪；
  - 想要步枪等其它类型，在 melee_servant_weapon_types 里加 "rifle" 等即可；狙击、轻机枪、重武器、火焰、电击、等离子、激光、特殊类型默认不允许；
  - 开启后近战随从复用点射/装填/换弹逻辑与 15 格走位；僵尸类模型有持枪瞄准/装填姿态（Vindicator 也有）。
- mountaineer_servant（只用登山镐特殊武器）和 vindicator_chef_servant（不渲染持握武器模型）**未默认支持**；其它 canHaveWeapon=false 或特殊模型近战仆从也未纳入。

### 其它近期修复

- **粉碎者满背包**：自动把多余的锭/宝石/粒、多余的非熔炼合成材料（木棍、线、绊线钩等）以及多余弓存入绑定箱，腾出空间继续熔炼和锻造；不再把唯一的材料或成品装备存走。
- **粉碎者材料囤积**：弓/成品装备同类最多留 1 份；不可熔炼合成材料每种最多 1 堆，并保留 4 格以上空位，避免背包被材料塞满。
- **稳定性**：修复目标限流 mixin 访问继承字段导致的 1.1.6 启动崩溃；补齐 Sable 可选 API 审计脚本，并修复电击线圈在未安装 Sable 时的崩溃（scguns 1.2.6）。

- 修复 Goety 法杖在副手时与 Better Combat 主手武器冲突导致的攻击停顿：Better Combat 把没有攻击段的空武器属性当作可双持副手武器，交替到法杖时没有可执行攻击而停顿；新增可选 Better Combat 兼容 mixin，把没有攻击段的武器属性排除出双持判定。法杖仍在黑名单中，不触发 Better Combat 攻击，也不影响副手施法。

- 修复 Goety 双手锤类/镰刀（以及原版 Better Combat 双手武器）与 Better Combat 的副手可见性兼容问题：Better Combat 会在主手为 two_handed 武器时把 getItemBySlot 的副手结果隐藏为 EMPTY，导致 Goety 的 player.getOffhandItem().isEmpty() 永远为 true——副手为空才加的 +25% 双手攻速实际变成无条件生效，副手 Dark Staff 的加成也看不到；新增可选 mixin 让这些 Goety 双手武器通过 getOffhandItem 返回真实副手，恢复“仅副手为空才加速”和副手物品检查。

配置位置：config/scguns_goety_compat-common.toml，servant_guns 节。
