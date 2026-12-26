# 前端

Vue 3、TypeScript、Vite、Pinia、Vue Router、Element Plus。

```powershell
npm ci          # 第一次运行前安装依赖
npm run dev     # 开发，打开 http://localhost:5173，/api 转发到 http://localhost:8080
npm test        # 测试地图、难度、逐词对照、登录状态等规则，并核对前后端的名单是否一致
npm run build   # 检查类型并打包到 dist
```

字体和图片都在项目里，运行时不访问外网。

## 目录

| 位置 | 内容 |
|------|------|
| `src/views/auth` | 登录、注册、找回密码 |
| `src/views/learner` | 闯关地图、情景明信片、预习、对话、纠错、生词本、复习、水平测试、学习分析、记录、个人资料 |
| `src/views/admin` | 后台的八个页面 |
| `src/world` | 地图、画面、花、邮票等组件，以及它们的规则 |
| `src/api` | 每组接口一个文件 |
| `src/stores/auth.ts` | 登录状态 |
| `tests` | 测试 |

`src/assets/world` 里的图片由 [design/source](../design/README.md) 生成，不要直接修改。
