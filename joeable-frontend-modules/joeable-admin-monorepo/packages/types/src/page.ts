export interface PageQuery {
  /** 页码，从 1 开始。 */
  page: number;
  pageSize: number;
}

export interface PageResult<T> {
  items: T[] | null;
  total: number;
}
