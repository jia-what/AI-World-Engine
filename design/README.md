# 界面样稿

新版学习端界面的可点击样稿，用来确定画风和流程。**这里不是正式页面**。闯关地图、预习页和情景对话页已经按它做进 `frontend/`，其余页面直接在正式页面里做成了同一画风（代码在 `src/world/` 和 `src/views/learner/`，图片在 `src/assets/world/`）。正式页面的进门动画由代码完成，所有房子共用一套，没有使用样稿里的餐厅影片。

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
- 四座岛的近景由 `world.js` 和 `summer.js` 生成：春 `land-spring`、夏 `land-summer`；秋、冬沿用 `landB0`、`landC0`。`landA0` 还用在登录、注册和水平测试页。
- 大地图由 `islands.js` 生成：`atlas` 2240×1400，手机用的 `atlas-tall` 1200×2700。每座岛的形状、小路和 6 块空地写在 `SHAPE` 里，形状故意各不相同；空地的顺序与近景一致。大地图上的小房子用 `m-名称`，视角比 `p-名称` 高。
- 换地图的转场用 `pass.html` 生成：花瓣 `bank-petal`、海浪 `bank-wave`，红叶和雪沿用原来的。
- 地图的坐标也要存下来：在控制台把近景的结果存成 `x-lands.webp`、大地图的结果存成 `x-nodes.webp`（内容是 JSON，借用同一个保存接口），再运行 `python design/source/install.py`，它会压缩图片、复制到 `frontend/src/assets/world/`，并写出 `frontend/src/world/lands.json` 和 `chapter.json`。需要 Pillow。
- 小人要从路边的树后面走过：近景或小路改动后，在控制台运行 `await depth('land-spring')`（夏、秋、冬同样），再运行 `python design/source/front.py`。它算出哪些树和栏杆在小路前面，生成轮廓图 `front-季节-序号.webp`，位置写进 `lands.json` 的 `front`；页面用它把风景图的这一部分盖在小人上面，所以白天、黄昏、夜晚共用。重跑 `install.py` 会清空 `front`，要接着再跑一次 `front.py`。需要 Pillow 和 NumPy。
- 黄昏和夜晚：出图时加 `at: 'dusk'` 或 `at: 'night'`，例如 `await go('land-spring', { W: 2560, H: 1280, at: 'night' })` 得到 `land-spring-night`；秋、冬用 `land-autumn`、`land-winter`（与 `landB0`、`landC0` 同一场景）。需要出的有四座岛的近景、`atlas`、`atlas-tall`、全部 `p-名称`（含 `p-plot`）和 `m-名称`（420×420，`ss: 3`），以及路牌 `post`（600×600）。光线、天空、路灯和水面反光写在 `hours.js`。坐标与白天相同，不用再存，出完运行 `python design/source/install.py hours`。新增房子时，三种光线都要出。
- 大地图上岛名牌的位置写在 `frontend/src/world/lands.ts` 的 `CHART`，屋顶高度写在 `places.ts` 的 `tip`，换图后要核对。
- 对话页的场景图在 http://127.0.0.1:5196/rooms.html 出图：执行 `await go('airport')` 得到 `r-airport.webp`，再运行 `python design/source/rooms.py airport`，它会改名为 `room-airport.webp`、复制到 `pictures/` 和 `frontend/src/assets/world/`，并裁好明信片 `card-airport.webp`。需要 Pillow。先看草图用 `await draw(['camp', 'park'])`，几秒一张。
- 各图所在的文件：最初 8 个情景和客厅、小店、大厅在 `rooms.js`；售票厅、理发店在 `halls.js`；影院、天文台、柜台大厅，以及通用的厨房、活动室、教室、工作间在 `interiors.js`；营地、集市街、海滩，以及通用的院子、公园、山路在 `outside.js`。新增一张时，`frontend/src/world/places.ts` 的 `ALL_ROOMS`（室外的还有 `OUTDOORS`）、后端 `ScenarioDraft` 的 `ROOMS` 和 `ScenarioGenerationService` 的提示词要一起加。
- 登录、注册、情景明信片和水平测试页的素材（热气球、浮空岛、云、海图、印章、夹子）由 `journey.js` 生成，出图方法与房子相同，例如 `await go('balloon', { W: 840, H: 1080, ss: 2, dome: 40 })`；浮空岛（如 `isle-aurora`）用 `{ W: 1000, H: 1000, ss: 2 }`。
- 其余学习页的素材由 `pages.js` 生成，确认后只复制到 `frontend/src/assets/world/`。背景在 rooms.html 里出图（`baggage` 行李厅、`greenhouse` 花房、`study` 书房、`platform` 站台、`cab` 驾驶室、`gate` 花园），复制时改名为 `room-名称.webp`；驾驶室只留上面 1060 像素高。
- 单件物品用 `{ ss: 2, dome: 40 }` 出图：行李箱 `case-a/b/c` 900×780，打字机 `typewriter` 1780×900，邮筒 `mailbox` 700×1000，花架 `plank` 2400×160，水壶 `can` 1100×800，合上和摊开的纠错本 `notebook`、`notebook-open` 1000×800。传送带 `belt` 出 2400×300，再从横向 1200 处裁 424 宽，正好是能首尾相接的一段。
- 花房的盆栽由 `flowers.js` 生成：8 种花、18 种花色，每种花色从发芽到开花四张，名称为 `plant-种类-颜色-阶段`（如 `plant-tulip-pink-3`），用 `{ W: 560, H: 660, ss: 2, dome: 40 }` 出图。增加花色时，还要在 `frontend/src/world/growth.ts` 的名单里加一行。
- 个人资料的邮票 `stamp-*` 由 `stamps.js` 画出：在 world.html 里对每个名称执行 `await go('stamp-light', { W: 960, H: 720 })`，再运行 `python design/source/stamps.py` 配上放射底色和边框（行李箱直接用 `case-a`）。增加邮票时，`frontend/src/world/stamps.ts` 和后端 `ProfileUpdate` 的名单各加一项。
- 背景图会动：`LivePicture.vue` 用一个着色器让树叶、水面、云和灯光动起来，`motion-图名.webp` 记着哪些地方能动。换了地图、岛或场景图后，在 world.html 和 rooms.html 的控制台各运行一次 `await motions()`（风景约 13 分钟；只换几张场景图时用 `await motions(['camp'])`），再运行 `python design/source/motion.py`。云的范围会自动避开桅杆、冲浪板、飞鸟这类细小的物体，否则云飘过时会有重影。没有这张图的画面只有光影和微尘。系统设了“减少动态效果”、浏览器不支持 WebGL 或电脑太慢时，自动显示静止的原图。
- 明信片正面用 `card-*.webp`，由对应的 `room-*.webp` 裁成 3:2、缩到 780×520，只放在 `frontend/src/assets/world/`；换场景图时用 `rooms.py` 一起换。
- 进出店影片由 `fly.html` 逐帧渲染，再用 `film.ps1` 合成，需要 ffmpeg。
- `landA0.webp` 与影片首尾帧对应，重新渲染会有细微差别，要换就连同影片一起换。

所有画面都由本目录的代码渲染，没有使用外部图片素材。渲染使用 [three.js](https://github.com/mrdoob/three.js)（MIT 许可）。
