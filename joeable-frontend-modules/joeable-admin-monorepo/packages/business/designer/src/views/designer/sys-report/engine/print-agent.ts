import type {
  PageLayout,
  ReportPrintBinding as PrintBinding,
} from '../../../../api/designer/sys-report/model';

import { $t } from '@joeable/core/locales';

import { requiredValue } from './required-value';
export type {
  ReportPrintBinding as PrintBinding,
  ReportPrintPackage as PrintPackage,
} from '../../../../api/designer/sys-report/model';

export interface AgentProfile {
  profileId: string;
  profileHash: string;
  name: string;
  printerName: string;
  width: number;
  height: number;
}
export interface PrintJob {
  requestId: string;
  state:
    | 'FAILED'
    | 'QUEUED'
    | 'RECEIVED'
    | 'SUBMITTED'
    | 'SUBMITTING'
    | 'UNKNOWN';
  message: string;
  units: Array<{
    firstPage: number;
    lastPage: number;
    printerName: string;
    state: string;
  }>;
  reprintOf?: null | string;
}
interface Hello {
  protocolVersion: number;
  clientId: string;
}
interface Reply {
  protocolVersion: number;
  requestId: string;
  ok: boolean;
  data?: unknown;
  error?: string;
}
export const printRequestId = () => crypto.randomUUID().replaceAll('-', '');

export function validateBindings(
  layout: PageLayout,
  bindings: PrintBinding[],
  profiles: AgentProfile[],
) {
  const sheetIds = new Set(layout.pages.map((page) => page.sheetId));
  if (
    bindings.length !== sheetIds.size ||
    new Set(bindings.map((b) => b.sheetId)).size !== sheetIds.size
  )
    throw new Error($t('designer.chooseAPrintProfileForEachSheet'));
  for (const binding of bindings) {
    const profile = profiles.find((p) => p.profileId === binding.profileId);
    if (
      !sheetIds.has(binding.sheetId) ||
      !profile ||
      profile.profileHash !== binding.profileHash
    )
      throw new Error($t('designer.localProfilesChangedReviewAndSavePrint'));
    if (
      !Number.isInteger(binding.copies) ||
      binding.copies < 1 ||
      binding.copies > 99
    )
      throw new Error($t('designer.choose199Copies'));
    if (
      layout.pages.some(
        (p) =>
          p.sheetId === binding.sheetId &&
          (Math.abs(p.width - profile.width) > 0.3 ||
            Math.abs(p.height - profile.height) > 0.3),
      )
    )
      throw new Error($t('designer.reportPaperSizeDiffersFromThePrint'));
  }
}

export class PrintAgent {
  private connecting?: Promise<Hello>;
  private hello?: Hello;
  private readonly pending = new Map<
    string,
    {
      resolve: (data: unknown) => void;
      reject: (error: Error) => void;
      timer: ReturnType<typeof setTimeout>;
    }
  >();
  private socket?: WebSocket;

  constructor(private readonly endpoint = 'ws://127.0.0.1:19989/print') {}

  close() {
    this.rejectPending($t('designer.printConnectionClosedCheckTheOriginalJob'));
    this.socket?.close();
    this.socket = undefined;
    this.hello = undefined;
  }
  async connect(): Promise<Hello> {
    if (this.socket?.readyState === WebSocket.OPEN && this.hello)
      return this.hello;
    if (this.connecting) return this.connecting;
    this.connecting = this.open();
    try {
      return await this.connecting;
    } finally {
      this.connecting = undefined;
    }
  }
  request<T>(action: string, payload: unknown): Promise<T> {
    if (this.socket?.readyState !== WebSocket.OPEN)
      return Promise.reject(new Error($t('designer.printPluginDisconnected')));
    const requestId = printRequestId();
    return new Promise<T>((resolve, reject) => {
      const timer = setTimeout(() => {
        this.pending.delete(requestId);
        reject(new Error($t('designer.printPluginTimedOutCheckTheOriginal')));
      }, 30_000);
      this.pending.set(requestId, {
        resolve: (data) => resolve(data as T),
        reject,
        timer,
      });
      try {
        requiredValue(this.socket).send(
          JSON.stringify({ protocolVersion: 1, requestId, action, payload }),
        );
      } catch (error) {
        clearTimeout(timer);
        this.pending.delete(requestId);
        reject(error);
      }
    });
  }
  private async open(): Promise<Hello> {
    const socket = new WebSocket(this.endpoint);
    this.socket = socket;
    socket.addEventListener('message', (event) => {
      let reply: Reply;
      try {
        reply = JSON.parse(String(event.data)) as Reply;
      } catch {
        this.close();
        return;
      }
      const waiting = this.pending.get(reply.requestId);
      if (!waiting) return;
      clearTimeout(waiting.timer);
      this.pending.delete(reply.requestId);
      if (reply.protocolVersion !== 1)
        waiting.reject(
          new Error($t('designer.incompatiblePrintPluginProtocol')),
        );
      else if (reply.ok) waiting.resolve(reply.data);
      else
        waiting.reject(
          new Error(
            reply.error || $t('designer.printPluginRejectedTheRequest'),
          ),
        );
    });
    socket.addEventListener('close', () => {
      if (this.socket !== socket) return;
      this.hello = undefined;
      this.rejectPending($t('designer.printConnectionLostCheckTheOriginalJob'));
    });
    await new Promise<void>((resolve, reject) => {
      const timer = setTimeout(() => {
        socket.close();
        reject(new Error($t('designer.printConnectionTimedOutCheckThePlugin')));
      }, 30_000);
      socket.addEventListener(
        'open',
        () => {
          clearTimeout(timer);
          resolve();
        },
        { once: true },
      );
      socket.addEventListener(
        'error',
        () => {
          clearTimeout(timer);
          socket.close();
          reject(new Error($t('designer.cannotConnectToThePrintPluginCheck')));
        },
        { once: true },
      );
      socket.addEventListener(
        'close',
        () => {
          clearTimeout(timer);
          reject(
            new Error($t('designer.printConnectionClosedCheckPluginStatusAnd')),
          );
        },
        { once: true },
      );
    });
    const hello = await this.request<Hello>('hello', {});
    if (hello.protocolVersion !== 1 || !/^[a-f0-9]{32}$/.test(hello.clientId)) {
      this.close();
      throw new Error($t('designer.invalidPluginIdentityOrProtocol'));
    }
    this.hello = hello;
    return hello;
  }
  private rejectPending(message: string) {
    for (const waiting of this.pending.values()) {
      clearTimeout(waiting.timer);
      waiting.reject(new Error(message));
    }
    this.pending.clear();
  }
}
