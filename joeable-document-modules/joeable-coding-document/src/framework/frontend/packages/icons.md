# 图标与品牌资源

页面上的固定图标可以直接导入 Vue 组件。品牌标志和头像则使用图片地址，适合应用启动配置、登录页和用户菜单。

| 使用位置 | 入口 |
| --- | --- |
| 固定图标 | `@vben/icons` |
| 从配置读取图标编码 | [Joeable UI](../components/joeable.md#joeiconselect) |
| 浅色与深色品牌标志 | `@vben/icons/logo` |
| 默认用户头像 | `@vben/icons/avatar` |

## 接入图标包

在目标应用目录检查 `package.json`，尚未声明依赖时执行 `pnpm add '@vben/icons@workspace:*'`。例如空状态可以直接导入图标组件。

```ts
import { EmptyIcon } from '@vben/icons';
```

## JOE Logo

各应用通过 `@vben/icons/logo` 引用 [共享 Logo](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/packages/icons/src/logo)。导出值是图片地址，可直接用于 `<img>` 或应用的 Logo 偏好配置。

```ts
import { joeLogo, joeLogoWhite } from '@vben/icons/logo';

const logo = {
  source: joeLogo,
  sourceDark: joeLogoWhite,
};
```

黑色主稿适合浅色背景，白色反版适合深色背景。24px 场景可使用同一入口导出的 `joeLogo24` 和 `joeLogoWhite24`。

需要固定尺寸时，按文件名导入透明 PNG。

```ts
import joeLogo32 from '@vben/icons/logo/png/joe-32.png';
import joeLogoWhite32 from '@vben/icons/logo/png/joe-white-32.png';
```

两种颜色均提供 16、24、32、42、48、64、96、128、180、192、256、512 和 1024 像素的正方形图片。

## JOE 头像

`@vben/icons/avatar` 导出四款 [共享头像](https://github.com/JopsonJoestar/JoeableFramework/tree/main/joeable-frontend-modules/joeable-admin-monorepo/packages/icons/src/avatar/png) 的 192px PNG 地址，可直接传给 `<VbenAvatar>` 的 `src`。各应用自行选择头像，导入资源不会更改默认头像。

```ts
import {
  joeAlienAvatar,
  joeCapybaraAvatar,
  joeDinosaurAvatar,
  joeKnightAvatar,
} from '@vben/icons/avatar';
```

| 角色         | 导出名              | 文件名前缀     |
| ------------ | ------------------- | -------------- |
| 紫色外星萌宠 | `joeAlienAvatar`    | `joe-alien`    |
| 绿色小恐龙   | `joeDinosaurAvatar` | `joe-dinosaur` |
| 橘子卡皮巴拉 | `joeCapybaraAvatar` | `joe-capybara` |
| 银色未来骑士 | `joeKnightAvatar`   | `joe-knight`   |

每款头像均保留圆形背景，四角透明。可按文件名导入 24、32、40、48、64、80、96、128、192、256 或 384 像素的版本。

```ts
import joeAlien32 from '@vben/icons/avatar/png/joe-alien-32.png';
```

## 验证显示效果

分别切换浅色与深色模式，检查顶栏与登录页的标志对比度。头像还要核对小尺寸裁切效果。菜单中的动态编码由 [ECWMS 离线图标适配](../../../ecwms/development/resources.md#离线图标)处理。
