# 浏览器存储

记录筛选条件、页面偏好或临时状态时，使用 `StorageManager` 统一处理键名、读写和有效期。管理器使用异步接口，浏览器可用时默认选择 localStorage，无法访问时使用内存驱动。

## 保存和读取筛选条件

```ts
import { StorageManager } from '@vben-core/shared/cache';

const cache = new StorageManager({ prefix: 'catalog' });
await cache.setItem('filters', { enabled: false }, 60_000);
const filters = await cache.getItem<{ enabled: boolean }>('filters');
const keys = await cache.keys();
```

实际存储键为 `catalog-filters`。在一分钟内读取可取得对象，`keys()` 返回去掉前缀的键名。过期或未找到时 `getItem` 返回 `null`，也可以传入第二个参数指定默认值。

## 选择清理范围

| 操作 | 影响 |
| --- | --- |
| `removeItem('filters')` | 删除一个键 |
| `clearExpiredItems()` | 检查匹配前缀的记录，逐条移除过期项 |
| `clear()` | 删除底层驱动中匹配前缀的所有键 |

::: warning 执行清理前先确认前缀
默认前缀为空。此时 `keys()` 会列出驱动中的所有键，`clear()` 会删除这些键，包括其他模块写入的数据。使用 localStorage 时，这可能影响同源下的其他功能。
:::

非空前缀按「前缀加连字符」匹配。例如 `app` 也会匹配 `app-user-name`。需要独立清理的模块应选择互不包含的前缀。可用不同的管理器分别维护用户与设置。

```ts
const profile = new StorageManager({ prefix: 'profile' });
const settings = new StorageManager({ prefix: 'settings' });
await profile.setItem('name', '示例用户');
await settings.setItem('size', 20);
await profile.clear();
const size = await settings.getItem<number>('size');
```

此时 `size` 仍为 `20`。应用偏好管理使用命名空间区分存储，初始化过程见[应用启动顺序](../architecture/integration.md#启动顺序)。

### 应用偏好示例

[PreferenceManager](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/@core/preferences/src/preferences.ts) 在初始化时以应用命名空间创建管理器，将主配置、语言和主题模式分开保存。加载了自定义偏好扩展时另存自定义配置，否则清理该键。`saveToCache` 捕获并记录写入错误。排查刷新后偏好丢失时，先检查命名空间是否一致，再查看浏览器存储错误。

## 有效期

`ttl` 以毫秒计。省略或传入 `0` 时不设置过期时间。管理器保存 `value` 和可选的绝对过期时间 `expiry`。读取时发现已过期才删除该项，因此枚举键名不能证明记录仍有效。

清理频率由应用决定。可以在启动时执行一次 `await cache.clearExpiredItems()`，也可以设置定时任务并在组件卸载时停止。

```ts
const timer = setInterval(() => void cache.clearExpiredItems(), 10 * 60 * 1000);
// 在所属模块销毁时停止定时任务
clearInterval(timer);
```

## API 参考

`new StorageManager({ prefix, driver })` 的两个选项均可省略。驱动选择、底层格式和自定义实现见[存储驱动与扩展](./cache-drivers.md)。

| 方法 | 签名 | 说明 |
| --- | --- | --- |
| `getItem` | `getItem<T>(key: string, defaultValue?: T \| null): Promise<T \| null>` | 获取存储项，过期或不存在返回默认值 |
| `setItem` | `setItem(key: string, value: unknown, ttl?: number): Promise<void>` | 设置存储项，可选 TTL（毫秒） |
| `removeItem` | `removeItem(key: string): Promise<void>` | 删除指定存储项 |
| `clear` | `clear(): Promise<void>` | 删除所有匹配项，空前缀匹配全部 |
| `clearExpiredItems` | `clearExpiredItems(): Promise<void>` | 清理匹配前缀的过期项 |
| `keys` | `keys(): Promise<string[]>` | 列出匹配的逻辑键 |
