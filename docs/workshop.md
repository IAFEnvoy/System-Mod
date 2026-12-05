# 装备工坊：维修、强化与分解

模块类型与内置配置 ID 均为 `system:workshop`，客户端实现也是 `system:workshop`。它已加入默认模块 tag。管理员可用现有的 `/system module add/remove` 控制是否开放。

工坊提供主手单件维修、强化和分解。分解支持确定产物预览和持久订单，详见[装备分解](salvage.md)。

在主手拿一件受损装备，点击“维修报价”，或在系统对话框输入 `/repair`、`/维修`。确认时扣除费用，恢复报价所示的耐久。发布包的默认规则恢复全部耐久。

## 模块定义

路径：`data/<namespace>/system/system_module/<path>.json`。

```json
{
  "order": 45,
  "server": {
    "type": "system:workshop",
    "repairs": "#system:default",
    "salvage": "#system:equipment",
    "upgrades": "#system:equipment"
  },
  "client": "system:workshop"
}
```

| server 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `type` | Identifier | 必填 | `system:workshop` |
| `costs` | Saturn Cost 数组 | 无 | 旧版统一维修费用，仅在省略 `repairs` 时读取。显式 `[]` 表示免费 |
| `salvage` | 规则 ID／tag／混合数组 | `[]` | 允许的分解规则；省略或空数组关闭分解，不影响维修 |
| `upgrades` | 规则 ID／tag／混合数组 | `[]` | 可用的强化规则，读取 `system:upgrade_rule` 的条目和标签 |
| `repairs` | 规则 ID／tag／混合数组 | 旧版 `costs` | 可用的维修规则，读取 `system:repair_rule` 的条目和标签；设置后覆盖统一维修费用 |

内置规则 `system:default` 每件收取 12 系统币，从经济模块钱包扣款。可覆盖该规则，或通过 `repairs` 选择自己的规则。修改模块参数需要重进世界或正常重启服务端。

## 报价与扣款

报价由服务端生成，同一玩家只保留最新的一份，两分钟后过期。报价绑定当前玩家连接、模块、主手栏位、原始 ItemStack 对象和包含组件的完整快照。切换栏位、替换物品、消耗耐久或修改组件后，旧报价被拒绝。登出、关闭模块或关闭服务端清理临时报价。

扣款使用现有 CommerceCosts 与 Saturn CostPayment；提供给物品费用的 Container 排除维修目标所在栏位，避免维修物本身被当作材料。自定义 Cost 实现应遵守 CostContext.itemTarget，不应绕过付款上下文直接修改玩家背包。

确认工具先通过 Agent 执行账本持久化 RUNNING，再在游戏线程重新核对目标，并在付款前消费报价。重复点击或重启后的旧按钮不会重复扣款；付款或修复出现不确定结果时返回 EFFECT_UNKNOWN，不自动重试。报价、费用求值和背包修改在游戏线程完成，文件保存仍在存储工作线程。

| 入口 | 值 |
| --- | --- |
| 报价动作 / 工具 | `system:repair_quote` / `game.repair.quote` |
| 确认动作 / 工具 | `system:repair_confirm` / `game.repair.confirm`，仅结构化确认 |
| 报价卡片 / 模板 | `system:repair_quote` / `assets/system/cards/repair_quote.json` |
| 修复后结果 | 新的主手物品鉴定快照 |

## 强化规则

用工坊的“强化报价”或系统输入框的 `/upgrade` 预览主手单件装备的强化前后属性、等级和费用。确认时服务端会重新核对当前装备、模块权限和条目条件，再扣费并替换所选槽位内的物品。报价两分钟内有效，同一工坊运行时每名玩家只保留最新的一份报价。

服务端注册表是 `system:upgrade_rule`，定义位于 `data/<namespace>/system/upgrade_rule/<path>.json`，标签位于 `data/<namespace>/tags/system/upgrade_rule/<tag>.json`。

```json
{
  "label": "example.upgrade.iron_sword",
  "item": { "items": ["minecraft:iron_sword"] },
  "levels": [
    {
      "costs": [{ "type": "system:currency", "currency": "system:coin", "amount": 12 }],
      "bonuses": [{ "attribute": "minecraft:attack_damage", "amount": 0.5, "slot": "mainhand" }]
    }
  ]
}
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `label` | 翻译键字符串或 Component | 报价显示的规则名 |
| `item` | 原版 ItemPredicate | 用物品、标签或组件限定目标 |
| `levels` | 1～32 项数组 | 下标从 0 开始，对应强化到 1 级及以上，数组长度为上限 |
| `levels[].costs` | Saturn Cost 数组 | 每一级的实际费用，显式 `[]` 表示免费 |
| `levels[].bonuses` | 1～16 项数组 | 本级完整的强化属性，包含 `attribute`、`amount`、`slot` 及可选 `operation` |
| `bonuses[].operation` | 原版 AttributeModifier.Operation | 默认 `add_value`，也支持 `add_multiplied_base`、`add_multiplied_total` |
| `order` | int | 默认 0，未强化装备匹配多条规则时优先选择较高的可用规则，同值按 ID |
| `enabled` | boolean | 默认 `true` |
| `display_condition`、`condition`、`activity` | [条目条件](catalog-conditions.md) | 控制报价和确认时的资格 |

装备保存第一次匹配的规则 ID 和当前等级。升级时用本级属性替换上一级的强化属性，原物品上的其他属性、附魔、耐久和组件随装备保留。已经强化的装备仍按原规则升级，消耗的材料不包含被强化的物品。发布包的铁剑规则提供两级强化，每级分别需要 12／24 系统币和 3／6 铁锭。

## 维修规则

维修规则使用 `system:repair_rule` 注册表，定义物品谓词、费用和一次报价恢复的耐久数量。

```json
{
  "item": { "items": ["minecraft:iron_pickaxe"] },
  "costs": [{ "type": "system:currency", "currency": "system:coin", "amount": 4 }],
  "restore": "repair_damage * 0.5",
  "order": 10
}
```

路径为 `data/<namespace>/system/repair_rule/<path>.json`，标签在 `data/<namespace>/tags/system/repair_rule/<tag>.json`。匹配多条启用的规则时，先用 `order` 最高的一条，同值按 ID 排序，再检查该规则的条目条件。显式空 `repairs` 列表关闭维修，其他工坊操作仍可使用。

`restore` 省略时恢复全部当前损耗。表达式可读取 `repair_damage`（损耗点数）、`repair_max_damage`（最大耐久）和 `repair_durability`（剩余耐久比例）。使用确定性公式，结果向下取整并限制在当前损耗内。零修复量不出报价。费用的 Saturn 数字提供器也能读取这三个值，另有 `repair_amount` 表示本次报价实际恢复的点数。确认会重新核对条件和主手快照，沿用报价冻结的恢复量及费用。
