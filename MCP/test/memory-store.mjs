import {randomBytes} from 'node:crypto';
import {BackendError} from '../src/backend.mjs';

/**
 * In-memory stand-in for the backend's connection register, same interface as BackendStore. Tests only: the real rules
 * (hashes, grace window, sliding expiry, row locks) are tested in the backend.
 * authorize(userId) returns the lecturer's short LMS login, or throws when that account may no longer connect.
 */
export class MemoryStore {
  constructor({authorize = async () => 'BE-JWT-NEVER-EXPOSE', idleDays = 90} = {}) {
    this.authorize = authorize; this.idle = idleDays * 86400;
    this.clients = new Map(); this.grants = new Map();
  }
  now() { return Math.floor(Date.now() / 1000); }
  live(grant) { return grant && grant.expiresAt > this.now(); }
  async registerClient(client) { this.clients.set(client.client_id, structuredClone(client)); return client; }
  async getClient(id) { return this.clients.get(id) ?? null; }
  async createGrant({userId, clientId, clientName, scopes, refreshHash}) {
    if (!this.clients.has(clientId)) return null;
    await this.authorize(userId).catch(() => { throw new BackendError(403, 'not a lecturer'); });
    const id = randomBytes(16).toString('base64url');
    const grant = {id, userId, clientId, clientName, scopes, refreshHash, createdAt: this.now(), expiresAt: this.now() + this.idle};
    this.grants.set(id, grant);
    return {id, expiresAt: grant.expiresAt};
  }
  async session(grantId) {
    const grant = this.grants.get(grantId);
    if (!this.live(grant)) return null;
    try { return {userId: grant.userId, clientId: grant.clientId, scopes: grant.scopes, expiresAt: grant.expiresAt, backendToken: await this.authorize(grant.userId)}; }
    catch { return null; }
  }
  async rotate({refreshHash, newRefreshHash, clientId, scopes}) {
    const grant = [...this.grants.values()].find(g => g.refreshHash === refreshHash);
    if (!this.live(grant) || grant.clientId !== clientId) return null;
    if (scopes && !scopes.every(s => grant.scopes.includes(s))) throw new BackendError(400, 'cannot widen');
    try { await this.authorize(grant.userId); } catch { return null; }
    grant.refreshHash = newRefreshHash; grant.expiresAt = this.now() + this.idle;
    return {grantId: grant.id, userId: grant.userId, clientId, scopes: scopes?.length ? scopes : grant.scopes, expiresAt: grant.expiresAt};
  }
  async revoke({grantId, refreshHash, clientId}) {
    const grant = grantId ? this.grants.get(grantId) : [...this.grants.values()].find(g => g.refreshHash === refreshHash);
    if (!grant || grant.clientId !== clientId) return 0;
    this.grants.delete(grant.id); return 1;
  }
  async listGrants(userId) { return [...this.grants.values()].filter(g => g.userId === userId && this.live(g)); }
  async revokeGrant(userId, grantId) { const g = this.grants.get(grantId); if (!g || g.userId !== userId) return 0; this.grants.delete(grantId); return 1; }
  async revokeAll(userId) { const mine = [...this.grants.values()].filter(g => g.userId === userId); mine.forEach(g => this.grants.delete(g.id)); return mine.length; }
}
