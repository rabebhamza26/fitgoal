
export class ApiError extends Error {
  public readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

let sessionRedirectStarted = false

async function redirectAfterUnauthorized() {
  if (sessionRedirectStarted) return
  sessionRedirectStarted = true

  try {
    await fetch('/api/auth/logout', {
      method: 'POST',
      credentials: 'include',
      signal: AbortSignal.timeout(3000),
    })
  } catch (error: unknown) {
    console.warn('Impossible de fermer la session expirée côté serveur.', error)
  } finally {
    const message = encodeURIComponent('Votre session a expiré. Reconnectez-vous.')
    window.location.replace(`/connexion?message=${message}&reauth=1`)
  }
}

async function requestJson<T>(
  path: string,
  init?: RequestInit
): Promise<T> {
  const headers = new Headers(init?.headers);

  if (init?.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(`/api${path}`, {
    ...init,
    credentials: 'include',
    headers,
  });

  if (!response.ok) {
    if (
      response.status === 401 &&
      (path.startsWith('/admin/') || path.startsWith('/coach/') || path.startsWith('/client/')) &&
      window.location.pathname === '/dashboard'
    ) {
      await redirectAfterUnauthorized()
    }

    const errorBody = await response.text();
    let message = errorBody || `Erreur API (${response.status})`;
    try {
      const problem = JSON.parse(errorBody) as { detail?: unknown; message?: unknown; title?: unknown };
      const description = [problem.detail, problem.message, problem.title]
        .find((value): value is string => typeof value === 'string' && value.trim().length > 0);
      if (description) message = description;
    } catch {
      // Keep plain-text API errors unchanged.
    }

    throw new ApiError(
      message,
      response.status
    );
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

export function getJson<T>(path: string, init?: RequestInit): Promise<T> {
  return requestJson<T>(path, init);
}

export function postJson<T>(
  path: string,
  body: unknown
): Promise<T> {
  return requestJson<T>(path, {
    method: 'POST',
    body: JSON.stringify(body),
  });
}

export function patchJson<T>(
  path: string,
  body: unknown
): Promise<T> {
  return requestJson<T>(path, {
    method: 'PATCH',
    body: JSON.stringify(body),
  });
}

export function putJson<T>(
  path: string,
  body: unknown
): Promise<T> {
  return requestJson<T>(path, {
    method: 'PUT',
    body: JSON.stringify(body),
  });
}

export function deleteJson<T>(path: string): Promise<T> {
  return requestJson<T>(path, {
    method: 'DELETE',
  });
}
