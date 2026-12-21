export function extractRequestErrorMessage(reason: unknown, fallback: string) {
  if (reason && typeof reason === 'object') {
    const response: unknown = Reflect.get(reason, 'response');
    if (response && typeof response === 'object') {
      const body: unknown = Reflect.get(response, 'data');
      if (
        body &&
        typeof body === 'object' &&
        'message' in body &&
        typeof body.message === 'string' &&
        body.message
      )
        return body.message;
    }
    if (
      'message' in reason &&
      typeof reason.message === 'string' &&
      reason.message
    )
      return reason.message;
  }
  return fallback;
}
