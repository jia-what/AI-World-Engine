# 界面样稿

新版学习端界面的可点击样稿，用来确定画风和流程。**这里不是正式页面**。闯关地图、预习页和情景对话页已经按它做进 `frontend/`（代码在 `src/world/` 和 `src/views/learner/`，图片在 `src/assets/world/`）。正式页面的进门动画由代码完成，所有房子共用一套，没有使用样稿里的餐厅影片。

## 打开样稿

需要 Node.js 20+，不用安装依赖。在项目根目录执行：

```powershell
node design/preview.mjs
```

打开 http://127.0.0.1:5195 ，按 Ctrl+C 结束。字体来自 Google Fonts，联不上时会换成系统字体。

| 页面 | 内容 |
|------|------|
| 闯关地图 | 完整流程：点房子、进店对话、小结、回地图、走路过图、地图总览 |
| 预习页 | 单词、句型、小知识、热身题 |
| 新增情景演示 | 新情景落到下一块空地，没有专属建筑时自动分配通用小屋 |
| 走路过图 | 单独看两张地图之间的转场 |
| 进店对话 | 单独看进店动画和对话 |

## 哪些是示例

- 样稿里的 8 个情景取自数据库脚本里的真实情景，预习内容也从脚本读取。标着“示例情景”的 8 个只用来展示地图，数据库里没有。
- 样稿里只有餐厅能进门，其他房子的按钮显示“室内待制作”。正式页面里每栋房子都能进。
- 对话由页面里的固定规则回复，不调用 AI；进度、生词本和打卡不会保存。

## 目录

```text
pages/       样稿页面，由 build.mjs 生成
pictures/    页面用到的图片和进出店影片
source/      出图源码（three.js 场景）和页面生成脚本
build.mjs    重新生成 pages/
preview.mjs  本机预览
```

## 重新出图

`node design/source/server.mjs`，打开 http://127.0.0.1:5196 ，在浏览器控制台执行 `await go('名称', { W, H, ss })`，图片存到 `source/out/`，确认后再复制到 `pictures/`。需要联网加载 three.js 和支持 WebGL 的显卡。

- 房子用 `p-名称`，例如 `await go('p-mill', { W: 800, H: 800, ss: 2 })`。
- 对话页的场景图由 `rooms.js` 生成：打开 http://127.0.0.1:5196/rooms.html ，执行 `await go('airport')`，得到 `r-airport.webp`，改名为 `room-airport.webp` 后复制到 `pictures/` 和 `frontend/src/assets/world/`。最初的 8 个预置情景各一张，另有客厅、小店、大厅三张通用室内图，给新情景共用。
- 登录、注册、情景明信片和水平测试页的素材（热气球、浮空岛、云、海图、印章、夹子）由 `journey.js` 生成，出图方法与房子相同，例如 `await go('balloon', { W: 840, H: 1080, ss: 2, dome: 40 })`；浮空岛（如 `isle-aurora`）用 `{ W: 1000, H: 1000, ss: 2 }`。
- 明信片正面用 `card-*.webp`，由对应的 `room-*.webp` 裁成 3:2、缩到 780×520，只放在 `frontend/src/assets/world/`；换场景图时要一起换。
- 进出店影片由 `fly.html` 逐帧渲染，再用 `film.ps1` 合成，需要 ffmpeg。
- `landA0.webp` 与影片首尾帧对应，重新渲染会有细微差别，要换就连同影片一起换。

所有画面都由本目录的代码渲染，没有使用外部图片素材。渲染使用 [three.js](https://github.com/mrdoob/three.js)（MIT 许可）。
