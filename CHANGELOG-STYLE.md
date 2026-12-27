# CurseForge 更新日志格式约定

> 记录自玩家反馈（2026-12-27）：CurseForge 的 changelog 渲染会把反引号包起来的行内代码片段抽出来，放到每一段/每一节的最后，导致文字顺序错乱。以后写 CurseForge 更新日志不要再使用这类字符。

## 规则

- **不要使用反引号（Markdown inline code，形如 `test`）。** 类名、方法名、配置项、错误信息都直接写纯文本，例如：melee_servant_guns_enabled = false。
- 不要使用围栏代码块（三个反引号）。
- 条目尽量短：一条一句话，避免把整段代码/实现细节塞进更新日志；详细说明放 README.md / HANDOFF。
- 简单列表（- 开头）和标题即可；发布前检查 CHANGELOG.md / CHANGELOG-en.md 没有反引号。
- 自动检查：`python tools/check_changelog_style.py`（检查仓库里的 CHANGELOG*.md 不含反引号，并提示过长条目）。

## 适用文件

- CHANGELOG.md（中文，CurseForge 直接粘贴）
- CHANGELOG-en.md（英文，CurseForge 直接粘贴）
- CHANGELOG-*.md（历史/后续版本的 CurseForge 更新日志）
- CurseForge 项目简介/更新说明的副本

README.md 和 HANDOFF 是给开发/排障看的，允许正常 Markdown 代码格式；如果要把其中的内容复制到 CurseForge，请先去反引号。
