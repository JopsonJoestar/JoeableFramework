import { requestClient } from '@joeable/core/api/request';

// 工作台返回前有成功的仓储写入时，重新加载统计。
export const warehouseRevision = { value: 0 };

requestClient.addRequestInterceptor({
  fulfilled(config) {
    if (
      config.method === 'post' &&
      /^\/(?:locin|locner|locout|basedata|cost)\//.test(config.url ?? '')
    ) {
      return {
        ...config,
        onSuccess() {
          warehouseRevision.value++;
        },
      };
    }
    return config;
  },
});
