import { afterEach, describe, expect, it, vi } from 'vitest';
import { resolveApiBase } from './api-base';

describe('resolveApiBase', () => {
  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it('uses the configured absolute URL unchanged', () => {
    expect(resolveApiBase('https://api.fixna.in/api/v1/hospitality')).toBe(
      'https://api.fixna.in/api/v1/hospitality'
    );
  });

  it('strips trailing slashes', () => {
    expect(resolveApiBase('https://api.fixna.in/api/v1/hospitality///')).toBe(
      'https://api.fixna.in/api/v1/hospitality'
    );
  });

  it('upgrades legacy .../api and .../api/v1 values to the module prefix', () => {
    expect(resolveApiBase('https://api.fixna.in/api')).toBe(
      'https://api.fixna.in/api/v1/hospitality'
    );
    expect(resolveApiBase('https://api.fixna.in/api/v1')).toBe(
      'https://api.fixna.in/api/v1/hospitality'
    );
  });

  it('repairs a schemeless host instead of letting the browser treat it as a path', () => {
    // This is the production misconfiguration that made login call
    // https://hospitality.fixna.in/fixna-platform-api.onrender.com/api/...
    expect(resolveApiBase('fixna-platform-api.onrender.com/api')).toBe(
      'https://fixna-platform-api.onrender.com/api/v1/hospitality'
    );
  });

  it('falls back to the local API when unset or blank', () => {
    expect(resolveApiBase(undefined)).toBe('http://localhost:8080/api/v1/hospitality');
    expect(resolveApiBase('')).toBe('http://localhost:8080/api/v1/hospitality');
    expect(resolveApiBase('   ')).toBe('http://localhost:8080/api/v1/hospitality');
  });

  it('trims surrounding whitespace', () => {
    expect(resolveApiBase('  http://localhost:8080/api  ')).toBe(
      'http://localhost:8080/api/v1/hospitality'
    );
  });
});
