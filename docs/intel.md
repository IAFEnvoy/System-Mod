# 情报与本地线索

通过系统界面的“情报”或 `/intel [关键词]` 浏览数据包定义的本地指南和线索。打开条目可查看正文并返回原来的结果页。搜索直接返回可阅读的内容，离线模式和没有 API Key 时也可使用。

## 情报定义

服务端数据包注册表为 `system:intel_entry`，条目路径为 `data/<namespace>/system/intel_entry/<path>.json`。

```json
{
  "order": 20,
  "texts": {
    "zh_cn": { "title": "废弃营地", "category": "探索线索", "body": "沿河向北找旧木桥。营地在桥东面的山坡上。" },
    "en_us": { "title": "Abandoned camp", "category": "Clues", "body": "Follow the river north to the old bridge. The camp is on the hillside east of it." }
  }
}
```

| 字段 | 类型 | 默认值或规则 |
| --- | --- | --- |
| `texts` | 语言 ID 到文本的对象 | 必填，1～32 个语言项。优先匹配客户端语言，其次使用 `default` 或 `en_us` |
| `texts.*.title` | 文本 | 必填，最多 128 字符 |
| `texts.*.category` | 文本 | 可选，最多 80 字符，同时作为问答中的来源类别 |
| `texts.*.body` | 文本 | 必填，最多 6000 字符 |
| `order` | int | 默认 0，列表越大越靠前，同值按 ID |
| `enabled` | boolean | 默认 `true` |
| `display_condition`、`condition`、`activity` | [条目条件](catalog-conditions.md) | 两类条件和时间窗口均满足时，玩家才可浏览、直达或搜索该条目 |

模块定义使用 `{"server":{"type":"system:intel"},"client":"system:intel"}`。可在 `server.entries` 填 ID、`#tag` 或混合数组，省略时开放整个情报注册表，空数组不开放任何条目。多个启用的情报模块合并授权范围。标签放在 `data/<namespace>/tags/system/intel_entry/<tag>.json`。

同一批情报也会进入本地问答的来源列表。索引按语言在服务端复用，浏览、详情和问答均检查当前玩家的可用范围和条目条件。发布包提供一份中英文收藏图鉴说明。
