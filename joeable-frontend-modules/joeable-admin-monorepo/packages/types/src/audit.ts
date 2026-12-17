/** 查询结果中的审计信息，未记录或无权查看的字段为 null。 */
export interface AuditResult {
  createId: null | string;
  createName: null | string;
  createTime: null | string;
  updateId: null | string;
  updateName: null | string;
  updateTime: null | string;
}
