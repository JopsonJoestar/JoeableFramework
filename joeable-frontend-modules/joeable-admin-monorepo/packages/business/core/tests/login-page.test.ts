import { createApp, nextTick } from 'vue';
import { createMemoryHistory, createRouter } from 'vue-router';

import {
  afterEach,
  assert,
  beforeAll,
  beforeEach,
  expect,
  it,
  vi,
} from 'vitest';

import { applicationKey, defineApplication } from '../src';
import { initSetupVbenForm } from '../src/adapter/form';
import Login from '../src/views/system/authentication/login.vue';

const auth = vi.hoisted(() => ({ authLogin: vi.fn() }));
vi.mock('../src/store', () => ({ useAuthStore: () => auth }));
vi.mock('../src/locales', () => ({ $t: (key: string) => key }));

const root = document.createElement('div');
let app: ReturnType<typeof createApp>;

beforeAll(initSetupVbenForm);

beforeEach(async () => {
  auth.authLogin.mockReset();
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/', component: Login }],
  });
  app = createApp(Login);
  app.provide(
    applicationKey,
    defineApplication(
      {
        title: 'test.app',
        formTitle: 'test.signIn',
        description: 'test.description',
        image: '',
      },
      [],
    ),
  );
  app.use(router);
  document.body.append(root);
  app.mount(root);
  await nextTick();
  await nextTick();
});

afterEach(() => {
  app.unmount();
  root.remove();
});

it('登录标题由接入应用提供', () => {
  expect(root.querySelector('h1')?.textContent).toBe('test.signIn');
});

function field(name: string) {
  const input = root.querySelector<HTMLInputElement>(
    `input[autocomplete="${name}"]`,
  );
  assert.isNotNull(input);
  return input;
}

function type(input: HTMLInputElement, value: string) {
  input.value = value;
  input.dispatchEvent(new Event('input', { bubbles: true }));
}

it('账号和密码直接失焦不报错，提交时提示必填，修正后可登录', async () => {
  const username = field('username');
  const password = field('current-password');
  username.focus();
  password.focus();
  password.blur();
  await nextTick();
  expect(root.textContent).not.toContain('Required');
  const submit = root.querySelector<HTMLButtonElement>(
    'button[aria-label="login"]',
  );
  assert.isNotNull(submit);
  submit.click();
  await vi.waitFor(() => {
    expect(root.textContent).toContain('account.login.accountRequired');
    expect(root.textContent).toContain('account.login.passwordRequired');
  });
  expect(auth.authLogin).not.toHaveBeenCalled();
  type(username, 'demo');
  type(password, ' 库管 ');
  await vi.waitFor(() => expect(root.textContent).not.toContain('Required'));
  submit.click();
  await vi.waitFor(() =>
    expect(auth.authLogin).toHaveBeenCalledWith(
      { sysUserCode: 'demo', sysUserPwd: ' 库管 ' },
      expect.any(Object),
    ),
  );
});

it('区分空白与超长，用户代码按字符限制，密码按 UTF-8 字节限制', async () => {
  const username = field('username');
  const password = field('current-password');
  type(username, ' ');
  type(password, ' ');
  await vi.waitFor(() => {
    expect(root.textContent).toContain('account.login.accountRequired');
    expect(root.textContent).toContain('account.login.passwordRequired');
  });
  type(username, 'a'.repeat(51));
  type(password, `${'库'.repeat(24)}x`);
  await vi.waitFor(() => {
    expect(root.textContent).toContain('account.login.accountInvalid');
    expect(root.textContent).toContain('account.login.passwordInvalid');
  });
  type(username, 'a'.repeat(50));
  type(password, '库'.repeat(24));
  await vi.waitFor(() => expect(root.textContent).not.toContain('Invalid'));
});
