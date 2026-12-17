# 图表、动效与插件扩展

公共插件在 `packages/effects/plugins/` 封装第三方库。图表在页面中按需导入，动效在应用启动时安装，数据表格由[适配层](./vxe-table.md)统一配置。

## ECharts 图表

从 `@vben/plugins/echarts` 引入图表容器与组合式函数，将容器引用传给 `useEcharts`。挂载并获得可用高度后再调用 `renderEcharts`。

| 导出         | 类型 | 说明         |
| ------------ | ---- | ------------ |
| `EchartsUI`  | 组件 | 图表容器组件 |
| `ECOption`   | 类型 | 图表配置类型 |
| `useEcharts` | 函数 | 组合式函数   |

```vue
<script setup lang="ts">
import type { ECOption } from '@vben/plugins/echarts';

import { onMounted, ref } from 'vue';
import { EchartsUI, useEcharts } from '@vben/plugins/echarts';

const chart = ref();
const { renderEcharts } = useEcharts(chart);
const options: ECOption = {
  xAxis: { type: 'category', data: ['一组', '二组'] },
  yAxis: { type: 'value' },
  series: [{ type: 'bar', data: [12, 18] }],
};
onMounted(() => renderEcharts(options));
</script>

<template>
  <EchartsUI ref="chart" class="h-64" />
</template>
```

插件注册 Canvas 渲染器和以下常用模块。增加图表类型时，先检查[注册入口](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/plugins/src/echarts/echarts.ts)。

- 图表类型包括 `BarChart`、`LineChart`、`PieChart`、`RadarChart`。
- 已注册的组件包括 `TitleComponent`、`TooltipComponent`、`GridComponent`、`LegendComponent`、`ToolboxComponent`、`DatasetComponent`、`TransformComponent`、`GraphicComponent`。

## Motion 动效

[动效入口](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/effects/plugins/src/motion/index.ts)从 `@vueuse/motion` 导出组件、指令和插件。ECWMS 在初始化时安装 `MotionPlugin`。页面直接使用组件和指令。开发其他应用时，在挂载前执行 `app.use(MotionPlugin)`。

| 导出              | 类型 | 说明       |
| ----------------- | ---- | ---------- |
| `Motion`          | 组件 | 动画组件   |
| `MotionGroup`     | 组件 | 动画组组件 |
| `MotionDirective` | 指令 | 动画指令   |
| `MotionPlugin`    | 插件 | Vue 插件   |

```ts
import type { MotionPreset } from '@vben/plugins/motion';
import { Motion, MotionDirective, MotionGroup, MotionPresets, MotionPlugin } from '@vben/plugins/motion';

const preset: MotionPreset = 'fade';
```

`MotionPresets` 包含允许的预设名称。动态配置可先对照该列表校验值。

## 扩展插件入口

在包内集中处理第三方依赖与初始化，再在 `package.json` 的 `exports` 提供类型和运行时入口。ECharts 的子路径声明如下。

```json
{
  "exports": {
    "./echarts": {
      "types": "./src/echarts/index.ts",
      "default": "./src/echarts/index.ts"
    }
  }
}
```

应用只从公开子路径导入。检查按需加载时，分别验证首次进入页面、切换主题、离开后再次进入，确认没有重复注册或空白容器。
