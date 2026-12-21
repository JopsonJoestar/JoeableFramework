import { pickRuleApi } from '#/api/rule/pick-rule';
import { putRuleApi } from '#/api/rule/put-rule';
import { waveRuleApi } from '#/api/rule/wave-rule';
export const ruleApis = {
  put: putRuleApi,
  pick: pickRuleApi,
  wave: waveRuleApi,
};
