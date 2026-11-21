import {LmsBackend, BackendError} from './backend.mjs';

/**
 * The connection register lives in the LMS backend (its database), so this service keeps nothing that a restart,
 * a sleeping free-tier instance or a redeploy could lose. Authenticated by the shared service key only.
 */
export class BackendStore {
  constructor(baseUrl, key) {
    if (typeof key !== 'string' || key.length < 32) throw new Error('MCP_INTERNAL_KEY must be at least 32 characters.');
    this.baseUrl = new LmsBackend(baseUrl).baseUrl; // same origin rules as the LMS API client
    this.key = key;
  }
  /** Returns the JSON body, null for 404 and an empty body; throws BackendError otherwise. */
  async call(path, {method = 'GET', body} = {}) {
    let response;
    try {
      response = await fetch(new URL(path, this.baseUrl), {
        method, redirect: 'error', signal: AbortSignal.timeout(15000),
        headers: {'X-LMS-MCP-Key': this.key, ...(body ? {'Content-Type': 'application/json'} : {})},
        body: body ? JSON.stringify(body) : undefined,
      });
    } catch { throw new BackendError(503, 'Không kết nối được BE.'); }
    if (response.status === 404) return null;
    if (!response.ok) throw new BackendError(response.status, 'BE từ chối thao tác kết nối.');
    const text = await response.text();
    return text ? JSON.parse(text) : null;
  }
  async registerClient(client) { await this.call('/internal/agent/clients', {method: 'POST', body: client}); return client; }
  getClient(clientId) { return this.call(`/internal/agent/clients/${encodeURIComponent(clientId)}`); }
  createGrant(grant) { return this.call('/internal/agent/grants', {method: 'POST', body: grant}); }
  /** null when the grant is revoked, idle past its expiry, or its lecturer may no longer connect. */
  session(grantId) { return this.call(`/internal/agent/grants/${encodeURIComponent(grantId)}/session`, {method: 'POST'}); }
  rotate(request) { return this.call('/internal/agent/refresh', {method: 'POST', body: request}); }
  async revoke(request) { return (await this.call('/internal/agent/revoke', {method: 'POST', body: request}))?.revoked ?? 0; }
  async listGrants(userId) { return (await this.call(`/internal/agent/users/${encodeURIComponent(userId)}/grants`))?.grants ?? []; }
  async revokeGrant(userId, grantId) { return (await this.call(`/internal/agent/users/${encodeURIComponent(userId)}/grants/${encodeURIComponent(grantId)}`, {method: 'DELETE'}))?.revoked ?? 0; }
  async revokeAll(userId) { return (await this.call(`/internal/agent/users/${encodeURIComponent(userId)}/revoke-all`, {method: 'POST'}))?.revoked ?? 0; }
}
