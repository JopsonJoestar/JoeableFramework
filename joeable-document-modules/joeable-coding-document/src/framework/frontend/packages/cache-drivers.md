# 存储驱动与扩展

[StorageManager](./cache.md) 负责前缀与过期时间。驱动只需读写键值，因此切换存储方式时可以保留调用方的异步接口。

```text
页面 → StorageManager → IStorageDriver
                         ├─ LocalStorageDriver   → localStorage 或 sessionStorage
                         ├─ IndexedDBDriver      → 指定数据库中的对象存储
                         └─ MemoryStorageDriver  → 当前实例内存
```

## 选择驱动

| 场景 | 驱动 | 应注意 |
| --- | --- | --- |
| 小型偏好或筛选条件 | LocalStorageDriver | 使用 JSON，底层操作同步，容量由浏览器决定 |
| 仅需在当前标签页保留 | LocalStorageDriver + sessionStorage | 关闭会话后不再保留 |
| 大型结构化数据或 Blob | IndexedDBDriver | 异步打开数据库，值必须支持结构化克隆 |
| 单元测试、服务端渲染、临时状态 | MemoryStorageDriver | 仅在该实例生存期内有效 |

### 浏览器键值存储

```typescript
import { LocalStorageDriver, StorageManager } from '@vben-core/shared/cache';

// 使用 localStorage（默认）
const cache = new StorageManager({
  driver: new LocalStorageDriver(),
  prefix: 'app',
});

// 使用 sessionStorage
const sessionCache = new StorageManager({
  driver: new LocalStorageDriver({ storageType: 'sessionStorage' }),
  prefix: 'app',
});
```

`LocalStorageDriver` 在读取时解析 JSON。损坏的 JSON 会被删除并返回空值。即使底层同步，调用管理器时也应使用 `await`。

### IndexedDB

```ts
import { IndexedDBDriver, StorageManager } from '@vben-core/shared/cache';

const cache = new StorageManager({
  driver: new IndexedDBDriver({
    dbName: 'catalog-db',
    dbVersion: 1,
    storeName: 'tables',
  }),
  prefix: 'catalog',
});
await cache.setItem('table', { columns: ['code', 'name'], pageSize: 20 });
```

默认库名为 `vben-storage`，版本为 `1`，对象存储名为 `kv-store`。首次操作时驱动自动打开数据库。需要新增对象存储时，递增数据库版本，使浏览器触发 `upgradeneeded`。

### 内存驱动

```typescript
import { MemoryStorageDriver, StorageManager } from '@vben-core/shared/cache';

const cache = new StorageManager({
  driver: new MemoryStorageDriver(),
  prefix: 'test',
});
```

测试时可以为每个用例创建独立实例。应用按运行环境选择驱动时，先判断是否有浏览器环境，再判断是否需要 IndexedDB。

```typescript
import {
  IndexedDBDriver,
  LocalStorageDriver,
  MemoryStorageDriver,
  StorageManager,
} from '@vben-core/shared/cache';

function createStorageManager(prefix: string, large: boolean) {
  // SSR 环境使用内存驱动
  if (typeof window === 'undefined') {
    return new StorageManager({
      driver: new MemoryStorageDriver(),
      prefix,
    });
  }

  // 大数据场景使用 IndexedDB
  if (large) {
    return new StorageManager({
      driver: new IndexedDBDriver({ dbName: `${prefix}-db` }),
      prefix,
    });
  }

  // 默认使用 localStorage
  return new StorageManager({ prefix });
}
```

## 自定义驱动

从 `@vben-core/shared/cache` 导入 `IStorageDriver`。实现以下异步接口。

```typescript
interface IStorageDriver {
  clear(): Promise<void>;

  getItem<T>(key: string): Promise<null | T>;

  keys(): Promise<string[]>;

  removeItem(key: string): Promise<void>;

  setItem(key: string, value: unknown): Promise<void>;
}
```

管理器写入的值具有以下结构。驱动应原样保存它，不再拼接前缀或计算有效期。

```typescript
interface StorageItem<T> {
  expiry?: number; // 过期时间戳（毫秒），undefined 表示永不过期
  value: T; // 实际业务数据
}
```

接入自定义持久层时，将底层键枚举、读取、写入与删除分别映射到接口方法。找不到键时返回 `null`。驱动自身的 `clear()` 面向全部存储项，管理器则按前缀筛选后逐项删除。

验收时用同一驱动创建两个前缀不同的管理器，检查过期清理、空键读取、覆盖写入和按前缀删除。参照[存储测试](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-frontend-modules/joeable-admin-monorepo/packages/@core/base/shared/src/cache/__tests__/storage-manager.test.ts)。
