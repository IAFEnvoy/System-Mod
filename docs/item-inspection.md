# 主手物品鉴定

鉴定属于已有的 `system:items` 模块，不另建模块。完整界面的物品工具栏提供“鉴定主手物品”，也可在系统对话框输入 `/inspect` 或 `/鉴定`。命令直接本地路由，不需要模型 API Key。

服务端在游戏线程读取主手的实际 ItemStack，返回名称、注册 ID、数量、堆叠上限、剩余/最大耐久、不可破坏状态，以及实际存储的附魔和附魔书内容。物品图标保留组件并使用原版 tooltip；卡片的“物品来源”按钮接入现有配方/掉落/tag 查询。空手会给出提示，不消耗物品。

这不是价值评估，也不推断模组的隐藏属性。附魔列表展示物品组件中的附魔，不推测临时增益。

| 入口 | 值 |
| --- | --- |
| 动作 / 卡片数据类型 | `system:item_inspect` / `system:item_inspection` |
| 只读工具 | `game.item_inspect`，同时提供给已授权的本地推理工具上下文 |
| 客户端模板 | `assets/system/cards/item_inspection.json` |

物品组件中的附魔、药水等可能引用数据包注册表。FileAgentStore 通过 `AgentStore.codec` 绑定当前世界的 RegistryOps；业务文件、聊天历史、大小估算、模型观察和写操作回执共用该上下文。网络继续使用已有的带注册表 StreamCodec。上下文随服务端存储实例创建和释放，不使用全局注册表缓存。

## 数据包来源

除了配方、战利品和标签，整合包可以通过 `system:item_source` 注册表补充自定义来源。来源条目由物品输出、输入槽、机器物品和条目条件组成，查询时与内置来源合并。它只负责展示，不会创建物品或执行兑换。

将条目放在 `data/<namespace>/system/item_source/<path>.json`。物品来源卡片会把可见条目放在“整合包来源”分类。系统输入框可使用 `/recipe minecraft:iron_ingot pack` 直接查看这一类。

```json
{
  "label": { "text": "营地兑换" },
  "description": { "text": "在探索者营地向商人兑换。" },
  "stations": ["minecraft:barrel"],
  "inputs": [{ "items": [{ "id": "minecraft:emerald" }], "count": 2 }],
  "outputs": [{ "items": [{ "id": "minecraft:iron_ingot" }], "count": 4 }],
  "condition": { "type": "system:has_feature", "feature": "example:camp_discovered" }
}
```

| 字段 | 类型 | 默认值与用途 |
| --- | --- | --- |
| `label` | 翻译键或文本组件 | 必填，来源标题 |
| `description` | 翻译键或文本组件 | 空，来源说明 |
| `stations` | 物品 ID 数组 | 空，最多八个工作站图标 |
| `inputs` | 槽位数组 | 空，最多 36 槽，每槽的 `items` 为可互换的物品模板，`count` 为所需个数 |
| `outputs` | 槽位数组 | 必填，1～16 个非空槽位。根据这里的物品注册 ID 匹配查询 |
| `width` | 0～6 的整数 | 0，材料列表。正数按指定列数展示，可用空输入槽保留位置 |
| `enabled`、`display_condition`、`condition`、`activity` | [条目条件](catalog-conditions.md) | 当前玩家满足条件才会收到来源内容 |
